package top.crazying.forum.feature.search

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.remote.dto.UserBriefDto

/** 搜索页五个页签：提交关键词后按类型切换。 */
internal enum class SearchTab(val label: String) {
    All("全部"),
    Posts("帖子"),
    Users("用户"),
    Articles("文章"),
    Characters("角色"),
}

/** 一页数据：列表 + 是否还有下一页。 */
internal data class PageResult<T>(val items: List<T>, val hasMore: Boolean)

/** 「全部」页的一页结果：帖子与用户来自同一次 type=both 请求。 */
internal data class AllSearchPage(
    val posts: List<PostItemDto>,
    val users: List<UserBriefDto>,
    val postsHasMore: Boolean,
    val usersHasMore: Boolean,
)

/** 仓库异常自带服务端文案，这里兜一层空消息。 */
internal fun searchErrorMessage(error: Throwable): String =
    error.message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试"

/**
 * 分页容器：首载与加载更多共用代次守卫，关键词变化时 [reset] 作废在途请求。
 * 页面只读状态，所有加载都由 [loadFirst] / [loadMore] 发起。
 */
internal class PagedResult<T>(
    private val scope: CoroutineScope,
    private val onError: (String) -> Unit = {},
) {
    var items by mutableStateOf<List<T>>(emptyList())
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

    private var generation = 0

    fun reset() {
        generation += 1
        items = emptyList()
        page = 0
        hasMore = false
        loading = false
        loadingMore = false
        error = null
    }

    fun loadFirst(fetch: suspend (Int) -> PageResult<T>) {
        if (loading || loadingMore) return
        val gen = generation
        loading = true
        error = null
        scope.launch {
            try {
                val result = fetch(1)
                if (gen != generation) return@launch
                items = result.items
                page = 1
                hasMore = result.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (gen != generation) return@launch
                val message = searchErrorMessage(failure)
                error = message
                onError(message)
            } finally {
                if (gen == generation) loading = false
            }
        }
    }

    fun loadMore(fetch: suspend (Int) -> PageResult<T>) {
        if (loading || loadingMore || !hasMore || page == 0) return
        val gen = generation
        val next = page + 1
        loadingMore = true
        scope.launch {
            try {
                val result = fetch(next)
                if (gen != generation) return@launch
                val seen = items.toHashSet()
                items = items + result.items.filter { seen.add(it) }
                page = next
                hasMore = result.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (gen == generation) onError(searchErrorMessage(failure))
            } finally {
                if (gen == generation) loadingMore = false
            }
        }
    }
}
