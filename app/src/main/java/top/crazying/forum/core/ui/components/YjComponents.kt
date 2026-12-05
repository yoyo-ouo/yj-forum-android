package top.crazying.forum.core.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import top.crazying.forum.core.ui.theme.YjDesign

/** Toast 消息带自增 id，使相同文案连发时也能重新计时。 */
data class YjToastMessage(val id: Long, val text: String)

@Composable
fun YjText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = YjDesign.typography.body,
    color: Color = YjDesign.colors.textPrimary,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color),
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun YjButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val background = when {
        !enabled -> colors.surfaceMuted
        pressed -> colors.primaryPressed
        else -> colors.primary
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(YjDesign.shapes.button)
            .background(background)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = text,
            style = YjDesign.typography.button,
            color = if (enabled) colors.onPrimary else colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
fun YjTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clip(YjDesign.shapes.pill)
            .background(if (pressed && enabled) colors.primarySoft else Color.Transparent)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = text,
            style = YjDesign.typography.button,
            color = if (enabled) colors.primary else colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
fun YjCard(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(YjDesign.shapes.card)
            .background(YjDesign.colors.surface)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        content = content,
    )
}

@Composable
fun YjTopBar(
    title: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(YjDesign.colors.background)
            .statusBarsPadding()
            .height(56.dp)
            .padding(horizontal = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjText(
            text = title,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            style = YjDesign.typography.title,
            maxLines = 1,
        )
        action?.invoke()
    }
}

@Composable
fun YjSpinner(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 28.dp,
    strokeWidth: Dp = 3.dp,
) {
    val color = YjDesign.colors.primary
    val transition = rememberInfiniteTransition(label = "yj-spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(tween(durationMillis = 900, easing = LinearEasing)),
        label = "yj-spinner-angle",
    )

    val semanticsModifier = Modifier.semantics {
        progressBarRangeInfo = ProgressBarRangeInfo.Indeterminate
        if (contentDescription != null) {
            this.contentDescription = contentDescription
        }
    }

    Canvas(
        modifier = modifier
            .size(size)
            .then(semanticsModifier),
    ) {
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 280f,
            useCenter = false,
            style = Stroke(width = strokeWidth.toPx(), cap = StrokeCap.Round),
        )
    }
}

@Composable
fun YjToast(
    message: YjToastMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (message == null) return

    LaunchedEffect(message.id) {
        delay(2200)
        onDismiss()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        contentAlignment = Alignment.BottomCenter,
    ) {
        Box(
            modifier = Modifier
                .clip(YjDesign.shapes.pill)
                .background(YjDesign.colors.surfaceMuted)
                .padding(horizontal = 18.dp, vertical = 10.dp),
        ) {
            YjText(
                text = message.text,
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textPrimary,
                maxLines = 2,
            )
        }
    }
}
