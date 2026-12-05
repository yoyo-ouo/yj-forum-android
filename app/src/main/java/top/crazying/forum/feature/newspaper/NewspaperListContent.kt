package top.crazying.forum.feature.newspaper

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatDateCn
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.NewspaperIssueDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer

/** 期刊列表页大小：与服务端默认一致。 */
private const val ISSUE_PAGE_SIZE = 12

private fun Throwable.issueErrorMessage(): String =
    (this as? ApiException)?.message?.takeIf { it.isNotBlank() } ?: "加载失败，请稍后重试"

internal fun formatIssueNo(value: Int): String = value.toString().padStart(3, '0')

/** 期刊列表状态：自包含分页 + 下拉刷新，不依赖页面级 ViewModel。 */
private class NewspaperListState(
    private val repository: ContentRepository,
    private val scope: CoroutineScope,
) {
    var issues by mutableStateOf<List<NewspaperIssueDto>>(emptyList())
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
        val initial = issues.isEmpty()
        if (initial) loading = true else refreshing = true
        error = null
        scope.launch {
            try {
                val response = repository.newspaperIssues(page = 1, pageSize = ISSUE_PAGE_SIZE)
                issues = response.items
                page = 1
                hasMore = response.hasMore
                errorFromRefresh = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.issueErrorMessage()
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
                val response = repository.newspaperIssues(page = next, pageSize = ISSUE_PAGE_SIZE)
                val known = issues.mapTo(HashSet()) { it.id }
                issues = issues + response.items.filter { it.id !in known }
                page = next
                hasMore = response.hasMore
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.issueErrorMessage()
                errorFromRefresh = false
            } finally {
                loadingMore = false
            }
        }
    }
}

/** 期刊列表内容：供帖子页“期刊”子标签与期刊一级页共用（自包含滚动）。 */
@Composable
fun NewspaperListContent(
    container: AppContainer,
    onOpenIssue: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val palette = YjDesign.colors
    val repository = container.contentRepository
    val scope = rememberCoroutineScope()
    val state = remember(repository) { NewspaperListState(repository, scope) }
    LaunchedEffect(state) { state.refresh() }

    Box(modifier = modifier.fillMaxSize()) {
        when {
            state.loading && state.issues.isEmpty() -> YjSpinner(
                modifier = Modifier.align(Alignment.Center),
                contentDescription = "期刊加载中",
            )

            state.issues.isEmpty() && state.error != null -> YjEmpty(
                text = state.error.orEmpty(),
                modifier = Modifier.fillMaxSize(),
                action = { YjButton(text = "重试", onClick = { state.refresh() }) },
            )

            state.issues.isEmpty() -> YjEmpty(
                text = "还没有发布的期刊，敬请期待",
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
                    items(state.issues, key = { it.id }) { issue ->
                        IssueCard(issue = issue, onClick = { onOpenIssue(issue.id) })
                    }
                    state.error?.let { message ->
                        item(key = "footer-error") {
                            FooterError(
                                message = message,
                                onRetry = { if (state.errorFromRefresh) state.refresh() else state.loadMore() },
                            )
                        }
                    }
                    if (state.hasMore) {
                        item(key = "load-more") {
                            YjButton(
                                text = "加载更早期刊",
                                onClick = { state.loadMore() },
                                modifier = Modifier.fillMaxWidth(),
                                loading = state.loadingMore,
                                variant = YjButtonVariant.Secondary,
                            )
                        }
                    } else {
                        item(key = "list-end") {
                            YjText(
                                text = "没有更早的期刊了",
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
private fun FooterError(message: String, onRetry: () -> Unit) {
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
private fun IssueCard(issue: NewspaperIssueDto, onClick: () -> Unit) {
    val palette = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(if (pressed) palette.surfaceAlt else palette.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            ),
    ) {
        IssueCover(issue = issue)
        Column(
            modifier = Modifier.padding(YjSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            YjText(
                text = "第 ${formatIssueNo(issue.issueNo)} 期 · ${formatDateCn(issue.publishedAt ?: issue.createdAt)}",
                style = YjDesign.journal.issueNo.copy(letterSpacing = 1.sp),
                color = palette.textTertiary,
                maxLines = 1,
            )
            YjText(
                text = issue.title.ifBlank { "第 ${formatIssueNo(issue.issueNo)} 期" },
                style = YjDesign.journal.articleTitle,
                color = palette.textPrimary,
                maxLines = 2,
            )
            if (issue.summary.isNotBlank()) {
                YjText(
                    text = issue.summary,
                    style = YjDesign.typography.body,
                    color = palette.textSecondary,
                    maxLines = 3,
                )
            }
            Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                YjText(
                    text = "${issue.itemCount} 篇稿件",
                    style = YjDesign.typography.caption,
                    color = palette.textTertiary,
                    maxLines = 1,
                    modifier = Modifier.weight(1f),
                )
                YjChip(text = "已发布")
            }
        }
    }
}

@Composable
private fun IssueCover(issue: NewspaperIssueDto) {
    val palette = YjDesign.colors
    val url = resolveMediaUrl(issue.coverMediaId)
    var failed by remember(url) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.85f)
            .background(palette.primary),
    ) {
        if (url != null && !failed) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
                contentDescription = "${issue.title} 封面",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true },
            )
        } else {
            Column(
                modifier = Modifier.fillMaxSize().padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                YjText(
                    text = "YJLT FORUM JOURNAL",
                    style = YjDesign.journal.issueNo.copy(letterSpacing = 3.sp),
                    color = palette.onPrimary.copy(alpha = 0.72f),
                    maxLines = 1,
                )
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom) {
                    YjText(
                        text = "第 ${formatIssueNo(issue.issueNo)} 期",
                        style = YjDesign.journal.masthead.copy(fontSize = 30.sp),
                        color = palette.onPrimary,
                        maxLines = 1,
                    )
                    Spacer(Modifier.weight(1f))
                    YjText(
                        text = formatDateCn(issue.publishedAt ?: issue.createdAt),
                        style = YjDesign.journal.byline,
                        color = palette.onPrimary.copy(alpha = 0.75f),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
