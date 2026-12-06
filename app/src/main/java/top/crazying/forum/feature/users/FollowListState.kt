package top.crazying.forum.feature.users

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.data.remote.dto.UserBriefDto
import top.crazying.forum.di.AppContainer

/**
 * 关注列表数据：关注 / 粉丝 / 共同关注三个页签共用一个列表与分页游标，
 * 切页签时重新首载（代次守卫丢弃慢响应）。
 */
internal class FollowListState(
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    var tab by mutableStateOf(FollowTab.Following)
        private set
    var users by mutableStateOf<List<UserBriefDto>>(emptyList())
        private set
    var page by mutableStateOf(0)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var busyIds by mutableStateOf<Set<String>>(emptySet())
        private set

    private var userId = ""
    private var generation = 0

    /** 打开某个页签：清空旧数据并拉第 1 页。 */
    fun open(userId: String, tab: FollowTab) {
        this.userId = userId
        this.tab = tab
        generation += 1
        users = emptyList()
        page = 0
        hasMore = false
        loading = false
        loadingMore = false
        error = null
        fetch(1, append = false)
    }

    fun retry() {
        if (userId.isBlank()) return
        fetch(1, append = false)
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore || page == 0) return
        fetch(page + 1, append = true)
    }

    fun toggleFollow(target: UserBriefDto) {
        if (busyIds.contains(target.id)) return
        busyIds = busyIds + target.id
        scope.launch {
            try {
                val following = container.socialRepository.toggleFollow(target.id)
                if (tab == FollowTab.Mutual && !following) {
                    // 共同关注里取消关注后，该用户不再满足「双方都关注」的条件。
                    users = users.filterNot { it.id == target.id }
                } else {
                    users = users.map { user ->
                        if (user.id == target.id) {
                            user.copy(
                                isFollowing = following,
                                isMutual = if (following) user.isMutual else false,
                            )
                        } else {
                            user
                        }
                    }
                }
                container.toast.success(if (following) "已关注" else "已取消关注")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                container.toast.error(userErrorMessage(failure))
            } finally {
                busyIds = busyIds - target.id
            }
        }
    }

    private fun fetch(targetPage: Int, append: Boolean) {
        val gen = generation
        if (append) {
            loadingMore = true
        } else {
            loading = true
            error = null
        }
        scope.launch {
            try {
                val response = when (tab) {
                    FollowTab.Following -> container.socialRepository.following(userId, targetPage)
                    FollowTab.Followers -> container.socialRepository.followers(userId, targetPage)
                    FollowTab.Mutual -> container.socialRepository.mutual(userId, targetPage)
                }
                if (gen != generation) return@launch
                users = if (append) {
                    val seen = users.toHashSet()
                    users + response.users.filter { seen.add(it) }
                } else {
                    response.users
                }
                page = targetPage
                hasMore = response.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (gen == generation) {
                    if (!append) {
                        users = emptyList()
                        hasMore = false
                        error = userErrorMessage(failure)
                    }
                    container.toast.error(userErrorMessage(failure))
                }
            } finally {
                if (gen == generation) {
                    if (append) loadingMore = false else loading = false
                }
            }
        }
    }
}
