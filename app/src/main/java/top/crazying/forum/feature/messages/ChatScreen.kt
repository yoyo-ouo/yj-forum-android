package top.crazying.forum.feature.messages

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.ChatMessageDto
import top.crazying.forum.di.AppContainer

private const val CHAT_POLL_INTERVAL_MS = 15_000L
private const val CHAT_MAX_CHARS = 2000

/** 管理团队私信：历史倒序→正序展示，发送后刷新到底部，每 15 秒轮询新消息。 */
@Composable
fun ChatScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val state = remember(container) { ChatState(container, scope) }
    val listState = rememberLazyListState()
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var draft by rememberSaveable { mutableStateOf("") }
    var scrollAfterSend by remember { mutableStateOf(false) }

    LaunchedEffect(state, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            state.start()
            while (true) {
                delay(CHAT_POLL_INTERVAL_MS)
                state.poll()
            }
        }
    }
    LaunchedEffect(state.loading) {
        if (!state.loading && state.messages.isNotEmpty()) {
            val header = if (state.hasMore) 1 else 0
            listState.scrollToItem(state.messages.lastIndex + header)
        }
    }
    LaunchedEffect(state.messages.lastOrNull()?.id) {
        if (scrollAfterSend && state.messages.isNotEmpty()) {
            val header = if (state.hasMore) 1 else 0
            listState.scrollToItem(state.messages.lastIndex + header)
            scrollAfterSend = false
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background).imePadding()) {
        YjTopBar(
            title = "管理团队",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .background(colors.surfaceAlt)
                .padding(horizontal = YjSpacing.lg, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            YjIcon(type = YjIconType.Lock, size = 13.dp, color = colors.textTertiary)
            YjText(
                text = "仅你与论坛管理团队可见",
                style = YjDesign.typography.caption,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                state.loading && state.messages.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    YjSpinner(contentDescription = "会话加载中")
                }

                state.messages.isEmpty() && state.error != null -> YjEmpty(
                    text = state.error ?: "会话加载失败",
                    modifier = Modifier.fillMaxSize(),
                    action = {
                        YjButton(text = "重试", onClick = { state.retry() })
                    },
                )

                state.messages.isEmpty() -> YjEmpty(
                    text = "还没有消息\n给管理团队留言，我们会尽快回复",
                    modifier = Modifier.fillMaxSize(),
                )

                else -> LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
                    verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
                ) {
                    if (state.hasMore) {
                        item(key = "older") {
                            YjButton(
                                text = "加载更早消息",
                                onClick = { state.loadOlder() },
                                modifier = Modifier.fillMaxWidth(),
                                loading = state.loadingOlder,
                                variant = YjButtonVariant.Secondary,
                            )
                        }
                    }
                    items(items = state.messages, key = { it.id }) { message ->
                        ChatBubble(
                            message = message,
                            mine = message.senderType == "user",
                            container = container,
                        )
                    }
                }
            }
        }
        ChatComposer(
            draft = draft,
            onDraftChange = { draft = it },
            sending = state.sending,
            onSend = {
                state.send(draft) {
                    draft = ""
                    scrollAfterSend = true
                }
            },
        )
    }
}

@Composable
private fun ChatBubble(message: ChatMessageDto, mine: Boolean, container: AppContainer) {
    val colors = YjDesign.colors
    val isAdmin = message.senderType == "admin"
    val isSystem = message.senderType == "system"
    val name = message.senderName.ifBlank {
        when {
            isAdmin -> "管理团队"
            isSystem -> "系统"
            else -> "我"
        }
    }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (!mine) {
                YjAvatar(
                    url = resolveMediaUrl(message.senderAvatar),
                    name = name,
                    size = 24.dp,
                )
            }
            YjText(
                text = name,
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
            if (isAdmin) {
                YjChip(text = "管理团队")
            } else if (isSystem) {
                YjChip(text = "系统")
            }
            YjText(
                text = timeAgo(message.createdAt),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        val content = remember(message.contentHtml) { htmlToPlainText(message.contentHtml) }
        Box(
            modifier = Modifier
                .widthIn(max = 300.dp)
                .clip(YjDesign.shapes.cardSmall)
                .background(if (mine) colors.primarySoft else colors.surface)
                .padding(horizontal = 12.dp, vertical = 8.dp),
        ) {
            YjText(
                text = content,
                style = YjDesign.typography.body,
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun ChatComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    sending: Boolean,
    onSend: () -> Unit,
) {
    val colors = YjDesign.colors
    val count = codePointLength(draft)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
        verticalAlignment = Alignment.Bottom,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjTextField(
            value = draft,
            onValueChange = { next -> if (codePointLength(next) <= CHAT_MAX_CHARS) onDraftChange(next) },
            modifier = Modifier.weight(1f),
            placeholder = "输入消息，与管理团队沟通…",
            singleLine = false,
            minLines = 1,
            maxLines = 4,
            imeAction = ImeAction.Default,
            counter = "$count/$CHAT_MAX_CHARS",
        )
        YjIconButton(
            type = YjIconType.Send,
            onClick = onSend,
            contentDescription = "发送",
            tint = if (draft.isBlank() || sending) colors.textTertiary else colors.primary,
            background = if (draft.isBlank() || sending) colors.surfaceAlt else colors.primarySoft,
            enabled = draft.isNotBlank() && !sending,
        )
    }
}
