package top.crazying.forum.feature.articles

import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.FeedItemDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer

/** 会馆文章图标块：需求指定的扁平紫色（设计令牌无紫色，此处局部定义）。 */
private val ArticleAccent = Color(0xFF7A6BAE)

private val HTML_TAG_RE = Regex("<[^>]+>")

private fun Throwable.articleErrorMessage(): String =
    (this as? ApiException)?.message?.takeIf { it.isNotBlank() } ?: "加载失败，请稍后重试"

private fun articleAuthor(item: FeedItemDto): String =
    item.author?.name?.takeIf { it.isNotBlank() }
        ?: item.userName.takeIf { it.isNotBlank() }
        ?: "匿名"

private class ArticleListState(
    private val repository: ContentRepository,
    private val scope: CoroutineScope,
) {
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
                val response = repository.articles(1)
                items = response.items
                page = 1
                hasMore = response.hasMore
                errorFromRefresh = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.articleErrorMessage()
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
                val response = repository.articles(next)
                val known = items.mapTo(HashSet()) { it.id }
                items = items + response.items.filter { it.id !in known }
                page = next
                hasMore = response.hasMore
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.articleErrorMessage()
                errorFromRefresh = false
            } finally {
                loadingMore = false
            }
        }
    }
}

/** 会馆文章列表（全部会馆、按发布时间倒序）；列表自包含滚动，卡片仅供阅读不响应点击。 */
@Composable
fun ArticleListContent(container: AppContainer, modifier: Modifier = Modifier) {
    val palette = YjDesign.colors
    val repository = container.contentRepository
    val scope = rememberCoroutineScope()
    val state = remember(repository) { ArticleListState(repository, scope) }
    LaunchedEffect(state) { state.refresh() }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.loading && state.items.isEmpty() -> YjSpinner(
                modifier = Modifier.align(Alignment.Center),
                contentDescription = "文章加载中",
            )

            state.items.isEmpty() && state.error != null -> YjEmpty(
                text = state.error.orEmpty(),
                modifier = Modifier.fillMaxSize(),
                action = { YjButton(text = "重试", onClick = { state.refresh() }) },
            )

            state.items.isEmpty() -> YjEmpty(
                text = "暂无会馆文章",
                modifier = Modifier.fillMaxSize(),
            )

            else -> YjPullRefresh(
                refreshing = state.refreshing,
                onRefresh = { state.refresh() },
            ) {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 6.dp,
                        bottom = YjSizes.bottomBarHeight + YjSpacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.items, key = { it.id }) { item -> ArticleCard(item = item) }
                    state.error?.let { message ->
                        item(key = "footer-error") {
                            ArticleFooterError(
                                message = message,
                                onRetry = { if (state.errorFromRefresh) state.refresh() else state.loadMore() },
                            )
                        }
                    }
                    if (state.hasMore) {
                        item(key = "load-more") {
                            YjButton(
                                text = "加载更多",
                                onClick = { state.loadMore() },
                                modifier = Modifier.fillMaxWidth(),
                                loading = state.loadingMore,
                                variant = YjButtonVariant.Secondary,
                            )
                        }
                    } else {
                        item(key = "list-end") {
                            YjText(
                                text = "没有更多文章了",
                                style = YjDesign.typography.caption,
                                color = palette.textTertiary,
                                maxLines = 1,
                                textAlign = TextAlign.Center,
                                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ArticleFooterError(message: String, onRetry: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surface)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        YjText(
            text = message,
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textSecondary,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        YjTextButton(text = "重试", onClick = onRetry)
    }
}

@Composable
private fun ArticleCard(item: FeedItemDto) {
    val palette = YjDesign.colors
    val guildColor = remember(item.guildThemeColor) { parseHexColor(item.guildThemeColor) }
    val summary = remember(item.summary) { item.summary.replace(HTML_TAG_RE, "").trim() }
    val author = remember(item) { articleAuthor(item) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(palette.surface)
            .padding(14.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(ArticleAccent),
            contentAlignment = Alignment.Center,
        ) {
            YjIcon(type = YjIconType.Journal, size = 20.dp, color = Color.White)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjChip(
                    text = "文章",
                    background = ArticleAccent.copy(alpha = 0.14f),
                    contentColor = ArticleAccent,
                )
                item.guildName?.takeIf { it.isNotBlank() }?.let { guild ->
                    YjChip(
                        text = guild,
                        background = guildColor.copy(alpha = 0.14f),
                        contentColor = guildColor,
                    )
                }
                YjText(
                    text = author,
                    style = YjDesign.typography.label,
                    color = palette.textSecondary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                YjText(
                    text = timeAgo(item.updatedAt ?: item.createdAt).ifBlank { "—" },
                    style = YjDesign.typography.label,
                    color = palette.textTertiary,
                    maxLines = 1,
                )
            }
            YjText(
                text = item.title.ifBlank { "无标题文章" },
                style = YjDesign.typography.subtitle,
                color = palette.textPrimary,
                maxLines = 2,
            )
            if (summary.isNotBlank()) {
                YjText(
                    text = summary,
                    style = YjDesign.typography.body,
                    color = palette.textSecondary,
                    maxLines = 3,
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                ArticleStat(icon = YjIconType.Eye, text = formatCount(item.views))
                ArticleStat(
                    icon = YjIconType.Edit,
                    text = "执笔 $author",
                    modifier = Modifier.weight(1f),
                )
                ArticleStat(icon = YjIconType.Profile, text = formatCount(item.participantsCount))
            }
        }
    }
}

@Composable
private fun ArticleStat(icon: YjIconType, text: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier,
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
