package top.crazying.forum.feature.users

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.data.remote.dto.CharacterSheetDto
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.remote.dto.ReplyItemDto
import top.crazying.forum.data.remote.dto.UserProfileResponse
import top.crazying.forum.di.AppContainer

/**
 * 用户主页数据：档案/统计/关注态 + 帖子/评论/收藏分页 + 角色（接口不分页）。
 * 档案与各列表相互独立：帖子加载失败只影响列表区域。
 */
internal class UserProfileState(
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    var profile by mutableStateOf<UserProfileResponse?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var following by mutableStateOf(false)
        private set
    var mutual by mutableStateOf(false)
        private set
    var followBusy by mutableStateOf(false)
        private set
    var signingIn by mutableStateOf(false)
        private set
    var signedToday by mutableStateOf(false)
        private set

    var characters by mutableStateOf<List<CharacterSheetDto>>(emptyList())
        private set
    var charactersLoading by mutableStateOf(false)
        private set
    var charactersError by mutableStateOf<String?>(null)
        private set

    val posts = UserPaged<PostItemDto>(scope) { container.toast.error(it) }
    val comments = UserPaged<ReplyItemDto>(scope) { container.toast.error(it) }
    val favorites = UserPaged<PostItemDto>(scope) { container.toast.error(it) }

    private var generation = 0

    val user get() = profile?.user
    val isSelf get() = profile?.isSelf == true

    fun load(userId: String) {
        val gen = ++generation
        loading = true
        error = null
        posts.reset()
        comments.reset()
        favorites.reset()
        characters = emptyList()
        charactersError = null
        charactersLoading = false
        scope.launch {
            try {
                val response = container.userRepository.profile(userId)
                if (gen != generation) return@launch
                profile = response
                following = response.isFollowing
                mutual = false
                signedToday = isSignedToday(response.user?.lastSignIn.orEmpty())
                loading = false
                if (!response.isSelf && response.isFollowing) {
                    // 档案接口没有互关字段：最多扫描 4 页粉丝，降低「粉丝很多时误判」。
                    mutual = detectMutual(userId)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (gen == generation) {
                    error = userErrorMessage(failure)
                    loading = false
                }
            }
        }
    }

    /** 页签懒加载：每个列表只在首次进入时拉第 1 页。 */
    fun ensureTab(tab: UserTab, userId: String) {
        when (tab) {
            UserTab.Posts -> if (posts.page == 0 && !posts.loading) posts.loadFirst { page -> fetchPosts(userId, page) }
            UserTab.Comments -> if (comments.page == 0 && !comments.loading) comments.loadFirst { page -> fetchComments(userId, page) }
            UserTab.Favorites -> if (favorites.page == 0 && !favorites.loading) favorites.loadFirst { page -> fetchFavorites(userId, page) }
            UserTab.Characters -> ensureCharacters(userId)
            UserTab.About -> Unit
        }
    }

    fun loadMore(tab: UserTab, userId: String) {
        when (tab) {
            UserTab.Posts -> posts.loadMore { page -> fetchPosts(userId, page) }
            UserTab.Comments -> comments.loadMore { page -> fetchComments(userId, page) }
            UserTab.Favorites -> favorites.loadMore { page -> fetchFavorites(userId, page) }
            UserTab.Characters, UserTab.About -> Unit
        }
    }

    fun retryTab(tab: UserTab, userId: String) {
        when (tab) {
            UserTab.Posts -> posts.loadFirst { page -> fetchPosts(userId, page) }
            UserTab.Comments -> comments.loadFirst { page -> fetchComments(userId, page) }
            UserTab.Favorites -> favorites.loadFirst { page -> fetchFavorites(userId, page) }
            UserTab.Characters -> {
                charactersError = null
                loadCharacters(userId)
            }

            UserTab.About -> Unit
        }
    }

    private suspend fun detectMutual(userId: String): Boolean = runCatching {
        var page = 1
        repeat(4) {
            val response = container.socialRepository.followers(userId, page)
            if (response.users.any { it.isSelf }) return@runCatching true
            if (!response.hasMore) return@runCatching false
            page += 1
        }
        false
    }.getOrDefault(false)

    fun toggleFollow(userId: String) {
        if (followBusy) return
        followBusy = true
        scope.launch {
            try {
                val next = container.socialRepository.toggleFollow(userId)
                following = next
                if (!next) {
                    mutual = false
                } else if (!isSelf) {
                    // 关注成功后重新探测一次互关（对方也关注我时立刻显示「互关」）。
                    mutual = detectMutual(userId)
                }
                container.toast.success(if (next) "已关注" else "已取消关注")
                val current = profile
                val stats = current?.followStats
                if (current != null && stats != null) {
                    profile = current.copy(
                        isFollowing = next,
                        followStats = stats.copy(
                            followerCount = (stats.followerCount + if (next) 1 else -1).coerceAtLeast(0),
                        ),
                    )
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                container.toast.error(userErrorMessage(failure))
            } finally {
                followBusy = false
            }
        }
    }

    /** 每日签到：成功更新灵力值；409 视为今日已签。 */
    fun signIn() {
        if (signingIn || signedToday) return
        signingIn = true
        scope.launch {
            try {
                val data = container.userRepository.signIn()
                signedToday = true
                val current = profile
                val currentUser = current?.user
                if (current != null && currentUser != null) {
                    profile = current.copy(user = currentUser.copy(spirit = data.spirit, lastSignIn = data.lastSignIn))
                }
                container.toast.success("签到成功，灵力值 +10")
                try {
                    container.authRepository.refreshMe()
                } catch (cancelled: CancellationException) {
                    throw cancelled
                } catch (_: Exception) {
                    // 忽略：本地灵力值已更新，下次进入页面会重新拉取。
                }
            } catch (error: ApiException) {
                if (error.httpStatus == 409) {
                    signedToday = true
                    container.toast.warning(error.message)
                } else {
                    container.toast.error(error.message)
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                container.toast.error(userErrorMessage(failure))
            } finally {
                signingIn = false
            }
        }
    }

    private fun ensureCharacters(userId: String) {
        if (charactersLoading || characters.isNotEmpty() || charactersError != null) return
        loadCharacters(userId)
    }

    fun loadCharacters(userId: String) {
        if (charactersLoading) return
        charactersLoading = true
        charactersError = null
        scope.launch {
            try {
                characters = container.characterRepository.byUser(userId).items
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                charactersError = userErrorMessage(failure)
            } finally {
                charactersLoading = false
            }
        }
    }

    private suspend fun fetchPosts(userId: String, page: Int): UserPage<PostItemDto> {
        val response = container.socialRepository.userPosts(userId, page)
        return UserPage(response.posts, response.hasMore)
    }

    private suspend fun fetchComments(userId: String, page: Int): UserPage<ReplyItemDto> {
        val response = container.socialRepository.userComments(userId, page)
        return UserPage(response.comments, response.hasMore)
    }

    private suspend fun fetchFavorites(userId: String, page: Int): UserPage<PostItemDto> {
        val response = container.socialRepository.userFavorites(userId, page)
        return UserPage(response.posts, response.hasMore)
    }
}
