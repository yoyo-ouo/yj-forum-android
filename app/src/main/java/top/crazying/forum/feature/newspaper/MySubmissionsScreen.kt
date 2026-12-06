package top.crazying.forum.feature.newspaper

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjConfirmDialog
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.data.remote.dto.NewspaperSubmissionDto
import top.crazying.forum.data.repository.SiteRepository
import top.crazying.forum.di.AppContainer

private fun Throwable.submissionsErrorMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "加载失败，请稍后重试"

private fun submissionStatusLabel(status: Int): String = when (status) {
    0 -> "待审"
    1 -> "已通过"
    2 -> "未通过"
    3 -> "已撤回"
    else -> "状态 $status"
}

@Composable
private fun submissionStatusColors(status: Int): Pair<Color, Color> {
    val colors = YjDesign.colors
    return when (status) {
        0 -> colors.warning.copy(alpha = 0.14f) to colors.warning
        1 -> colors.success.copy(alpha = 0.14f) to colors.success
        2 -> colors.danger.copy(alpha = 0.12f) to colors.danger
        else -> colors.surfaceAlt to colors.textTertiary
    }
}

private fun submissionEditable(status: Int): Boolean = status == 0 || status == 2

/** 服务端允许撤回：待审 / 已过审但尚未编入期刊（未通过不可撤回）。 */
private fun submissionWithdrawable(item: NewspaperSubmissionDto): Boolean =
    (item.status == 0 || item.status == 1) && item.issue == null

private class MySubmissionsState(
    private val repository: SiteRepository,
    private val scope: CoroutineScope,
) {
    var items by mutableStateOf<List<NewspaperSubmissionDto>>(emptyList())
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
                val response = repository.mySubmissions(1)
                items = response.items
                page = response.page.coerceAtLeast(1)
                hasMore = response.hasMore
                errorFromRefresh = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.submissionsErrorMessage()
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
                val response = repository.mySubmissions(next)
                val known = items.mapTo(HashSet()) { it.id }
                items = items + response.items.filter { it.id !in known }
                page = response.page.coerceAtLeast(next)
                hasMore = response.hasMore
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.submissionsErrorMessage()
                errorFromRefresh = false
            } finally {
                loadingMore = false
            }
        }
    }
}

/** 我的投稿：分页列表 + 状态/审核意见/所属期刊 + 编辑与撤回。 */
@Composable
fun MySubmissionsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onEdit: (Long) -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.siteRepository
    val scope = rememberCoroutineScope()
    val state = remember(repository) { MySubmissionsState(repository, scope) }
    val listState = rememberLazyListState()
    var pendingWithdraw by remember { mutableStateOf<NewspaperSubmissionDto?>(null) }
    var withdrawingId by remember { mutableStateOf<Long?>(null) }

    LaunchedEffect(state) { state.refresh() }
    LaunchedEffect(listState, state) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
        }.collect { (last, total) ->
            if (total > 0 && last >= total - 3) state.loadMore()
        }
    }

    fun withdraw(item: NewspaperSubmissionDto) {
        if (withdrawingId != null) return
        withdrawingId = item.id
        scope.launch {
            try {
                repository.withdrawSubmission(item.id)
                container.toast.success("稿件已撤回")
                pendingWithdraw = null
                state.refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                container.toast.error(e.submissionsErrorMessage())
            } finally {
                withdrawingId = null
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        YjTopBar(
            title = "我的投稿",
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
                    YjSpinner(size = 28.dp, contentDescription = "投稿加载中")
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
                        text = "还没有投稿",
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
                        contentPadding = PaddingValues(
                            start = YjSpacing.lg,
                            end = YjSpacing.lg,
                            top = YjSpacing.md,
                            bottom = YjSpacing.xxl,
                        ),
                        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
                    ) {
                        items(items = state.items, key = { it.id }) { item ->
                            SubmissionCard(
                                item = item,
                                withdrawing = withdrawingId == item.id,
                                onEdit = { onEdit(item.id) },
                                onWithdraw = { pendingWithdraw = item },
                            )
                        }
                        item(key = "submissions-footer") {
                            SubmissionsFooter(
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

    val target = pendingWithdraw
    YjConfirmDialog(
        visible = target != null,
        title = "撤回稿件",
        message = "确定撤回《${target?.title.orEmpty()}》吗？撤回后不可恢复。",
        confirmText = "撤回",
        onConfirm = { target?.let { withdraw(it) } },
        onDismiss = { if (withdrawingId == null) pendingWithdraw = null },
        confirmDanger = true,
        dismissible = withdrawingId == null,
    )
}

@Composable
private fun SubmissionsFooter(
    loadingMore: Boolean,
    hasMore: Boolean,
    error: String?,
    errorFromRefresh: Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        when {
            loadingMore -> YjSpinner(size = 22.dp, contentDescription = "加载更多投稿")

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
                text = "没有更多投稿了",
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
private fun SubmissionCard(
    item: NewspaperSubmissionDto,
    withdrawing: Boolean,
    onEdit: () -> Unit,
    onWithdraw: () -> Unit,
) {
    val colors = YjDesign.colors
    val (chipBackground, chipColor) = submissionStatusColors(item.status)
    YjCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                YjText(
                    text = item.title.ifBlank { "无标题稿件" },
                    style = YjDesign.typography.subtitle,
                    color = colors.textPrimary,
                    maxLines = 2,
                )
                YjText(
                    text = listOf(
                        "投稿于 ${formatDate(item.createdAt)}",
                        item.category.takeIf { it.isNotBlank() }?.let { "栏目：$it" }.orEmpty(),
                    ).filter { it.isNotBlank() }.joinToString(" · "),
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 2,
                )
            }
            Box(
                modifier = Modifier
                    .clip(YjDesign.shapes.pill)
                    .background(chipBackground)
                    .padding(horizontal = 10.dp, vertical = 4.dp),
            ) {
                YjText(
                    text = submissionStatusLabel(item.status),
                    style = YjDesign.typography.label,
                    color = chipColor,
                    maxLines = 1,
                )
            }
        }

        val issue = item.issue
        if (issue != null) {
            YjText(
                text = "收录于第 ${issue.issueNo} 期《${issue.title.ifBlank { "论坛报" }}》",
                style = YjDesign.typography.caption,
                color = colors.textSecondary,
            )
        } else if (item.status == 1) {
            YjText(
                text = "已过审 · 等待期刊发布",
                style = YjDesign.typography.caption,
                color = colors.success,
            )
        }

        if (item.reviewNote.isNotBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YjDesign.shapes.cardSmall)
                    .background(colors.surfaceAlt)
                    .padding(YjSpacing.md),
            ) {
                YjText(
                    text = "审核意见：${item.reviewNote}",
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            if (submissionEditable(item.status)) {
                YjButton(
                    text = "修改",
                    onClick = onEdit,
                    modifier = Modifier.weight(1f),
                    enabled = !withdrawing,
                    variant = YjButtonVariant.Secondary,
                )
            }
            if (submissionWithdrawable(item)) {
                YjButton(
                    text = "撤回",
                    onClick = onWithdraw,
                    modifier = Modifier.weight(1f),
                    enabled = !withdrawing,
                    loading = withdrawing,
                    variant = YjButtonVariant.Danger,
                )
            }
        }
    }
}
