package top.crazying.forum.feature.messages

import android.content.Context
import android.content.Intent
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjToastController
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.MessageSummaryResponse
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText

/** 消息中心：全部 / 点赞 / 评论 / 提及 / 系统 / 私信。 */
@Composable
fun MessagesScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenWorld: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenChat: () -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val state = remember(container) { MessagesState(container, scope) }
    LaunchedEffect(state) { state.start() }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "消息",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
            actions = {
                if (state.tab != MessageTab.Chat) {
                    YjTextButton(
                        text = if (state.markingRead) "处理中…" else "全部已读",
                        onClick = { state.markAllRead() },
                        enabled = !state.markingRead,
                    )
                }
            },
        )
        MessageTabBar(
            selected = state.tab,
            summary = state.summary,
            onSelect = { state.select(it) },
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            if (state.tab == MessageTab.Chat) {
                ChatTabContent(summary = state.summary, onOpenChat = onOpenChat)
            } else {
                MessageFeed(
                    state = state,
                    container = container,
                    onOpenPost = onOpenPost,
                    onOpenWorld = onOpenWorld,
                    onOpenUser = onOpenUser,
                )
            }
        }
    }
}

@Composable
private fun MessageTabBar(
    selected: MessageTab,
    summary: MessageSummaryResponse?,
    onSelect: (MessageTab) -> Unit,
) {
    val colors = YjDesign.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        MessageTab.values().forEach { tab ->
            val active = tab == selected
            val unread = unreadCount(tab, summary)
            Row(
                modifier = Modifier
                    .clip(YjDesign.shapes.pill)
                    .background(if (active) colors.primary else colors.surface)
                    .clickable(role = Role.Tab) { onSelect(tab) }
                    .semantics { this.selected = active }
                    .padding(horizontal = 14.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjText(
                    text = tab.label,
                    style = YjDesign.typography.caption,
                    color = if (active) colors.onPrimary else colors.textSecondary,
                    maxLines = 1,
                )
                if (unread > 0) UnreadBadge(count = unread, active = active)
            }
        }
    }
}

@Composable
private fun UnreadBadge(count: Int, active: Boolean = false) {
    val colors = YjDesign.colors
    Box(
        modifier = Modifier
            .clip(CircleShape)
            .background(if (active) colors.surface else colors.danger)
            .padding(horizontal = 5.dp, vertical = 1.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = if (count > 99) "99+" else count.toString(),
            style = YjDesign.typography.label,
            color = if (active) colors.primary else colors.onPrimary,
            maxLines = 1,
        )
    }
}

private fun unreadCount(tab: MessageTab, summary: MessageSummaryResponse?): Int {
    val value = summary ?: return 0
    return when (tab) {
        MessageTab.All -> value.likes + value.comments + value.mentions + value.system
        MessageTab.Likes -> value.likes
        MessageTab.Comments -> value.comments
        MessageTab.Mentions -> value.mentions
        MessageTab.System -> value.system
        MessageTab.Chat -> value.chat
    }
}

@Composable
private fun ChatTabContent(summary: MessageSummaryResponse?, onOpenChat: () -> Unit) {
    val colors = YjDesign.colors
    val unread = summary?.chat ?: 0
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjCard(modifier = Modifier.fillMaxWidth()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(colors.primarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    YjIcon(type = YjIconType.Mail, size = 20.dp, color = colors.primary)
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        YjText(
                            text = "管理团队",
                            style = YjDesign.typography.subtitle,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        if (unread > 0) UnreadBadge(count = unread)
                    }
                    YjText(
                        text = "与论坛管理团队的私密会话",
                        style = YjDesign.typography.caption,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
            }
            YjText(
                text = if (unread > 0) "$unread 条未读消息" else "暂无未读消息",
                style = if (unread > 0) YjDesign.typography.bodyStrong else YjDesign.typography.caption,
                color = if (unread > 0) colors.primary else colors.textTertiary,
                maxLines = 1,
            )
            YjButton(
                text = "进入聊天",
                onClick = onOpenChat,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        YjText(
            text = "仅你与论坛管理团队可见，其他人看不到这段会话。",
            style = YjDesign.typography.caption,
            color = colors.textTertiary,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun MessageFeed(
    state: MessagesState,
    container: AppContainer,
    onOpenPost: (String) -> Unit,
    onOpenWorld: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val listState = rememberLazyListState()
    LaunchedEffect(state.tab) { listState.scrollToItem(0) }
    LaunchedEffect(listState, state.tab) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                if (lastVisible >= 0 && lastVisible >= state.items.size - 2) state.loadMore()
            }
    }
    when {
        state.loading && state.items.isEmpty() -> Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            YjSpinner(contentDescription = "消息加载中")
        }

        state.items.isEmpty() && state.error != null -> YjEmpty(
            text = state.error ?: "加载失败",
            modifier = Modifier.fillMaxSize(),
            action = {
                YjButton(text = "重试", onClick = { state.refresh() })
            },
        )

        state.items.isEmpty() -> YjEmpty(text = "暂无消息", modifier = Modifier.fillMaxSize())

        else -> YjPullRefresh(
            refreshing = state.refreshing,
            onRefresh = { state.refresh() },
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                items(items = state.items, key = { it.key }) { item ->
                    MessageRow(
                        item = item,
                        showKind = state.tab == MessageTab.All,
                        container = container,
                        onOpenPost = onOpenPost,
                        onOpenWorld = onOpenWorld,
                        onOpenUser = onOpenUser,
                    )
                }
                state.error?.let { message ->
                    item(key = "feed-error") {
                        FeedFooterError(message = message, onRetry = { state.refresh() })
                    }
                }
                if (state.hasMore) {
                    item(key = "feed-more") {
                        YjButton(
                            text = "加载更多",
                            onClick = { state.loadMore() },
                            modifier = Modifier.fillMaxWidth(),
                            loading = state.loadingMore,
                            variant = YjButtonVariant.Secondary,
                        )
                    }
                } else {
                    item(key = "feed-end") {
                        YjText(
                            text = "没有更多消息了",
                            style = YjDesign.typography.caption,
                            color = YjDesign.colors.textTertiary,
                            maxLines = 1,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FeedFooterError(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surface)
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        YjText(
            text = message,
            modifier = Modifier.weight(1f),
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textSecondary,
            maxLines = 2,
        )
        YjTextButton(text = "重试", onClick = onRetry)
    }
}

@Composable
private fun MessageRow(
    item: MessageFeedItem,
    showKind: Boolean,
    container: AppContainer,
    onOpenPost: (String) -> Unit,
    onOpenWorld: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    if (item is MessageFeedItem.System) {
        SystemMessageRow(item = item, container = container)
        return
    }
    val colors = YjDesign.colors
    val onClick = primaryAction(item = item, toast = container.toast, onOpenPost = onOpenPost, onOpenWorld = onOpenWorld)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(YjSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        val actorId = item.actorId
        YjAvatar(
            url = resolveMediaUrl(item.actorAvatar),
            name = item.actorName.ifBlank { "匿名" },
            size = 38.dp,
            modifier = if (actorId.isNotBlank()) {
                Modifier.clickable(role = Role.Button) { onOpenUser(actorId) }
            } else {
                Modifier
            },
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YjText(
                    text = item.actorName.ifBlank { "匿名" },
                    modifier = Modifier.weight(1f),
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (showKind) YjChip(text = item.kindLabel)
                YjText(
                    text = timeAgo(item.createdAt),
                    modifier = Modifier.padding(start = 6.dp),
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            YjText(
                text = item.actionText,
                style = YjDesign.typography.caption,
                color = colors.textSecondary,
                maxLines = 1,
            )
            val title = item.titleText
            if (title.isNotBlank()) {
                YjText(
                    text = title,
                    style = YjDesign.typography.body,
                    color = colors.textPrimary,
                    maxLines = 2,
                )
            }
            val excerpt = item.excerptText
            if (excerpt.isNotBlank()) {
                YjText(
                    text = excerpt,
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                    maxLines = 2,
                )
            }
        }
        YjIcon(type = YjIconType.ChevronRight, size = 16.dp, color = colors.textTertiary)
    }
}

@Composable
private fun SystemMessageRow(item: MessageFeedItem.System, container: AppContainer) {
    val colors = YjDesign.colors
    val context = LocalContext.current
    val link = item.dto.link.trim()
    val onClick: (() -> Unit)? = if (link.isNotBlank()) {
        {
            if (!openExternalLink(context, link)) {
                container.toast.error("无法打开链接")
            }
        }
    } else {
        null
    }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(colors.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                YjIcon(type = YjIconType.System, size = 16.dp, color = colors.primary)
            }
            YjText(
                text = item.dto.title.ifBlank { "系统通知" },
                modifier = Modifier.weight(1f),
                style = YjDesign.typography.bodyStrong,
                color = colors.textPrimary,
                maxLines = 2,
            )
            YjText(
                text = timeAgo(item.createdAt),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        val body = item.dto.bodyHtml
        if (body.isNotBlank()) {
            RichText(html = body, contentRepository = container.contentRepository)
        }
        if (link.isNotBlank()) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                YjText(
                    text = "查看详情",
                    modifier = Modifier.weight(1f),
                    style = YjDesign.typography.caption,
                    color = colors.primary,
                    maxLines = 1,
                )
                YjIcon(type = YjIconType.External, size = 14.dp, color = colors.primary)
            }
        }
    }
}

private fun primaryAction(
    item: MessageFeedItem,
    toast: YjToastController,
    onOpenPost: (String) -> Unit,
    onOpenWorld: () -> Unit,
): () -> Unit = when (item) {
    is MessageFeedItem.Like -> {
        if (item.dto.targetType == "character") {
            { toast.warning("角色详情暂不支持从消息中心打开") }
        } else {
            val postId = item.dto.postId
            { if (postId.isBlank()) toast.warning("相关帖子不存在或已删除") else onOpenPost(postId) }
        }
    }
    is MessageFeedItem.Comment -> {
        val postId = item.dto.postId
        { if (postId.isBlank()) toast.warning("帖子不存在或已删除") else onOpenPost(postId) }
    }
    is MessageFeedItem.Mention -> {
        val isWorld = item.dto.kind == "world"
        val postId = item.dto.postId
        {
            if (isWorld) {
                toast.show("在世界频道提到了你")
                onOpenWorld()
            } else if (postId.isBlank()) {
                toast.warning("帖子不存在或已删除")
            } else {
                onOpenPost(postId)
            }
        }
    }
    is MessageFeedItem.System -> ({})
}

/** 相对路径补全为站点绝对地址；http(s)/mailto 原样使用。打开失败返回 false。 */
private fun openExternalLink(context: Context, raw: String): Boolean {
    val value = raw.trim()
    if (value.isEmpty()) return false
    val target = when {
        value.startsWith("http://", ignoreCase = true) -> value
        value.startsWith("https://", ignoreCase = true) -> value
        value.startsWith("mailto:", ignoreCase = true) -> value
        else -> resolveMediaUrl(if (value.startsWith("/")) value else "/$value") ?: return false
    }
    return try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, target.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        true
    } catch (_: Exception) {
        false
    }
}
