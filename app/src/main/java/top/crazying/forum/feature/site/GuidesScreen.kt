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
import androidx.compose.foundation.lazy.LazyListScope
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

/** 指南目录：按 parent_id 建树，支持任意层级；父节点缺失的节点提升为根。 */
private fun buildGuideChildren(nodes: List<GuideNodeItemDto>): Map<String, List<GuideNodeItemDto>> {
    val byId = nodes.associateBy { it.id }
    return nodes
        .filter { node -> node.parentId.isNullOrBlank() || !byId.containsKey(node.parentId) }
        .groupBy { "" }
        .plus(
            nodes
                .filter { node -> node.parentId?.let { byId.containsKey(it) } == true }
                .groupBy { node -> node.parentId.orEmpty() },
        )
        .mapValues { (_, list) -> list.sortedBy { it.sort } }
}

private fun LazyListScope.appendGuideTree(
    children: Map<String, List<GuideNodeItemDto>>,
    parentId: String,
    depth: Int,
    expanded: Set<String>,
    onToggle: (String) -> Unit,
    onOpen: (String) -> Unit,
) {
    children[parentId].orEmpty().forEach { node ->
        item(key = "guide-${node.id}") {
            GuideChildRow(
                node = node,
                depth = depth,
                expanded = node.id in expanded,
                onToggle = { onToggle(node.id) },
                onOpen = { onOpen(node.id) },
            )
        }
        if (node.kind == "folder" && node.id in expanded) {
            appendGuideTree(children, node.id, depth + 1, expanded, onToggle, onOpen)
        }
    }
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
                .filter { it.kind == "folder" }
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

    val children = remember(nodes) { buildGuideChildren(nodes) }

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
                appendGuideTree(
                    children = children,
                    parentId = "",
                    depth = 0,
                    expanded = expanded,
                    onToggle = { id ->
                        expanded = if (id in expanded) expanded - id else expanded + id
                    },
                    onOpen = onOpenGuide,
                )
            }
        }
    }
}

@Composable
private fun GuideChildRow(
    node: GuideNodeItemDto,
    depth: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
) {
    val colors = YjDesign.colors
    val isDoc = node.kind != "folder"
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = YjSpacing.lg + (YjSpacing.md * depth.coerceAtMost(6).toFloat()), end = YjSpacing.lg)
            .clip(YjDesign.shapes.cardSmall)
            .background(colors.surface)
            .clickable(
                role = Role.Button,
                onClickLabel = if (isDoc) "打开指南" else if (expanded) "收起目录" else "展开目录",
                onClick = if (isDoc) onOpen else onToggle,
            )
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjIcon(
            type = when {
                isDoc -> YjIconType.Journal
                expanded -> YjIconType.ChevronDown
                else -> YjIconType.ChevronRight
            },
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
