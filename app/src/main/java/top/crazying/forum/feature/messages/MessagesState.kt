package top.crazying.forum.feature.messages

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.data.remote.dto.MessageSummaryResponse
import top.crazying.forum.di.AppContainer

/** 一页通知 + 各分类的下一页游标与是否还有更多。 */
private data class MessagePage(
    val items: List<MessageFeedItem> = emptyList(),
    val cursors: Map<String, String> = emptyMap(),
    val hasMore: Map<String, Boolean> = emptyMap(),
)

/**
 * 消息中心状态：
 * - 首屏 summary（未读计数）+ 当前页签首页；
 * - 「全部」按四类各自 cursor 分页；单类只用自己的 cursor；
 * - 切换页签、下拉刷新、加载更多、全部已读。
 *
 * 说明：共享层 `AllMessagesResponse.likes` 被错误声明为 `CommentsMessagesResponse`
 * （点赞条目会被当成评论 DTO 解码而丢失 target_type），因此「全部」的点赞首页
 * 单独走 `messages/likes` 拿强类型数据，评论/提及/系统仍由 `messages/all` 一次返回。
 */
internal class MessagesState(
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    var tab by mutableStateOf(MessageTab.All)
        private set
    var items by mutableStateOf<List<MessageFeedItem>>(emptyList())
        private set
    var summary by mutableStateOf<MessageSummaryResponse?>(null)
        private set
    var loading by mutableStateOf(true)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var markingRead by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var hasMore by mutableStateOf(false)
        private set

    private val cursors = mutableMapOf<String, String>()
    private val more = mutableMapOf<String, Boolean>()
    private var seq = 0
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch { loadSummary() }
        reload(silent = false)
    }

    fun select(next: MessageTab) {
        if (next == tab) return
        tab = next
        items = emptyList()
        error = null
        hasMore = false
        cursors.clear()
        more.clear()
        if (next == MessageTab.Chat) {
            seq += 1
            loading = false
            refreshing = false
            loadingMore = false
            return
        }
        reload(silent = false)
    }

    fun refresh() {
        scope.launch { loadSummary() }
        if (tab == MessageTab.Chat) return
        reload(silent = true)
    }

    fun loadMore() {
        val current = tab
        if (current == MessageTab.Chat || loading || refreshing || loadingMore || !hasMore) return
        val request = seq
        val snapshot = cursors.toMap()
        loadingMore = true
        scope.launch {
            try {
                val page = if (current == MessageTab.All) {
                    fetchAll(snapshot)
                } else {
                    fetchCategory(current.categories.first(), snapshot[current.categories.first()])
                }
                if (request != seq || tab != current) return@launch
                items = mergeFeedItems(items, page.items)
                page.cursors.forEach { (key, value) -> if (value.isNotBlank()) cursors[key] = value }
                page.hasMore.forEach { (key, value) -> more[key] = value }
                hasMore = more.values.any { it }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request == seq) container.toast.warning(e.messageErrorText())
            } finally {
                if (request == seq) loadingMore = false
            }
        }
    }

    /** 对当前页签涉及的所有分类标记已读（取列表里该分类最新一条的 created_at）。 */
    fun markAllRead() {
        val categories = tab.categories
        if (categories.isEmpty() || markingRead) return
        markingRead = true
        scope.launch {
            var success = 0
            var lastError: String? = null
            for (category in categories) {
                val newest = items
                    .firstOrNull { it.category == category && !it.createdAt.isNullOrBlank() }
                    ?.createdAt
                    .orEmpty()
                try {
                    container.messageRepository.markRead(category, newest)
                    success += 1
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    lastError = e.messageErrorText()
                }
            }
            loadSummary()
            markingRead = false
            when {
                success == categories.size -> container.toast.success("已全部标为已读")
                success > 0 -> container.toast.warning("部分分类标记失败，请稍后重试")
                else -> container.toast.error(lastError ?: "标记已读失败")
            }
        }
    }

    private fun reload(silent: Boolean) {
        val current = tab
        if (current == MessageTab.Chat) return
        val request = ++seq
        if (silent) refreshing = true else loading = true
        error = null
        scope.launch {
            try {
                val page = if (current == MessageTab.All) {
                    fetchAll(emptyMap())
                } else {
                    fetchCategory(current.categories.first(), null)
                }
                if (request != seq || tab != current) return@launch
                items = page.items.sortedByDescending { it.timeValue }
                cursors.clear()
                page.cursors.forEach { (key, value) -> if (value.isNotBlank()) cursors[key] = value }
                more.clear()
                more.putAll(page.hasMore)
                hasMore = page.hasMore.values.any { it }
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request == seq && tab == current) error = e.messageErrorText()
            } finally {
                if (request == seq) {
                    loading = false
                    refreshing = false
                }
            }
        }
    }

    private suspend fun loadSummary() {
        try {
            summary = container.messageRepository.summary()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 未读数失败不阻塞列表；徽标保持上一次的值。
        }
    }

    private suspend fun fetchAll(cursors: Map<String, String>): MessagePage {
        val all = container.messageRepository.all(
            likesCursor = cursors["likes"],
            commentsCursor = cursors["comments"],
            mentionsCursor = cursors["mentions"],
            systemCursor = cursors["system"],
        )
        val likes = all.likes
        val merged = mergeFeedItems(
            emptyList(),
            likes?.items.orEmpty().map { MessageFeedItem.Like(it) } +
                all.comments?.items.orEmpty().map { MessageFeedItem.Comment(it) } +
                all.mentions?.items.orEmpty().map { MessageFeedItem.Mention(it) } +
                all.system?.items.orEmpty().map { MessageFeedItem.System(it) },
        )
        return MessagePage(
            items = merged,
            cursors = mapOf(
                "likes" to likes?.nextCursor.orEmpty(),
                "comments" to all.comments?.nextCursor.orEmpty(),
                "mentions" to all.mentions?.nextCursor.orEmpty(),
                "system" to all.system?.nextCursor.orEmpty(),
            ),
            hasMore = mapOf(
                "likes" to (likes?.hasMore == true),
                "comments" to (all.comments?.hasMore == true),
                "mentions" to (all.mentions?.hasMore == true),
                "system" to (all.system?.hasMore == true),
            ),
        )
    }

    private suspend fun fetchCategory(category: String, cursor: String?): MessagePage = when (category) {
        "likes" -> {
            val response = container.messageRepository.likes(cursor)
            MessagePage(
                items = response.items.map { MessageFeedItem.Like(it) },
                cursors = mapOf("likes" to response.nextCursor),
                hasMore = mapOf("likes" to response.hasMore),
            )
        }
        "comments" -> {
            val response = container.messageRepository.comments(cursor)
            MessagePage(
                items = response.items.map { MessageFeedItem.Comment(it) },
                cursors = mapOf("comments" to response.nextCursor),
                hasMore = mapOf("comments" to response.hasMore),
            )
        }
        "mentions" -> {
            val response = container.messageRepository.mentions(cursor)
            MessagePage(
                items = response.items.map { MessageFeedItem.Mention(it) },
                cursors = mapOf("mentions" to response.nextCursor),
                hasMore = mapOf("mentions" to response.hasMore),
            )
        }
        "system" -> {
            val response = container.messageRepository.system(cursor)
            MessagePage(
                items = response.items.map { MessageFeedItem.System(it) },
                cursors = mapOf("system" to response.nextCursor),
                hasMore = mapOf("system" to response.hasMore),
            )
        }
        else -> MessagePage()
    }
}
