package top.crazying.forum.feature.messages

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.data.remote.dto.ChatMessageDto
import top.crazying.forum.di.AppContainer

/** 管理团队私信：首次加载 + 15 秒轮询 + 发送 + 向上加载更早。 */
internal class ChatState(
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    var messages by mutableStateOf<List<ChatMessageDto>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var loadingOlder by mutableStateOf(false)
        private set
    var sending by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var hasMore by mutableStateOf(false)
        private set

    private var cursor = ""
    private var loadSeq = 0
    private var lastReadId = 0L
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch { loadFirst() }
    }

    fun retry() {
        if (loading) return
        scope.launch { loadFirst() }
    }

    /** 每 15 秒轮询最新一页，按 id 合并去重（失败静默）。 */
    suspend fun poll() {
        if (loading) return
        try {
            val response = container.messageRepository.chat(limit = 50)
            mergeIncoming(response.items)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 网络抖动：下一轮继续。
        }
    }

    fun loadOlder() {
        if (loading || loadingOlder || !hasMore || cursor.isBlank()) return
        val request = loadSeq
        loadingOlder = true
        scope.launch {
            try {
                val response = container.messageRepository.chat(cursor)
                if (request != loadSeq) return@launch
                cursor = response.nextCursor
                hasMore = response.hasMore
                messages = (response.items + messages)
                    .associateBy { it.id }
                    .values
                    .sortedBy { it.id }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                container.toast.warning(e.messageErrorText())
            } finally {
                if (request == loadSeq) loadingOlder = false
            }
        }
    }

    fun send(text: String, onSent: () -> Unit) {
        if (sending) return
        val trimmed = text.trim()
        if (trimmed.isBlank()) {
            container.toast.warning("请先输入内容")
            return
        }
        if (codePointLength(trimmed) > 2000) {
            container.toast.warning("消息最多 2000 字")
            return
        }
        sending = true
        scope.launch {
            try {
                container.messageRepository.sendChat(plainToHtml(trimmed))
                onSent()
                poll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                container.toast.error(e.messageErrorText())
            } finally {
                sending = false
            }
        }
    }

    private suspend fun loadFirst() {
        val request = ++loadSeq
        loading = true
        error = null
        try {
            val response = container.messageRepository.chat()
            if (request != loadSeq) return
            messages = response.items.reversed().sortedBy { it.id }
            cursor = response.nextCursor
            hasMore = response.hasMore
            error = null
            markRead()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (request == loadSeq) error = e.messageErrorText()
        } finally {
            if (request == loadSeq) loading = false
        }
    }

    private fun mergeIncoming(incoming: List<ChatMessageDto>) {
        if (incoming.isEmpty()) return
        val merged = (messages + incoming).associateBy { it.id }.values.sortedBy { it.id }
        if (merged.size != messages.size) {
            messages = merged
            markRead()
        }
    }

    /** 标记私信已读到最新一条（只前进；失败不影响阅读，下一轮轮询会重试）。 */
    private fun markRead() {
        val maxId = messages.maxOfOrNull { it.id } ?: 0L
        if (maxId <= 0 || maxId <= lastReadId) return
        val target = maxId
        scope.launch {
            try {
                container.messageRepository.markChatRead(target)
                if (target > lastReadId) lastReadId = target
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // 失败不推进本地游标，下一轮轮询会重试
            }
        }
    }
}
