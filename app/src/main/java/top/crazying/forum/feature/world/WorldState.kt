package top.crazying.forum.feature.world

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.data.remote.dto.WorldMessageDto
import top.crazying.forum.di.AppContainer

/** 世界频道：首屏 50 条 + 每 5 秒 afterId 增量 + 发送后立即补拉。 */
internal class WorldState(
    private val container: AppContainer,
    private val scope: CoroutineScope,
) {
    var messages by mutableStateOf<List<WorldMessageDto>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var sending by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var loadSeq = 0
    private var started = false

    fun start() {
        if (started) return
        started = true
        scope.launch { loadInitial() }
    }

    fun retry() {
        if (loading) return
        scope.launch { loadInitial() }
    }

    /** 5 秒轮询：用最后一条 id 做 after_id 增量，合并去重（失败静默）。 */
    suspend fun poll() {
        if (loading) return
        val lastId = messages.lastOrNull()?.id ?: 0L
        try {
            val response = if (lastId <= 0) {
                container.worldRepository.messages(limit = WORLD_PAGE_SIZE)
            } else {
                container.worldRepository.messages(afterId = lastId, limit = WORLD_PAGE_SIZE)
            }
            if (lastId <= 0) {
                if (response.items.isNotEmpty()) {
                    messages = response.items.sortedBy { it.id }
                    error = null
                }
            } else {
                mergeIncoming(response.items)
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // 网络抖动：下一轮继续，不打断阅读。
        }
    }

    fun send(text: String, parentId: Long?, onSent: () -> Unit) {
        if (sending) return
        val trimmed = text.trim()
        if (trimmed.isBlank()) {
            container.toast.warning("请先输入内容")
            return
        }
        if (worldCodePointLength(trimmed) > WORLD_MAX_CHARS) {
            container.toast.warning("最多 $WORLD_MAX_CHARS 字")
            return
        }
        sending = true
        scope.launch {
            try {
                container.worldRepository.send(worldPlainToHtml(trimmed), parentId)
                onSent()
                poll()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                container.toast.error(e.worldErrorText())
            } finally {
                sending = false
            }
        }
    }

    private suspend fun loadInitial() {
        val request = ++loadSeq
        loading = true
        error = null
        try {
            val response = container.worldRepository.messages(limit = WORLD_PAGE_SIZE)
            if (request != loadSeq) return
            messages = response.items.sortedBy { it.id }
            error = null
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (request == loadSeq) error = e.worldErrorText()
        } finally {
            if (request == loadSeq) loading = false
        }
    }

    private fun mergeIncoming(incoming: List<WorldMessageDto>) {
        if (incoming.isEmpty()) return
        val known = messages.mapTo(HashSet()) { it.id }
        val fresh = incoming.filter { it.id !in known }
        if (fresh.isEmpty()) return
        messages = (messages + fresh).sortedBy { it.id }
    }
}
