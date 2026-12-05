package top.crazying.forum.feature.posts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.di.AppContainer

private data class FunctionNavEntry(val label: String, val icon: YjIconType)

private val FunctionNavEntries = listOf(
    FunctionNavEntry("会馆", YjIconType.Guild),
    FunctionNavEntry("期刊", YjIconType.Journal),
    FunctionNavEntry("文章", YjIconType.Post),
    FunctionNavEntry("年制转换", YjIconType.Calendar),
    FunctionNavEntry("论坛指南", YjIconType.Edit),
    FunctionNavEntry("彩蛋", YjIconType.Like),
)

/** 功能导航：六行入口全部占位，点击只提示「敬请期待」。 */
@Composable
fun FunctionNavScreen(
    container: AppContainer,
    onBack: () -> Unit,
) {
    val colors = YjDesign.colors
    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "功能导航",
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = onBack,
                    contentDescription = "返回",
                )
            },
            showDivider = true,
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            FunctionNavEntries.forEach { entry ->
                FunctionNavRow(
                    entry = entry,
                    onClick = { container.toast.warning("敬请期待") },
                )
            }
        }
    }
}

@Composable
private fun FunctionNavRow(entry: FunctionNavEntry, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(YjDesign.shapes.cardSmall)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(colors.primarySoft),
            contentAlignment = Alignment.Center,
        ) {
            YjIcon(type = entry.icon, size = 18.dp, color = colors.primary)
        }
        YjText(
            text = entry.label,
            modifier = Modifier.weight(1f),
            style = YjDesign.typography.body,
            color = colors.textPrimary,
            maxLines = 1,
        )
        YjIcon(type = YjIconType.ChevronRight, size = 18.dp, color = colors.textTertiary)
    }
}
