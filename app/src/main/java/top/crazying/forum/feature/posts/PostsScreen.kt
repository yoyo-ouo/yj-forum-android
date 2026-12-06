package top.crazying.forum.feature.posts

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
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
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjBottomSheet
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSheetAction
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.repository.SessionState
import top.crazying.forum.di.AppContainer

/**
 * 帖子一级页：顶栏与选项栏同在一个 LazyColumn 里（顶栏滚出、选项栏粘性），
 * 推荐/会馆/期刊/文章四个子页切换同一列表的 items，不嵌套可滚动列表。
 *
 * onOpenGuild 按需求只保留路由签名：会馆子页仅展示会馆信息，不实现进入会馆详情。
 */
@OptIn(ExperimentalFoundationApi::class)
@Suppress("UNUSED_PARAMETER")
@Composable
fun PostsScreen(
    container: AppContainer,
    onOpenPost: (String) -> Unit,
    onOpenGuild: (String) -> Unit,
    onOpenJournal: (Long) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenReport: (String) -> Unit,
    onOpenFunctionNav: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val session by container.authRepository.state.collectAsState()
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val state = remember(container) { PostsState(container, scope) }
    var tab by rememberSaveable { mutableStateOf(PostsTab.Recommended) }
    var sheetPost by remember { mutableStateOf<PostItemDto?>(null) }

    LaunchedEffect(tab) {
        listState.scrollToItem(0)
        state.ensureLoaded(tab)
        state.refreshUnread()
    }

    // 推荐：用 snapshotFlow 监听最后一个可见项，接近底部（最后 3 项）时自动补 20 条。
    LaunchedEffect(listState, tab) {
        if (tab != PostsTab.Recommended && tab != PostsTab.Forum) return@LaunchedEffect
        snapshotFlow {
            val info = listState.layoutInfo
            info.visibleItemsInfo.lastOrNull()?.index ?: -1
        }.collect { lastVisible ->
            if (tab == PostsTab.Recommended) {
                val total = state.recommendedPosts.size
                if (total > 0 && lastVisible >= total - 1) {
                    state.loadMoreRecommended()
                }
            } else {
                val total = state.forumPosts.size
                if (total > 0 && lastVisible >= total + 1) {
                    state.loadMoreForum()
                }
            }
        }
    }

    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomPadding = YjSizes.bottomBarHeight + navBottom + YjSpacing.lg

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding(),
    ) {
        if (tab == PostsTab.Guilds) {
            // 会馆子页不做下拉刷新。
            PostsList(
                state = state,
                tab = tab,
                session = session,
                listState = listState,
                bottomPadding = bottomPadding,
                onSelectTab = { next -> tab = next },
                onOpenFunctionNav = onOpenFunctionNav,
                onMore = { sheetPost = it },
                onOpenJournal = onOpenJournal,
                onOpenPost = onOpenPost,
                onOpenArticle = onOpenArticle,
                onOpenSearch = onOpenSearch,
                onOpenMessages = onOpenMessages,
                onOpenUser = onOpenUser,
            )
        } else {
            YjPullRefresh(
                refreshing = state.isRefreshing(tab),
                onRefresh = { state.refresh(tab) },
            ) {
                PostsList(
                    state = state,
                    tab = tab,
                    session = session,
                    listState = listState,
                    bottomPadding = bottomPadding,
                    onSelectTab = { next -> tab = next },
                    onOpenFunctionNav = onOpenFunctionNav,
                    onMore = { sheetPost = it },
                    onOpenJournal = onOpenJournal,
                    onOpenPost = onOpenPost,
                    onOpenArticle = onOpenArticle,
                    onOpenSearch = onOpenSearch,
                    onOpenMessages = onOpenMessages,
                    onOpenUser = onOpenUser,
                )
            }
        }

        YjBottomSheet(visible = sheetPost != null, onDismiss = { sheetPost = null }) {
            YjSheetAction(
                title = "举报",
                danger = true,
                onClick = {
                    val target = sheetPost
                    sheetPost = null
                    if (target != null) onOpenReport(target.id)
                },
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PostsList(
    state: PostsState,
    tab: PostsTab,
    session: SessionState,
    listState: LazyListState,
    bottomPadding: Dp,
    onSelectTab: (PostsTab) -> Unit,
    onOpenFunctionNav: () -> Unit,
    onMore: (PostItemDto) -> Unit,
    onOpenJournal: (Long) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenSearch: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenUser: (String) -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = bottomPadding),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        item(key = "posts-top-bar") {
            PostsTopBar(
                session = session,
                onOpenSearch = onOpenSearch,
                onOpenMessages = onOpenMessages,
                onOpenUser = onOpenUser,
                unreadCount = state.unreadCount,
            )
        }
        stickyHeader(key = "posts-tab-bar") {
            PostsTabBar(
                selected = tab,
                onSelect = onSelectTab,
                onOpenFunctionNav = onOpenFunctionNav,
            )
        }
        when (tab) {
            PostsTab.Recommended -> recommendedSection(
                state = state,
                onMore = onMore,
                onRetry = { state.retry(PostsTab.Recommended) },
                onOpenPost = onOpenPost,
            )

            PostsTab.Forum -> forumSection(
                state = state,
                onOpenPost = onOpenPost,
                onRetry = { state.retry(PostsTab.Forum) },
                onLoadMore = { state.loadMoreForum() },
            )

            PostsTab.Guilds -> guildsSection(
                state = state,
                onMore = onMore,
                onRetry = { state.retry(PostsTab.Guilds) },
                onRetryGuild = { state.retryGuild(it) },
                onLoadMoreGuild = { state.loadMoreGuild(it) },
                onOpenPost = onOpenPost,
            )

            PostsTab.Journals -> journalsSection(
                state = state,
                onOpenJournal = onOpenJournal,
                onRetry = { state.retry(PostsTab.Journals) },
                onLoadMore = { state.loadMoreJournals() },
            )

            PostsTab.Articles -> articlesSection(
                state = state,
                onRetry = { state.retry(PostsTab.Articles) },
                onLoadMore = { state.loadMoreArticles() },
                onOpenArticle = onOpenArticle,
            )
        }
    }
}

@Composable
private fun PostsTopBar(
    session: SessionState,
    onOpenSearch: () -> Unit,
    onOpenMessages: () -> Unit,
    onOpenUser: (String) -> Unit,
    unreadCount: Int,
) {
    val colors = YjDesign.colors
    val user = (session as? SessionState.LoggedIn)?.user
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(androidx.compose.foundation.shape.CircleShape)
                .clickable(role = androidx.compose.ui.semantics.Role.Button) {
                    user?.id?.takeIf { it.isNotBlank() }?.let(onOpenUser)
                },
        ) {
            YjAvatar(
                url = resolveMediaUrl(user?.avatar),
                name = user?.name,
                size = 36.dp,
            )
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .height(38.dp)
                .clip(YjDesign.shapes.pill)
                .background(colors.surfaceInput)
                .clickable(role = androidx.compose.ui.semantics.Role.Button, onClick = onOpenSearch)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            YjIcon(type = YjIconType.Search, size = 18.dp, color = colors.textTertiary)
            YjText(
                text = "搜搜什么好呢......",
                style = YjDesign.typography.body,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        Box(contentAlignment = Alignment.TopEnd) {
            YjIconButton(
                type = YjIconType.Mail,
                onClick = onOpenMessages,
                contentDescription = "消息",
                tint = colors.textSecondary,
            )
            if (unreadCount > 0) {
                Box(
                    modifier = Modifier
                        .padding(top = 8.dp, end = 6.dp)
                        .size(8.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(colors.danger),
                )
            }
        }
    }
}

@Composable
private fun PostsTabBar(
    selected: PostsTab,
    onSelect: (PostsTab) -> Unit,
    onOpenFunctionNav: () -> Unit,
) {
    val colors = YjDesign.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.background)
            .padding(start = YjSpacing.sm, end = YjSpacing.xs, top = 2.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PostsTab.entries.forEach { tab ->
            PostsTabItem(
                tab = tab,
                active = tab == selected,
                onSelect = { onSelect(tab) },
            )
        }
        Spacer(Modifier.weight(1f))
        YjIconButton(
            type = YjIconType.Menu,
            onClick = onOpenFunctionNav,
            contentDescription = "功能导航",
            tint = colors.textSecondary,
        )
    }
}

@Composable
private fun PostsTabItem(tab: PostsTab, active: Boolean, onSelect: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(YjDesign.shapes.pill)
            .background(if (active) colors.primarySoft else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = onSelect,
            )
            .padding(horizontal = 10.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = tab.label,
            style = if (active) YjDesign.typography.bodyStrong else YjDesign.typography.body,
            color = if (active) colors.primary else colors.textTertiary,
            maxLines = 1,
        )
    }
}
