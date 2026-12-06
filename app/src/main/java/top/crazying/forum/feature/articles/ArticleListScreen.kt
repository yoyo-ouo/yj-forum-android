package top.crazying.forum.feature.articles

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.FeedItemDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.data.repository.FeedRepository
import top.crazying.forum.di.AppContainer

private const val RANDOM_ARTICLE_LIMIT = 6

/** 文章图标块：与会馆文章卡片保持一致的扁平紫色。 */
private val ArticleListAccent = Color(0xFF7A6BAE)

private val ARTICLE_HTML_TAG_RE = Regex("<[^>]+>")

private fun Throwable.articleListErrorMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "加载失败，请稍后重试"

private fun articleAuthorName(item: FeedItemDto): String =
    item.author?.name?.takeIf { it.isNotBlank() }
        ?: item.userName.takeIf { it.isNotBlank() }
        ?: "匿名"

private class ArticleFeedState(
    private val feedRepository: FeedRepository,
    private val contentRepository: ContentRepository,
    private val scope: CoroutineScope,
) {
    var random by mutableStateOf<List<FeedItemDto>>(emptyList())
        private set
    var items by mutableStateOf<List<FeedItemDto>>(emptyList())
        private set
    var hasMore by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var errorFromRefresh by mutableStateOf(false)
        private set
    private var page = 1

    fun refresh() {
        if (loading || refreshing) return
        val initial = items.isEmpty()
        if (initial) loading = true else refreshing = true
        error = null
        scope.launch {
            try {
                val randomResponse = try {
                    feedRepository.randomArticles(RANDOM_ARTICLE_LIMIT)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {
                    null
                }
                val response = contentRepository.articles(1)
                random = randomResponse?.items.orEmpty()
                items = response.items
                page = 1
                hasMore = response.hasMore
                errorFromRefresh = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.articleListErrorMessage()
                errorFromRefresh = true
            } finally {
                loading = false
                refreshing = false
            }
        }
    }

    fun loadMore() {
        if (loading || refreshing || loadingMore || !hasMore) return
        loadingMore = true
        scope.launch {
            val next = page + 1
            try {
                val response = contentRepository.articles(next)
                val known = items.mapTo(HashSet()) { it.id }
                items = items + response.items.filter { it.id !in known }
                page = next
                hasMore = response.hasMore
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.articleListErrorMessage()
                errorFromRefresh = false
            } finally {
                loadingMore = false
            }
        }
    }
}

/** 文章列表：随机推荐 + 全部文章分页；下拉刷新；点击进入详情。 */
@Composable
fun ArticleListScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenArticle: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val feedRepository = container.feedRepository
    val contentRepository = container.contentRepository
    val scope = rememberCoroutineScope()
    val state = remember(feedRepository, contentRepository) {
        ArticleFeedState(feedRepository, contentRepository, scope)
    }
    val listState = rememberLazyListState()

    LaunchedEffect(state) { state.refresh() }
    LaunchedEffect(listState, state) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
        }.collect { (last, total) ->
            if (total > 0 && last >= total - 3) state.loadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        YjTopBar(
            title = "会馆文章",
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = onBack,
                    contentDescription = "返回",
                )
            },
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                state.loading && state.items.isEmpty() -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    YjSpinner(size = 28.dp, contentDescription = "文章加载中")
                }

                state.items.isEmpty() && state.error != null -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    YjEmpty(
                        text = state.error ?: "加载失败，请稍后重试",
                        modifier = Modifier.fillMaxWidth(),
                        action = { YjButton(text = "重试", onClick = { state.refresh() }) },
                    )
                }

                state.items.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    YjEmpty(
                        text = "暂无会馆文章",
                        modifier = Modifier.fillMaxWidth(),
                        action = { YjTextButton(text = "刷新", onClick = { state.refresh() }) },
                    )
                }

                else -> YjPullRefresh(
                    refreshing = state.refreshing,
                    onRefresh = { state.refresh() },
                ) {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(bottom = YjSpacing.xxl),
                        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    ) {
                        item(key = "articles-header") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = YjSpacing.xl, vertical = YjSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                YjText(
                                    text = "会馆文章",
                                    style = YjDesign.typography.title,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                )
                                YjText(
                                    text = "各会馆执笔的考据、故事与记事",
                                    style = YjDesign.typography.caption,
                                    color = colors.textSecondary,
                                    maxLines = 2,
                                )
                            }
                        }
                        if (state.random.isNotEmpty()) {
                            item(key = "random-title") {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(start = YjSpacing.lg, end = YjSpacing.lg, top = YjSpacing.sm),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    YjSectionTitle(text = "随机推荐", modifier = Modifier.weight(1f))
                                }
                            }
                            item(key = "random-row") {
                                LazyRow(
                                    modifier = Modifier.fillMaxWidth(),
                                    contentPadding = PaddingValues(horizontal = YjSpacing.lg),
                                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
                                ) {
                                    items(items = state.random, key = { it.id }) { item ->
                                        RandomArticleCard(
                                            item = item,
                                            onClick = { onOpenArticle(item.id) },
                                        )
                                    }
                                }
                            }
                        }
                        item(key = "all-title") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = YjSpacing.lg, end = YjSpacing.lg, top = YjSpacing.sm),
                            ) {
                                YjSectionTitle(text = "全部文章")
                            }
                        }
                        items(items = state.items, key = { it.id }) { item ->
                            ArticleListRow(
                                item = item,
                                onClick = { onOpenArticle(item.id) },
                            )
                        }
                        item(key = "articles-footer") {
                            ArticleListFooter(
                                loadingMore = state.loadingMore,
                                hasMore = state.hasMore,
                                error = state.error,
                                errorFromRefresh = state.errorFromRefresh,
                                onLoadMore = { state.loadMore() },
                                onRetry = { if (state.errorFromRefresh) state.refresh() else state.loadMore() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleListFooter(
    loadingMore: Boolean,
    hasMore: Boolean,
    error: String?,
    errorFromRefresh: Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        when {
            loadingMore -> YjSpinner(size = 22.dp, contentDescription = "加载更多文章")

            error != null && !errorFromRefresh -> {
                YjText(
                    text = error,
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.danger,
                    textAlign = TextAlign.Center,
                )
                YjTextButton(text = "重试", onClick = onRetry)
            }

            hasMore -> YjButton(
                text = "加载更多",
                onClick = onLoadMore,
                modifier = Modifier.fillMaxWidth(),
                variant = YjButtonVariant.Secondary,
            )

            else -> YjText(
                text = "没有更多文章了",
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.sm),
            )
        }
    }
}

@Composable
private fun RandomArticleCard(item: FeedItemDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val guildColor = remember(item.guildThemeColor) { parseHexColor(item.guildThemeColor) }
    Column(
        modifier = Modifier
            .width(232.dp)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                role = Role.Button,
                onClickLabel = "阅读文章",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.xs),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.xs),
        ) {
            YjChip(
                text = "文章",
                background = ArticleListAccent.copy(alpha = 0.14f),
                contentColor = ArticleListAccent,
            )
            item.guildName?.takeIf { it.isNotBlank() }?.let { guild ->
                YjChip(
                    text = guild,
                    background = guildColor.copy(alpha = 0.14f),
                    contentColor = guildColor,
                )
            }
        }
        YjText(
            text = item.title.ifBlank { "无标题文章" },
            style = YjDesign.typography.subtitle,
            color = colors.textPrimary,
            maxLines = 2,
        )
        YjText(
            text = listOf(articleAuthorName(item), timeAgo(item.updatedAt ?: item.createdAt))
                .filter { it.isNotBlank() }
                .joinToString(" · "),
            style = YjDesign.typography.label,
            color = colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun ArticleListRow(item: FeedItemDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val guildColor = remember(item.guildThemeColor) { parseHexColor(item.guildThemeColor) }
    val summary = remember(item.summary) { item.summary.replace(ARTICLE_HTML_TAG_RE, "").trim() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                role = Role.Button,
                onClickLabel = "阅读文章",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(ArticleListAccent),
            contentAlignment = Alignment.Center,
        ) {
            YjIcon(type = YjIconType.Journal, size = 20.dp, color = Color.White)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.xs),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.xs),
            ) {
                item.guildName?.takeIf { it.isNotBlank() }?.let { guild ->
                    YjChip(
                        text = guild,
                        background = guildColor.copy(alpha = 0.14f),
                        contentColor = guildColor,
                    )
                }
                YjText(
                    text = articleAuthorName(item),
                    style = YjDesign.typography.label,
                    color = colors.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                YjText(
                    text = timeAgo(item.updatedAt ?: item.createdAt).ifBlank { "—" },
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            YjText(
                text = item.title.ifBlank { "无标题文章" },
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 2,
            )
            if (summary.isNotBlank()) {
                YjText(
                    text = summary,
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                    maxLines = 2,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                ArticleListStat(icon = YjIconType.Eye, text = formatCount(item.views))
                ArticleListStat(icon = YjIconType.Profile, text = formatCount(item.participantsCount))
            }
        }
    }
}

@Composable
private fun ArticleListStat(icon: YjIconType, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        YjIcon(type = icon, size = 13.dp, color = YjDesign.colors.textTertiary)
        YjText(
            text = text,
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}
