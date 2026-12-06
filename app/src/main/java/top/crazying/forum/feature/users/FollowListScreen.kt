package top.crazying.forum.feature.users

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSkeleton
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.UserBriefDto
import top.crazying.forum.di.AppContainer

/**
 * 关注/粉丝/共同关注列表：三个页签共用分页列表，行内可关注/取关（自己除外）。
 */
@Composable
fun FollowListScreen(
    container: AppContainer,
    userId: String,
    initialTab: String,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val state = remember(container, userId) { FollowListState(container, scope) }
    var tab by rememberSaveable(userId, initialTab) {
        mutableStateOf(FollowTab.fromKey(initialTab))
    }
    val listState = rememberLazyListState()
    val error = state.error

    LaunchedEffect(userId, tab) {
        state.open(userId, tab)
        listState.scrollToItem(0)
    }
    LaunchedEffect(listState, userId, tab) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                val total = listState.layoutInfo.totalItemsCount
                if (total > 0 && lastVisible >= total - 3) {
                    state.loadMore()
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "关注与粉丝",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
        )
        FollowTabBar(selected = tab, onSelect = { tab = it })
        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            state = listState,
            contentPadding = PaddingValues(top = YjSpacing.xs, bottom = YjSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            when {
                state.users.isEmpty() && state.loading -> item(key = "follow-loading") { FollowLoadingBlock() }

                state.users.isEmpty() && error != null -> item(key = "follow-error") {
                    FollowErrorBlock(message = error, onRetry = { state.retry() })
                }

                state.users.isEmpty() -> item(key = "follow-empty") {
                    YjEmpty(text = followEmptyText(tab), modifier = Modifier.fillMaxWidth())
                }

                else -> {
                    items(state.users, key = { "follow-${it.id}" }) { user ->
                        FollowUserRow(
                            user = user,
                            busy = state.busyIds.contains(user.id),
                            onToggle = { state.toggleFollow(user) },
                            onClick = { onOpenUser(user.id) },
                        )
                    }
                    if (state.loadingMore) {
                        item(key = "follow-more") { FollowMoreLoadingRow() }
                    } else if (!state.hasMore) {
                        item(key = "follow-end") { FollowEndRow() }
                    }
                }
            }
        }
    }
}

private fun followEmptyText(tab: FollowTab): String = when (tab) {
    FollowTab.Following -> "还没有关注任何人"
    FollowTab.Followers -> "还没有粉丝"
    FollowTab.Mutual -> "没有共同关注的人"
}

@Composable
private fun FollowTabBar(selected: FollowTab, onSelect: (FollowTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FollowTab.entries.forEach { tab ->
            val active = tab == selected
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 38.dp)
                    .clip(YjDesign.shapes.pill)
                    .background(if (active) YjDesign.colors.primarySoft else Color.Transparent)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    ),
                contentAlignment = Alignment.Center,
            ) {
                YjText(
                    text = tab.label,
                    style = if (active) YjDesign.typography.bodyStrong else YjDesign.typography.body,
                    color = if (active) YjDesign.colors.primary else YjDesign.colors.textTertiary,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

@Composable
private fun FollowUserRow(
    user: UserBriefDto,
    busy: Boolean,
    onToggle: () -> Unit,
    onClick: () -> Unit,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开用户主页",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjAvatar(url = resolveMediaUrl(user.avatar), name = user.name, size = 44.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YjText(
                    text = user.name.ifBlank { "未命名" },
                    modifier = Modifier.weight(1f, fill = false),
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (user.prefix.isNotBlank()) YjChip(text = user.prefix)
                if (user.isMutual) {
                    YjChip(
                        text = "互关",
                        background = colors.success.copy(alpha = 0.12f),
                        contentColor = colors.success,
                    )
                }
            }
            YjText(
                text = user.intro.ifBlank { "这个人很懒，什么都没留下~" },
                style = YjDesign.typography.caption,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
        if (!user.isSelf) {
            YjButton(
                text = if (user.isFollowing) "已关注" else "+ 关注",
                onClick = onToggle,
                enabled = !busy,
                loading = busy,
                variant = if (user.isFollowing) YjButtonVariant.Secondary else YjButtonVariant.Primary,
            )
        }
    }
}

@Composable
private fun FollowLoadingBlock() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        repeat(4) {
            YjSkeleton(height = 68.dp)
        }
    }
}

@Composable
private fun FollowErrorBlock(message: String, onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(YjSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        YjText(
            text = message,
            style = YjDesign.typography.body,
            color = YjDesign.colors.danger,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(YjSpacing.md))
        YjButton(text = "重试", onClick = onRetry, variant = YjButtonVariant.Secondary)
    }
}

@Composable
private fun FollowMoreLoadingRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjSpinner(size = 18.dp, strokeWidth = 2.dp, contentDescription = "加载更多")
        Spacer(Modifier.width(YjSpacing.sm))
        YjText(
            text = "加载中…",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun FollowEndRow() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.md),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = "没有更多了",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}
