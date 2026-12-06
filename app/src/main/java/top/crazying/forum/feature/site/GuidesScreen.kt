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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.data.remote.dto.GuideNodeItemDto
import top.crazying.forum.di.AppContainer

private data class GuideGroup(
    val root: GuideNodeItemDto,
    val children: List<GuideNodeItemDto>,
)

/** 指南只有两级：根节点按 parent_id 分组，父节点缺失的节点直接作为根。 */
private fun buildGuideGroups(nodes: List<GuideNodeItemDto>): List<GuideGroup> {
    val byId = nodes.associateBy { it.id }
    val childrenByParent = nodes
        .filter { node -> node.parentId?.let { byId.containsKey(it) } == true }
        .groupBy { node -> node.parentId.orEmpty() }
    return nodes
        .filter { node -> node.parentId?.let { byId.containsKey(it) } != true }
        .map { node -> GuideGroup(root = node, children = childrenByParent[node.id].orEmpty()) }
}

/** 论坛指南：两级目录（folder 展开/收起，doc 点击进入详情）。 */
@Composable
fun GuidesScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenGuide: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.siteRepository
    var nodes by remember { mutableStateOf<List<GuideNodeItemDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var expanded by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        try {
            val list = repository.guides().data?.nodes.orEmpty()
            nodes = list
            expanded = list
                .filter { it.kind == "folder" && it.parentId.isNullOrBlank() }
                .mapTo(HashSet()) { it.id }
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            error = siteErrorMessage(e)
            nodes = emptyList()
        } finally {
            loading = false
        }
    }

    val groups = remember(nodes) { buildGuideGroups(nodes) }

    SiteScaffold(title = "论坛指南", onBack = onBack) {
        when {
            loading -> SiteLoading(text = "指南加载中")

            error != null -> SiteErrorState(
                message = error ?: "指南加载失败",
                onRetry = { reloadKey += 1 },
            )

            nodes.isEmpty() -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                YjEmpty(text = "暂无指南内容", modifier = Modifier.fillMaxWidth())
            }

            else -> LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = YjSpacing.xxl),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.xs),
            ) {
                item(key = "guides-header") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        YjText(
                            text = "论坛指南",
                            style = YjDesign.typography.title,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        YjText(
                            text = "使用说明与玩法介绍",
                            style = YjDesign.typography.caption,
                            color = colors.textSecondary,
                            maxLines = 1,
                        )
                    }
                }
                groups.forEach { group ->
                    item(key = "guide-root-${group.root.id}") {
                        GuideRootRow(
                            group = group,
                            expanded = group.root.id in expanded,
                            onToggle = {
                                expanded = if (group.root.id in expanded) {
                                    expanded - group.root.id
                                } else {
                                    expanded + group.root.id
                                }
                            },
                            onOpen = { onOpenGuide(group.root.id) },
                        )
                    }
                    if (group.root.kind == "folder" && group.root.id in expanded) {
                        group.children.forEach { child ->
                            item(key = "guide-child-${child.id}") {
                                GuideChildRow(node = child, onOpen = { onOpenGuide(child.id) })
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun GuideRootRow(
    group: GuideGroup,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    val colors = YjDesign.colors
    val isFolder = group.root.kind == "folder"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                role = Role.Button,
                onClickLabel = if (isFolder) "展开或收起目录" else "打开指南",
            ) { if (isFolder) onToggle() else onOpen() }
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjIcon(
            type = if (isFolder) YjIconType.Bookmark else YjIconType.Journal,
            size = 18.dp,
            color = if (isFolder) colors.primary else colors.textTertiary,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            YjText(
                text = group.root.title.ifBlank { "未命名目录" },
                style = if (isFolder) YjDesign.typography.subtitle else YjDesign.typography.bodyStrong,
                color = colors.textPrimary,
                maxLines = 2,
            )
            if (isFolder) {
                YjText(
                    text = "${group.children.size} 篇",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            } else if (!group.root.updatedAt.isNullOrBlank()) {
                YjText(
                    text = "更新于 ${formatDate(group.root.updatedAt)}",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
        if (isFolder) {
            YjIcon(
                type = if (expanded) YjIconType.ChevronDown else YjIconType.ChevronRight,
                size = 16.dp,
                color = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun GuideChildRow(
    node: GuideNodeItemDto,
    onOpen: () -> Unit,
) {
    val colors = YjDesign.colors
    val isDoc = node.kind != "folder"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = YjSpacing.xxxl, end = YjSpacing.lg)
            .clip(YjDesign.shapes.cardSmall)
            .background(colors.surface)
            .clickable(
                enabled = isDoc,
                role = Role.Button,
                onClickLabel = "打开指南",
                onClick = onOpen,
            )
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjIcon(
            type = if (isDoc) YjIconType.Journal else YjIconType.Bookmark,
            size = 15.dp,
            color = colors.textTertiary,
        )
        YjText(
            text = node.title.ifBlank { "未命名指南" },
            style = YjDesign.typography.body,
            color = if (isDoc) colors.textPrimary else colors.textSecondary,
            maxLines = 2,
            modifier = Modifier.weight(1f),
        )
        if (!node.updatedAt.isNullOrBlank()) {
            YjText(
                text = formatDate(node.updatedAt),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}
