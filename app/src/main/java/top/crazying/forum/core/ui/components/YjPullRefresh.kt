package top.crazying.forum.core.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.theme.YjDesign

/** 顶部下拉刷新：阈值 64dp，松手后弹簧回弹；内容区自己保持可滚动。 */
@Composable
fun YjPullRefresh(
    refreshing: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val density = LocalDensity.current
    val threshold = with(density) { 64.dp.toPx() }
    var pull by remember { mutableFloatStateOf(0f) }
    suspend fun animateTo(target: Float) {
        val from = pull
        if (from == target) return
        animate(
            initialValue = from,
            targetValue = target,
            animationSpec = spring(dampingRatio = Spring.DampingRatioNoBouncy, stiffness = 520f),
        ) { value, _ -> pull = value }
    }

    LaunchedEffect(refreshing) {
        if (!refreshing && pull > 0f) animateTo(0f)
    }

    val connection = remember {
        object : NestedScrollConnection {
            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                if (available.y < 0f && pull > 0f) {
                    val consumed = available.y.coerceAtLeast(-pull)
                    pull = (pull + consumed).coerceAtLeast(0f)
                    return Offset(0f, consumed)
                }
                return Offset.Zero
            }

            override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset {
                if (source == NestedScrollSource.UserInput && available.y > 0f && !refreshing) {
                    pull = (pull + available.y * 0.55f).coerceAtMost(threshold * 1.5f)
                    return Offset(0f, available.y)
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (pull >= threshold && !refreshing) {
                    onRefresh()
                    animateTo(threshold)
                } else {
                    animateTo(0f)
                }
                return Velocity.Zero
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(connection),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer { translationY = pull },
            content = content,
        )
        if (pull > 0f || refreshing) {
            val size = 30.dp
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, (pull / 2f - with(density) { size.toPx() } / 2f).toInt()) }
                    .size(size)
                    .clip(CircleShape)
                    .background(YjDesign.colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                if (refreshing) {
                    YjSpinner(size = 18.dp, strokeWidth = 2.dp)
                } else {
                    YjIcon(
                        type = YjIconType.ChevronDown,
                        size = 16.dp,
                        color = if (pull >= threshold) YjDesign.colors.primary else YjDesign.colors.textTertiary,
                    )
                }
            }
        }
    }
}
