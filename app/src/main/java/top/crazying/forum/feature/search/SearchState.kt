package top.crazying.forum.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.crazying.forum.data.remote.dto.ArticleSearchItemDto
import top.crazying.forum.data.remote.dto.CharacterSheetDto
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.remote.dto.SearchKeywordDto
import top.crazying.forum.data.remote.dto.UserBriefDto
import top.crazying.forum.di.AppContainer

/**
 * 搜索页数据：热搜、300ms 防抖联想与四个结果分页器。
 * 「全部」页的帖子/用户共用一次 type=both 请求，文章/角色各自分页（与 Web 一致）。
 */
internal class SearchState(
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    // ---------- 热搜 ----------

    var hot by mutableStateOf<List<SearchKeywordDto>>(emptyList())
        private set
    var hotLoading by mutableStateOf(false)
        private set
    var hotError by mutableStateOf<String?>(null)
        private set

    // ---------- 输入联想 ----------

    var suggestions by mutableStateOf<List<SearchKeywordDto>>(emptyList())
        private set
    var suggesting by mutableStateOf(false)
        private set
    private var suggestJob: Job? = null
    private var suggestGeneration = 0

    // ---------- 已提交关键词 ----------

    var keyword by mutableStateOf("")
        private set

    // ---------- 结果分页 ----------

    val all = PagedResult<AllSearchPage>(scope) { container.toast.error(it) }
    val posts = PagedResult<PostItemDto>(scope) { container.toast.error(it) }
    val users = PagedResult<UserBriefDto>(scope) { container.toast.error(it) }
    val articles = PagedResult<ArticleSearchItemDto>(scope) { container.toast.error(it) }
    val characters = PagedResult<CharacterSheetDto>(scope) { container.toast.error(it) }

    fun loadHot() {
        if (hotLoading) return
        hotLoading = true
        hotError = null
        scope.launch {
            try {
                hot = container.socialRepository.hotSearches().items
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                hotError = searchErrorMessage(failure)
            } finally {
                hotLoading = false
            }
        }
    }

    /** 输入变化即调用：取消上一次联想，300ms 后请求。 */
    fun requestSuggestions(query: String) {
        suggestJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.isEmpty()) {
            suggestGeneration += 1
            suggestions = emptyList()
            suggesting = false
            return
        }
        val generation = ++suggestGeneration
        suggesting = true
        suggestJob = scope.launch {
            delay(300)
            try {
                val response = container.socialRepository.suggest(trimmed)
                if (generation == suggestGeneration) suggestions = response.items
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                if (generation == suggestGeneration) suggestions = emptyList()
            } finally {
                if (generation == suggestGeneration) suggesting = false
            }
        }
    }

    /** 提交一个关键词：清空旧结果，按当前页签重新首载。 */
    fun submit(keyword: String) {
        val trimmed = keyword.trim()
        if (trimmed.isEmpty()) return
        suggestJob?.cancel()
        suggestGeneration += 1
        suggestions = emptyList()
        suggesting = false
        this.keyword = trimmed
        all.reset()
        posts.reset()
        users.reset()
        articles.reset()
        characters.reset()
    }

    /** 首次切到某页签时懒加载。 */
    fun ensureTab(tab: SearchTab) {
        if (keyword.isBlank()) return
        when (tab) {
            SearchTab.All -> {
                if (all.page == 0 && !all.loading) all.loadFirst(::fetchAllPage)
                if (articles.page == 0 && !articles.loading) articles.loadFirst(::fetchArticlePage)
                if (characters.page == 0 && !characters.loading) characters.loadFirst(::fetchCharacterPage)
            }

            SearchTab.Posts -> if (posts.page == 0 && !posts.loading) posts.loadFirst(::fetchPostPage)
            SearchTab.Users -> if (users.page == 0 && !users.loading) users.loadFirst(::fetchUserPage)
            SearchTab.Articles -> if (articles.page == 0 && !articles.loading) articles.loadFirst(::fetchArticlePage)
            SearchTab.Characters -> if (characters.page == 0 && !characters.loading) characters.loadFirst(::fetchCharacterPage)
        }
    }

    /** 接近列表底部时补下一页。 */
    fun loadMore(tab: SearchTab) {
        when (tab) {
            SearchTab.All -> {
                all.loadMore(::fetchAllPage)
                articles.loadMore(::fetchArticlePage)
                characters.loadMore(::fetchCharacterPage)
            }

            SearchTab.Posts -> posts.loadMore(::fetchPostPage)
            SearchTab.Users -> users.loadMore(::fetchUserPage)
            SearchTab.Articles -> articles.loadMore(::fetchArticlePage)
            SearchTab.Characters -> characters.loadMore(::fetchCharacterPage)
        }
    }

    fun retry(tab: SearchTab) {
        when (tab) {
            SearchTab.All -> {
                all.loadFirst(::fetchAllPage)
                articles.loadFirst(::fetchArticlePage)
                characters.loadFirst(::fetchCharacterPage)
            }

            SearchTab.Posts -> posts.loadFirst(::fetchPostPage)
            SearchTab.Users -> users.loadFirst(::fetchUserPage)
            SearchTab.Articles -> articles.loadFirst(::fetchArticlePage)
            SearchTab.Characters -> characters.loadFirst(::fetchCharacterPage)
        }
    }

    fun hasMore(tab: SearchTab): Boolean = when (tab) {
        SearchTab.All -> all.hasMore || articles.hasMore || characters.hasMore
        SearchTab.Posts -> posts.hasMore
        SearchTab.Users -> users.hasMore
        SearchTab.Articles -> articles.hasMore
        SearchTab.Characters -> characters.hasMore
    }

    fun loadingMore(tab: SearchTab): Boolean = when (tab) {
        SearchTab.All -> all.loadingMore || articles.loadingMore || characters.loadingMore
        SearchTab.Posts -> posts.loadingMore
        SearchTab.Users -> users.loadingMore
        SearchTab.Articles -> articles.loadingMore
        SearchTab.Characters -> characters.loadingMore
    }

    // ---------- 请求体 ----------

    private suspend fun fetchAllPage(page: Int): PageResult<AllSearchPage> {
        val response = container.socialRepository.search(keyword, "both", page)
        return PageResult(
            items = listOf(
                AllSearchPage(
                    posts = response.posts,
                    users = response.users,
                    postsHasMore = response.postsHasMore,
                    usersHasMore = response.usersHasMore,
                ),
            ),
            hasMore = response.postsHasMore || response.usersHasMore,
        )
    }

    private suspend fun fetchPostPage(page: Int): PageResult<PostItemDto> {
        val response = container.socialRepository.search(keyword, "posts", page)
        return PageResult(response.posts, response.postsHasMore)
    }

    private suspend fun fetchUserPage(page: Int): PageResult<UserBriefDto> {
        val response = container.socialRepository.search(keyword, "users", page)
        return PageResult(response.users, response.usersHasMore)
    }

    /** 服务端文章搜索要求关键词 ≥2 字符；不足时直接给空页，不触发 400。 */
    private suspend fun fetchArticlePage(page: Int): PageResult<ArticleSearchItemDto> {
        if (keyword.codePointCount(0, keyword.length) < 2) return PageResult(emptyList(), false)
        val response = container.feedRepository.searchArticles(keyword, page)
        return PageResult(response.articles, response.hasMore)
    }

    private suspend fun fetchCharacterPage(page: Int): PageResult<CharacterSheetDto> {
        val response = container.characterRepository.search(keyword, page)
        return PageResult(response.items, response.hasMore)
    }
}
