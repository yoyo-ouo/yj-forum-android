package top.crazying.forum.feature.world

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjBottomSheet
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSheetAction
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.WorldMessageDto
import top.crazying.forum.data.remote.dto.WorldParentDto
import top.crazying.forum.data.repository.SessionState
import top.crazying.forum.di.AppContainer

/** 世界频道：全屏聊天，气泡左右分列，5 秒增量刷新，支持引用回复。 */
@Composable
fun WorldScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val session by container.authRepository.state.collectAsState()
    val myId = (session as? SessionState.LoggedIn)?.user?.id.orEmpty()
    val state = remember(container) { WorldState(container, scope) }
    val listState = rememberLazyListState()
    var draft by rememberSaveable { mutableStateOf("") }
    var replyTo by remember { mutableStateOf<WorldMessageDto?>(null) }
    var sheetTarget by remember { mutableStateOf<WorldMessageDto?>(null) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var scrollAfterSend by remember { mutableStateOf(false) }
    LaunchedEffect(state, lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            state.start()
            while (true) {
                delay(WORLD_POLL_INTERVAL_MS)
                state.poll()
            }
        }
    }
    LaunchedEffect(state.loading) {
        if (!state.loading && state.messages.isNotEmpty()) {
            listState.scrollToItem(state.messages.lastIndex)
        }
    }
    LaunchedEffect(state.messages.lastOrNull()?.id) {
        if (scrollAfterSend && state.messages.isNotEmpty()) {
            listState.scrollToItem(state.messages.lastIndex)
            scrollAfterSend = false
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        Column(modifier = Modifier.fillMaxSize().background(colors.background).imePadding()) {
            YjTopBar(
                title = "世界频道",
                leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
            )
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when {
                    state.loading && state.messages.isEmpty() -> Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        YjSpinner(contentDescription = "世界频道加载中")
                    }

                    state.messages.isEmpty() && state.error != null -> YjEmpty(
                        text = state.error ?: "世界频道加载失败",
                        modifier = Modifier.fillMaxSize(),
                        action = {
                            YjButton(text = "重试", onClick = { state.retry() })
                        },
                    )

                    state.messages.isEmpty() -> YjEmpty(
                        text = "世界频道还很安静，来说第一句话吧",
                        modifier = Modifier.fillMaxSize(),
                    )

                    else -> LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
                        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
                    ) {
                        items(items = state.messages, key = { it.id }) { message ->
                            WorldMessageRow(
                                message = message,
                                mine = myId.isNotBlank() && message.senderId == myId,
                                onOpenUser = onOpenUser,
                                onReply = { sheetTarget = it },
                            )
                        }
                    }
                }
            }
            WorldComposer(
                draft = draft,
                onDraftChange = { draft = it },
                replyTo = replyTo,
                onCancelReply = { replyTo = null },
                sending = state.sending,
                onSend = {
                    val target = replyTo
                    state.send(draft, target?.id) {
                        scrollAfterSend = true
                        draft = ""
                        replyTo = null
                    }
                },
            )
        }
        YjBottomSheet(visible = sheetTarget != null, onDismiss = { sheetTarget = null }) {
            val target = sheetTarget
            if (target != null) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    YjText(
                        text = "回复 ${target.senderName.ifBlank { "匿名" }}",
                        style = YjDesign.typography.subtitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    YjText(
                        text = worldHtmlToPlainText(target.content).take(80),
                        style = YjDesign.typography.caption,
                        color = colors.textTertiary,
                        maxLines = 2,
                    )
                    YjSheetAction(
                        title = "回复",
                        subtitle = "引用这条消息",
                        onClick = {
                            replyTo = target
                            sheetTarget = null
                        },
                    )
                    YjTextButton(
                        text = "取消",
                        onClick = { sheetTarget = null },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun WorldMessageRow(
    message: WorldMessageDto,
    mine: Boolean,
    onOpenUser: (String) -> Unit,
    onReply: (WorldMessageDto) -> Unit,
) {
    val colors = YjDesign.colors
    val name = message.senderName.ifBlank { "匿名" }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (mine) Arrangement.End else Arrangement.Start,
            verticalAlignment = Alignment.Top,
        ) {
            if (!mine) {
                WorldAvatar(message = message, name = name, onOpenUser = onOpenUser)
            }
            Column(
                modifier = Modifier.widthIn(max = 300.dp).padding(horizontal = 6.dp),
                horizontalAlignment = if (mine) Alignment.End else Alignment.Start,
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                WorldMessageMeta(message = message, name = name, mine = mine)
                message.parent?.let { parent -> ParentQuote(parent = parent) }
                    ?: message.parentId?.let {
                        YjText(
                            text = "引用的消息已删除",
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                val content = remember(message.content) { worldHtmlToPlainText(message.content) }
                Box(
                    modifier = Modifier
                        .clip(YjDesign.shapes.cardSmall)
                        .background(if (mine) colors.primarySoft else colors.surface)
                        .combinedClickable(
                            onClick = { onReply(message) },
                            onLongClick = { onReply(message) },
                        )
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                ) {
                    YjText(
                        text = content,
                        style = YjDesign.typography.body,
                        color = colors.textPrimary,
                    )
                }
            }
            if (mine) {
                WorldAvatar(message = message, name = name, onOpenUser = onOpenUser)
            }
        }
    }
}

@Composable
private fun WorldAvatar(
    message: WorldMessageDto,
    name: String,
    onOpenUser: (String) -> Unit,
) {
    val senderId = message.senderId
    YjAvatar(
        url = resolveMediaUrl(message.senderAvatar),
        name = name,
        size = 34.dp,
        modifier = if (senderId.isNotBlank()) {
            Modifier.clickable(role = Role.Button) { onOpenUser(senderId) }
        } else {
            Modifier
        },
    )
}

@Composable
private fun WorldMessageMeta(message: WorldMessageDto, name: String, mine: Boolean) {
    val colors = YjDesign.colors
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (mine) {
            YjText(
                text = timeAgo(message.createdAt),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        YjText(
            text = name,
            modifier = Modifier.widthIn(max = 110.dp),
            style = YjDesign.typography.caption,
            color = colors.textSecondary,
            maxLines = 1,
        )
        if (message.isAdmin) YjChip(text = "管理团队")
        if (message.guildName.isNotBlank()) {
            YjChip(
                text = if (message.isLeader) "${message.guildName} · 馆长" else message.guildName,
                modifier = Modifier.widthIn(max = 150.dp),
            )
        }
        if (!mine) {
            YjText(
                text = timeAgo(message.createdAt),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ParentQuote(parent: WorldParentDto) {
    val colors = YjDesign.colors
    val content = remember(parent.content) { worldHtmlToPlainText(parent.content) }
    Column(
        modifier = Modifier
            .widthIn(max = 260.dp)
            .clip(YjDesign.shapes.cardSmall)
            .background(colors.surfaceAlt)
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        YjText(
            text = "回复 ${parent.senderName.ifBlank { "匿名" }}",
            style = YjDesign.typography.label,
            color = colors.primary,
            maxLines = 1,
        )
        YjText(
            text = content,
            style = YjDesign.typography.caption,
            color = colors.textSecondary,
            maxLines = 2,
        )
    }
}

@Composable
private fun WorldComposer(
    draft: String,
    onDraftChange: (String) -> Unit,
    replyTo: WorldMessageDto?,
    onCancelReply: () -> Unit,
    sending: Boolean,
    onSend: () -> Unit,
) {
    val colors = YjDesign.colors
    val count = worldCodePointLength(draft)
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (replyTo != null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YjDesign.shapes.cardSmall)
                    .background(colors.surfaceAlt)
                    .padding(horizontal = 10.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YjText(
                    text = "回复 ${replyTo.senderName.ifBlank { "匿名" }}",
                    modifier = Modifier.weight(1f),
                    style = YjDesign.typography.label,
                    color = colors.primary,
                    maxLines = 1,
                )
                YjTextButton(text = "取消", onClick = onCancelReply)
            }
        }
        Row(
            verticalAlignment = Alignment.Bottom,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            YjTextField(
                value = draft,
                onValueChange = { next ->
                    if (worldCodePointLength(next) <= WORLD_MAX_CHARS) onDraftChange(next)
                },
                modifier = Modifier.weight(1f),
                placeholder = "在世界频道说点什么…",
                singleLine = false,
                minLines = 1,
                maxLines = 4,
                imeAction = ImeAction.Default,
                counter = "$count/$WORLD_MAX_CHARS",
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
}
