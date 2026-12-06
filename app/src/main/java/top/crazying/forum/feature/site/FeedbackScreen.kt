package top.crazying.forum.feature.site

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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import top.crazying.forum.core.ui.components.YjBottomSheet
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.BugReportDto
import top.crazying.forum.data.remote.dto.BugReportItemDto
import top.crazying.forum.data.remote.dto.BugReportLogDto
import top.crazying.forum.data.remote.dto.BugReportStatDto
import top.crazying.forum.data.repository.SiteRepository
import top.crazying.forum.di.AppContainer

private class FeedbackListState(
    private val repository: SiteRepository,
    private val scope: CoroutineScope,
) {
    var items by mutableStateOf<List<BugReportItemDto>>(emptyList())
        private set
    var filter by mutableStateOf<Int?>(null)
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var errorFromMore by mutableStateOf(false)
        private set
    var total by mutableStateOf(0)
        private set
    var hasMore by mutableStateOf(false)
        private set
    private var page = 1
    private var seq = 0

    fun applyFilter(status: Int?) {
        filter = status
        loadPage(1, append = false)
    }

    fun retry() {
        loadPage(if (items.isEmpty()) 1 else page, append = false)
    }

    fun loadMore() {
        if (loading || loadingMore || !hasMore) return
        loadPage(page + 1, append = true)
    }

    private fun loadPage(target: Int, append: Boolean) {
        val status = filter
        val request = ++seq
        if (append) {
            loadingMore = true
        } else {
            loading = true
            items = emptyList()
            total = 0
            hasMore = false
        }
        error = null
        scope.launch {
            try {
                val response = repository.bugReports(status, target)
                if (request != seq) return@launch
                val data = response.data
                val list = data?.items.orEmpty()
                items = if (append) {
                    val known = items.mapTo(HashSet()) { it.id }
                    items + list.filter { it.id !in known }
                } else {
                    list
                }
                total = data?.total ?: 0
                hasMore = data?.hasMore == true
                page = data?.page ?: target
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request != seq) return@launch
                error = siteErrorMessage(e)
                errorFromMore = append
                if (!append) {
                    items = emptyList()
                    total = 0
                    hasMore = false
                }
            } finally {
                if (request == seq) {
                    loading = false
                    loadingMore = false
                }
            }
        }
    }
}

/** 反馈中心：四态统计 + 状态筛选 + 分页列表 + 详情底部弹层。 */
@Composable
fun FeedbackScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenSubmit: () -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.siteRepository
    val scope = rememberCoroutineScope()
    val state = remember(repository) { FeedbackListState(repository, scope) }
    val listState = rememberLazyListState()

    var statusFilter by remember { mutableStateOf<Int?>(null) }
    var stats by remember { mutableStateOf<List<BugReportStatDto>>(emptyList()) }

    LaunchedEffect(repository) {
        try {
            stats = repository.bugReportStats().data?.stats.orEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            stats = emptyList()
        }
    }
    LaunchedEffect(statusFilter) { state.applyFilter(statusFilter) }
    LaunchedEffect(listState, state) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
        }.collect { (last, count) ->
            if (count > 0 && last >= count - 3) state.loadMore()
        }
    }

    var detailVisible by remember { mutableStateOf(false) }
    var detailLoading by remember { mutableStateOf(false) }
    var detail by remember { mutableStateOf<BugReportDto?>(null) }
    var logs by remember { mutableStateOf<List<BugReportLogDto>>(emptyList()) }
    var detailError by remember { mutableStateOf<String?>(null) }
    var detailSeq by remember { mutableIntStateOf(0) }

    fun openDetail(id: Long) {
        val request = ++detailSeq
        detailVisible = true
        detailLoading = true
        detailError = null
        detail = null
        logs = emptyList()
        scope.launch {
            try {
                val response = repository.bugReportDetail(id)
                if (request != detailSeq) return@launch
                val data = response.data
                detail = data?.report
                logs = data?.logs.orEmpty()
                if (data?.report == null) detailError = "反馈不存在"
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (request == detailSeq) detailError = siteErrorMessage(e)
            } finally {
                if (request == detailSeq) detailLoading = false
            }
        }
    }

    val countOf = { status: Int -> stats.firstOrNull { it.status == status }?.count ?: 0 }
    val allCount = if (stats.isNotEmpty()) stats.sumOf { it.count } else state.total

    SiteScaffold(
        title = "反馈中心",
        onBack = onBack,
        actions = { YjTextButton(text = "提交反馈", onClick = onOpenSubmit) },
    ) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = YjSpacing.xxl),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            item(key = "feedback-subtitle") {
                YjText(
                    text = "公开查看反馈与处理进度",
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    modifier = Modifier.padding(horizontal = YjSpacing.lg).padding(top = YjSpacing.sm),
                )
            }
            item(key = "feedback-stats") {
                FeedbackStats(
                    countOf = countOf,
                    selected = statusFilter,
                    onSelect = { status -> statusFilter = if (statusFilter == status) null else status },
                )
            }
            item(key = "feedback-filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = YjSpacing.lg),
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    FeedbackFilterChip(
                        label = "全部",
                        count = allCount,
                        selected = statusFilter == null,
                        onClick = { statusFilter = null },
                    )
                    (0..3).forEach { status ->
                        FeedbackFilterChip(
                            label = bugStatusLabel(status),
                            count = countOf(status),
                            selected = statusFilter == status,
                            onClick = { statusFilter = if (statusFilter == status) null else status },
                        )
                    }
                }
            }

            when {
                state.loading && state.items.isEmpty() -> item(key = "feedback-loading") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        YjSpinner(size = 26.dp, contentDescription = "反馈加载中")
                    }
                }

                state.items.isEmpty() && state.error != null -> item(key = "feedback-error") {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(YjSpacing.xxl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
                    ) {
                        YjText(
                            text = state.error ?: "加载失败，请稍后重试",
                            style = YjDesign.typography.body,
                            color = colors.danger,
                            textAlign = TextAlign.Center,
                        )
                        YjButton(text = "重试", onClick = { state.retry() })
                    }
                }

                state.items.isEmpty() -> item(key = "feedback-empty") {
                    Box(
                        modifier = Modifier.fillMaxWidth().height(160.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        YjText(
                            text = "暂无反馈",
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                }

                else -> {
                    items(items = state.items, key = { it.id }) { item ->
                        FeedbackCard(item = item, onClick = { openDetail(item.id) })
                    }
                    item(key = "feedback-footer") {
                        FeedbackFooter(
                            loadingMore = state.loadingMore,
                            hasMore = state.hasMore,
                            error = state.error,
                            errorFromMore = state.errorFromMore,
                            onLoadMore = { state.loadMore() },
                            onRetry = { if (state.errorFromMore) state.loadMore() else state.retry() },
                        )
                    }
                }
            }
        }
    }

    val report = detail
    YjBottomSheet(
        visible = detailVisible,
        onDismiss = { if (!detailLoading) detailVisible = false },
    ) {
        YjText(
            text = if (detailLoading) "反馈详情" else report?.title?.ifBlank { "无标题反馈" } ?: "反馈详情",
            style = YjDesign.typography.subtitle,
            color = colors.textPrimary,
            maxLines = 2,
            modifier = Modifier.fillMaxWidth(),
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 520.dp)
                .verticalScroll(rememberScrollState())
                .padding(vertical = YjSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            when {
                detailLoading -> Box(
                    modifier = Modifier.fillMaxWidth().height(120.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    YjSpinner(size = 24.dp, contentDescription = "反馈详情加载中")
                }

                report == null -> {
                    YjText(
                        text = detailError ?: "反馈不存在",
                        style = YjDesign.typography.body,
                        color = colors.danger,
                    )
                    YjButton(text = "关闭", onClick = { detailVisible = false })
                }

                else -> {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    ) {
                        BugStatusChip(status = report.status)
                        YjText(
                            text = formatSiteTime(report.createdAt),
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    YjText(
                        text = "详细描述",
                        style = YjDesign.typography.bodyStrong,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    YjText(
                        text = report.detail.ifBlank { "（未填写）" },
                        style = YjDesign.typography.body,
                        color = colors.textSecondary,
                    )
                    if (report.steps.isNotBlank()) {
                        YjText(
                            text = "复现步骤",
                            style = YjDesign.typography.bodyStrong,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        YjText(
                            text = report.steps,
                            style = YjDesign.typography.body,
                            color = colors.textSecondary,
                        )
                    }
                    YjText(
                        text = "处理流程",
                        style = YjDesign.typography.bodyStrong,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    FeedbackTimeline(createdAt = report.createdAt, logs = logs)
                }
            }
        }
    }
}

@Composable
private fun FeedbackStats(
    countOf: (Int) -> Int,
    selected: Int?,
    onSelect: (Int) -> Unit,
) {
    val colors = YjDesign.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.xs),
    ) {
        YjText(
            text = "反馈处理情况",
            style = YjDesign.typography.label,
            color = colors.textTertiary,
            maxLines = 1,
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(YjDesign.shapes.card)
                .background(colors.surface)
                .padding(vertical = YjSpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            (0..3).forEach { status ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp)
                        .clip(YjDesign.shapes.cardSmall)
                        .background(if (selected == status) colors.primarySoft else Color.Transparent)
                        .clickable(
                            role = Role.Button,
                            onClickLabel = "筛选${bugStatusLabel(status)}",
                        ) { onSelect(status) }
                        .padding(vertical = YjSpacing.sm),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    YjText(
                        text = countOf(status).toString(),
                        style = YjDesign.typography.headline,
                        color = if (selected == status) colors.primary else colors.textPrimary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                    YjText(
                        text = bugStatusLabel(status),
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                        maxLines = 1,
                        textAlign = TextAlign.Center,
                    )
                }
            }
        }
    }
}

@Composable
private fun FeedbackFilterChip(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val colors = YjDesign.colors
    Row(
        modifier = Modifier
            .heightIn(min = 40.dp)
            .clip(YjDesign.shapes.pill)
            .background(if (selected) colors.primary else colors.surfaceAlt)
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        YjText(
            text = label,
            style = YjDesign.typography.label,
            color = if (selected) colors.onPrimary else colors.textSecondary,
            maxLines = 1,
        )
        YjText(
            text = count.toString(),
            style = YjDesign.typography.label,
            color = if (selected) colors.onPrimary.copy(alpha = 0.8f) else colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun FeedbackFooter(
    loadingMore: Boolean,
    hasMore: Boolean,
    error: String?,
    errorFromMore: Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        when {
            loadingMore -> YjSpinner(size = 22.dp, contentDescription = "加载更多反馈")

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
                text = "没有更多反馈了",
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
private fun FeedbackCard(item: BugReportItemDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                role = Role.Button,
                onClickLabel = "查看反馈详情",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.xs),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            BugStatusChip(status = item.status)
            YjText(
                text = "匿名",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
                modifier = Modifier.weight(1f),
            )
            YjText(
                text = timeAgo(item.createdAt).ifBlank { "—" },
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        YjText(
            text = item.title.ifBlank { "无标题反馈" },
            style = YjDesign.typography.subtitle,
            color = colors.textPrimary,
            maxLines = 2,
        )
        if (item.detail.isNotBlank()) {
            YjText(
                text = item.detail,
                style = YjDesign.typography.body,
                color = colors.textSecondary,
                maxLines = 3,
            )
        }
        YjText(
            text = "查看处理进度",
            style = YjDesign.typography.label,
            color = colors.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun FeedbackTimeline(createdAt: String?, logs: List<BugReportLogDto>) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        TimelineRow(
            dotColor = YjDesign.colors.warning,
            label = "提交反馈",
            time = formatSiteTime(createdAt),
            note = "反馈已提交，等待处理",
        )
        logs.forEach { log ->
            val (_, dotColor) = bugStatusColors(log.toStatus)
            TimelineRow(
                dotColor = dotColor,
                label = bugStatusLabel(log.toStatus),
                time = formatSiteTime(log.createdAt),
                note = log.note,
            )
        }
    }
}

@Composable
private fun TimelineRow(
    dotColor: Color,
    label: String,
    time: String,
    note: String,
) {
    val colors = YjDesign.colors
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(8.dp)
                .clip(CircleShape)
                .background(dotColor),
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjText(
                    text = label,
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                YjText(
                    text = time,
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            if (note.isNotBlank()) {
                YjText(
                    text = note,
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }
    }
}
