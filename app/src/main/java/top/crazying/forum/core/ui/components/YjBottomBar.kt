package top.crazying.forum.core.ui.components

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjMotion
import top.crazying.forum.core.ui.theme.YjSizes

enum class YjMainTab(val label: String, val icon: YjIconType) {
    Posts("帖子", YjIconType.Post),
    Guilds("会馆", YjIconType.Guild),
    Journal("期刊", YjIconType.Journal),
    Profile("个人", YjIconType.Profile),
}

/** 底栏：四个入口 + 中间齐平的 44dp 连续曲率加号；选中只变颜色。 */
@Composable
fun YjBottomBar(
    selected: YjMainTab,
    onSelect: (YjMainTab) -> Unit,
    onPlusClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(YjDesign.colors.surface)
            .navigationBarsPadding()
            .height(YjSizes.bottomBarHeight)
            .padding(horizontal = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceEvenly,
    ) {
        YjBarTab(YjMainTab.Posts, selected, onSelect, Modifier.weight(1f))
        YjBarTab(YjMainTab.Guilds, selected, onSelect, Modifier.weight(1f))
        Box(modifier = Modifier.width(YjSizes.plusButton + 12.dp), contentAlignment = Alignment.Center) {
            YjPlusButton(onClick = onPlusClick)
        }
        YjBarTab(YjMainTab.Journal, selected, onSelect, Modifier.weight(1f))
        YjBarTab(YjMainTab.Profile, selected, onSelect, Modifier.weight(1f))
    }
}

@Composable
private fun YjBarTab(
    tab: YjMainTab,
    selected: YjMainTab,
    onSelect: (YjMainTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    val active = tab == selected
    val color = if (active) YjDesign.colors.primary else YjDesign.colors.textTertiary
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = YjMotion.pressSpring,
        label = "tab-press",
    )
    Column(
        modifier = modifier
            .height(YjSizes.bottomBarHeight)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Tab,
                onClick = { onSelect(tab) },
            )
            .semantics { contentDescription = tab.label },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        YjIcon(type = tab.icon, size = 19.dp, color = color)
        YjText(
            text = tab.label,
            style = YjDesign.typography.label,
            color = color,
            maxLines = 1,
        )
    }
}

@Composable
fun YjPlusButton(onClick: () -> Unit, modifier: Modifier = Modifier) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.94f else 1f,
        animationSpec = YjMotion.pressSpring,
        label = "plus-press",
    )
    Box(
        modifier = modifier
            .size(YjSizes.plusButton)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(RoundedCornerShape(YjSizes.plusButton * 0.36f))
            .background(YjDesign.colors.primary)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "发布" },
        contentAlignment = Alignment.Center,
    ) {
        YjIcon(type = YjIconType.Plus, size = 22.dp, color = androidx.compose.ui.graphics.Color.White, strokeWidth = 2.dp)
    }
}
