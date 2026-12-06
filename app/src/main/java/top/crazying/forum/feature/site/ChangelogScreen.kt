package top.crazying.forum.feature.site

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.data.remote.dto.ChangelogDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.data.repository.SiteRepository
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText

private fun versionLabel(version: String): String {
    val value = version.trim()
    if (value.isEmpty()) return "—"
    return if (value.startsWith("v", ignoreCase = true)) value else "v$value"
}

private class ChangelogState(
    private val repository: SiteRepository,
    private val scope: CoroutineScope,
) {
    var items by mutableStateOf<List<ChangelogDto>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var errorFromMore by mutableStateOf(false)
        private set
    var hasMore by mutableStateOf(false)
        private set
    private var page = 1
    private var pageSize = 20

    fun refresh() {
        if (loading || loadingMore) return
        loading = true
        error = null
        scope.launch {
            try {
                val response = repository.changelogs(1)
                items = response.items
                page = response.page.coerceAtLeast(1)
                pageSize = response.pageSize.coerceAtLeast(1)
                hasMore = page * pageSize < response.total
                errorFromMore = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = siteErrorMessage(e)
                errorFromMore = false
                items = emptyList()
                hasMore = false
            } finally {
                loading = false
            }
        }
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        loadingMore = true
        scope.launch {
            val next = page + 1
            try {
                val response = repository.changelogs(next)
                val known = items.mapTo(HashSet()) { it.id }
                items = items + response.items.filter { it.id !in known }
                page = response.page.coerceAtLeast(next)
                pageSize = response.pageSize.coerceAtLeast(1)
                hasMore = page * pageSize < response.total
                error = null
                errorFromMore = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = siteErrorMessage(e)
                errorFromMore = true
            } finally {
                loadingMore = false
            }
        }
    }
}

/** 更新日志：分页列表，点击展开 changelogDetail 富文本详情。 */
@Composable
fun ChangelogScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.siteRepository
    val contentRepository = container.contentRepository
    val scope = rememberCoroutineScope()
    val state = remember(repository) { ChangelogState(repository, scope) }

    LaunchedEffect(state) { state.refresh() }

    var expandedId by remember { mutableStateOf<Long?>(null) }
    var detail by remember { mutableStateOf<ChangelogDto?>(null) }
    var detailLoading by remember { mutableStateOf(false) }
    var detailError by remember { mutableStateOf<String?>(null) }
    var detailSeq by remember { mutableIntStateOf(0) }

    fun toggle(item: ChangelogDto) {
        if (expandedId == item.id) {
            expandedId = null
            return
        }
        expandedId = item.id
        detail = null
        detailError = null
        detailLoading = true
        val request = ++detailSeq
        scope.launch {
            try {
                val response = repository.changelogDetail(item.id)
                if (request != detailSeq) return@launch
                detail = response.item ?: item
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request == detailSeq) detailError = siteErrorMessage(e)
            } finally {
                if (request == detailSeq) detailLoading = false
            }
        }
    }

    SiteScaffold(title = "更新日志", onBack = onBack) {
        when {
            state.loading && state.items.isEmpty() -> SiteLoading(text = "更新日志加载中")

            state.items.isEmpty() && state.error != null -> SiteErrorState(
                message = state.error ?: "更新日志加载失败",
                onRetry = { state.refresh() },
            )

            state.items.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                YjEmpty(
                    text = "暂无更新日志",
                    modifier = Modifier.fillMaxWidth(),
                    action = { YjTextButton(text = "刷新", onClick = { state.refresh() }) },
                )
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = YjSpacing.lg,
                    end = YjSpacing.lg,
                    top = YjSpacing.sm,
                    bottom = YjSpacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                item(key = "changelog-subtitle") {
                    YjText(
                        text = "记录妖精论坛的每一次更新：功能上新、体验优化与问题修复。",
                        style = YjDesign.typography.caption,
                        color = colors.textSecondary,
                        modifier = Modifier.padding(bottom = YjSpacing.xs),
                    )
                }
                items(items = state.items, key = { it.id }) { item ->
                    ChangelogCard(
                        item = item,
                        expanded = expandedId == item.id,
                        detailLoading = expandedId == item.id && detailLoading,
                        detailError = if (expandedId == item.id) detailError else null,
                        detail = if (expandedId == item.id) detail else null,
                        contentRepository = contentRepository,
                        onToggle = { toggle(item) },
                    )
                }
                item(key = "changelog-footer") {
                    ChangelogFooter(
                        loadingMore = state.loadingMore,
                        hasMore = state.hasMore,
                        error = state.error,
                        errorFromMore = state.errorFromMore,
                        onLoadMore = { state.loadMore() },
                        onRetry = { state.loadMore() },
                    )
                }
            }
        }
    }
}

@Composable
private fun ChangelogCard(
    item: ChangelogDto,
    expanded: Boolean,
    detailLoading: Boolean,
    detailError: String?,
    detail: ChangelogDto?,
    contentRepository: ContentRepository,
    onToggle: () -> Unit,
) {
    val colors = YjDesign.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                role = Role.Button,
                onClickLabel = if (expanded) "收起更新详情" else "展开更新详情",
                onClick = onToggle,
            )
            .padding(YjSpacing.md),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            Box(
                modifier = Modifier
                    .clip(YjDesign.shapes.pill)
                    .background(colors.primarySoft)
                    .padding(horizontal = 9.dp, vertical = 3.dp),
            ) {
                YjText(
                    text = versionLabel(item.version),
                    style = YjDesign.typography.label,
                    color = colors.primary,
                    maxLines = 1,
                )
            }
            YjText(
                text = item.title.ifBlank { "更新" },
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            YjIcon(
                type = if (expanded) YjIconType.ChevronDown else YjIconType.ChevronRight,
                size = 16.dp,
                color = colors.textTertiary,
            )
        }
        YjText(
            text = formatDate(item.publishedAt),
            style = YjDesign.typography.label,
            color = colors.textTertiary,
            maxLines = 1,
        )
        if (expanded) {
            YjDivider()
            when {
                detailLoading -> Box(
                    modifier = Modifier.fillMaxWidth().height(80.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    YjSpinner(size = 20.dp, contentDescription = "更新详情加载中")
                }

                detailError != null -> YjText(
                    text = detailError,
                    style = YjDesign.typography.caption,
                    color = colors.danger,
                )

                else -> {
                    val html = detail?.contentHtml ?: item.contentHtml
                    if (html.isBlank()) {
                        YjText(
                            text = "暂无详细内容",
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                        )
                    } else {
                        RichText(html = html, contentRepository = contentRepository)
                    }
                }
            }
        }
    }
}

@Composable
private fun ChangelogFooter(
    loadingMore: Boolean,
    hasMore: Boolean,
    error: String?,
    errorFromMore: Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        when {
            loadingMore -> YjSpinner(size = 22.dp, contentDescription = "加载更多更新日志")

            error != null && errorFromMore -> {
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
                text = "没有更多更新了",
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
