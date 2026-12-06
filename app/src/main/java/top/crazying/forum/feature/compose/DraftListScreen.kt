package top.crazying.forum.feature.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjConfirmDialog
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjToastController
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.PostDraftItemDto
import top.crazying.forum.data.repository.PostRepository
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.posts.userMessage

private val HTML_TAG_REGEX = Regex("<[^>]+>")

/** 草稿箱：按更新时间倒序列出自动保存的草稿，支持继续编辑、删除与下拉刷新。 */
@Composable
fun DraftListScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenDraft: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val state = remember { DraftListState(container.postRepository, scope, container.toast) }
    var pendingDelete by remember { mutableStateOf<PostDraftItemDto?>(null) }

    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.RESUMED) {
            state.load(isRefresh = state.items.isNotEmpty())
        }
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            YjTopBar(
                title = "草稿箱",
                leading = {
                    YjIconButton(type = YjIconType.Back, onClick = onBack, contentDescription = "返回")
                },
                actions = {
                    YjTextButton(
                        text = "刷新",
                        onClick = { state.load(isRefresh = true) },
                        enabled = !state.loading && !state.refreshing,
                        modifier = Modifier.semantics { contentDescription = "刷新草稿列表" },
                    )
                },
            )
            when {
                state.loading && state.items.isEmpty() -> Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    YjSpinner(contentDescription = "草稿加载中")
                }

                state.items.isEmpty() && state.error != null -> YjEmpty(
                    text = state.error.orEmpty(),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    action = {
                        YjButton(
                            text = "重试",
                            onClick = { state.load() },
                            variant = YjButtonVariant.Secondary,
                        )
                    },
                )

                state.items.isEmpty() -> YjEmpty(
                    text = "还没有草稿。\n在发帖页编辑的内容会自动保存到这里。",
                    modifier = Modifier.fillMaxWidth().weight(1f),
                )

                else -> YjPullRefresh(
                    refreshing = state.refreshing,
                    onRefresh = { state.load(isRefresh = true) },
                    modifier = Modifier.weight(1f),
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.items, key = { it.id }) { draft ->
                            DraftCard(
                                draft = draft,
                                deleting = state.deletingId == draft.id,
                                onOpen = { onOpenDraft(draft.id) },
                                onDelete = { pendingDelete = draft },
                            )
                        }
                    }
                }
            }
        }
    }

    val deletingDraft = pendingDelete
    YjConfirmDialog(
        visible = deletingDraft != null,
        title = "删除草稿",
        message = "确定删除「${deletingDraft?.title?.trim().orEmpty().ifBlank { "无标题草稿" }}」吗？删除后无法恢复。",
        confirmText = "删除",
        cancelText = "取消",
        confirmDanger = true,
        onConfirm = {
            pendingDelete = null
            if (deletingDraft != null) state.delete(deletingDraft.id)
        },
        onDismiss = { pendingDelete = null },
    )
}

@Composable
private fun DraftCard(
    draft: PostDraftItemDto,
    deleting: Boolean,
    onOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = YjDesign.colors
    val title = draft.title.trim().ifBlank { "无标题草稿" }
    val summary = remember(draft.summary) {
        draft.summary.replace(HTML_TAG_REGEX, "").replace("&nbsp;", " ").trim()
    }
    val guildColor = remember(draft.guildThemeColor) { parseHexColor(draft.guildThemeColor) }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(enabled = !deleting, role = Role.Button, onClick = onOpen)
            .semantics { contentDescription = "继续编辑草稿：$title" }
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            YjText(
                text = title,
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 2,
                modifier = Modifier.weight(1f),
            )
            YjTextButton(
                text = if (deleting) "删除中…" else "删除",
                onClick = onDelete,
                enabled = !deleting,
                color = colors.danger,
                modifier = Modifier.semantics { contentDescription = "删除草稿：$title" },
            )
        }
        if (summary.isNotBlank()) {
            YjText(
                text = summary,
                style = YjDesign.typography.body,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (draft.guildName.isNotBlank()) {
                YjChip(
                    text = draft.guildName,
                    background = guildColor.copy(alpha = 0.14f),
                    contentColor = guildColor,
                )
            }
            if (draft.category.isNotBlank()) {
                YjChip(text = categoryLabel(draft.category))
            }
            if (!draft.scheduledAt.isNullOrBlank()) {
                val schedule = formatScheduleInput(draft.scheduledAt)
                if (schedule.isNotBlank()) {
                    YjChip(text = "定时 $schedule")
                }
            }
            Spacer(Modifier.weight(1f))
            YjText(
                text = timeAgo(draft.updatedAt ?: draft.createdAt).ifBlank { "—" },
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

private class DraftListState(
    private val repository: PostRepository,
    private val scope: CoroutineScope,
    private val toast: YjToastController,
) {
    var items by mutableStateOf<List<PostDraftItemDto>>(emptyList())
        private set
    var loading by mutableStateOf(true)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var deletingId by mutableStateOf<String?>(null)
        private set

    private var inFlight = false

    fun load(isRefresh: Boolean = false) {
        if (inFlight) return
        inFlight = true
        if (isRefresh) refreshing = true else loading = true
        error = null
        scope.launch {
            try {
                val response = repository.drafts()
                items = response.drafts
            } catch (cause: CancellationException) {
                throw cause
            } catch (cause: Exception) {
                error = cause.userMessage()
                if (items.isNotEmpty()) {
                    toast.error(cause.userMessage())
                }
            } finally {
                loading = false
                refreshing = false
                inFlight = false
            }
        }
    }

    fun delete(id: String) {
        if (deletingId != null) return
        deletingId = id
        scope.launch {
            try {
                repository.deleteDraft(id)
                items = items.filterNot { it.id == id }
                toast.success("草稿已删除")
            } catch (cause: CancellationException) {
                throw cause
            } catch (cause: Exception) {
                toast.error(cause.userMessage())
            } finally {
                deletingId = null
            }
        }
    }
}
