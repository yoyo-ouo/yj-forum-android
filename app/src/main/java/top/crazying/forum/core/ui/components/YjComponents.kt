package top.crazying.forum.core.ui.components

import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.parseHexColor

@Composable
fun YjText(
    text: String,
    modifier: Modifier = Modifier,
    style: TextStyle = YjDesign.typography.body,
    color: Color = YjDesign.colors.textPrimary,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Ellipsis,
    textAlign: TextAlign? = null,
) {
    BasicText(
        text = text,
        modifier = modifier,
        style = style.copy(color = color, textAlign = textAlign ?: TextAlign.Unspecified),
        maxLines = maxLines,
        overflow = overflow,
    )
}

@Composable
fun YjCard(
    modifier: Modifier = Modifier,
    background: Color = YjDesign.colors.surface,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .clip(YjDesign.shapes.card)
            .background(background)
            .padding(YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        content = content,
    )
}

@Composable
fun YjChip(
    text: String,
    modifier: Modifier = Modifier,
    background: Color = YjDesign.colors.primarySoft,
    contentColor: Color = YjDesign.colors.primary,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(9.dp))
            .background(background)
            .padding(horizontal = 8.dp, vertical = 3.dp),
    ) {
        YjText(text = text, style = YjDesign.typography.label, color = contentColor, maxLines = 1)
    }
}

@Composable
fun YjDivider(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(YjDesign.colors.divider),
    )
}

@Composable
fun YjSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
    trailing: (@Composable RowScope.() -> Unit)? = null,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjText(
            text = text,
            modifier = Modifier.weight(1f),
            style = YjDesign.typography.subtitle,
            color = YjDesign.colors.textPrimary,
            maxLines = 1,
        )
        trailing?.invoke(this)
    }
}

@Composable
fun YjButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    variant: YjButtonVariant = YjButtonVariant.Primary,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled && !loading) 0.97f else 1f,
        animationSpec = top.crazying.forum.core.ui.theme.YjMotion.pressSpring,
        label = "yj-button-press",
    )
    val bg = when {
        !enabled -> colors.surfaceAlt
        variant == YjButtonVariant.Primary -> if (pressed) colors.primaryPressed else colors.primary
        variant == YjButtonVariant.Secondary -> if (pressed) colors.primarySoft else colors.surfaceAlt
        variant == YjButtonVariant.Danger -> if (pressed) colors.danger.copy(alpha = 0.82f) else colors.danger
        else -> Color.Transparent
    }
    val fg = when {
        !enabled -> colors.textTertiary
        variant == YjButtonVariant.Primary || variant == YjButtonVariant.Danger -> colors.onPrimary
        else -> colors.primary
    }

    Box(
        modifier = modifier
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .heightIn(min = YjSizes.touchTarget)
            .clip(YjDesign.shapes.button)
            .background(bg)
            .clickable(
                enabled = enabled && !loading,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = 18.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            YjSpinner(size = 20.dp, strokeWidth = 2.2.dp, contentDescription = text)
        } else {
            YjText(text = text, style = YjDesign.typography.button, color = fg, maxLines = 1)
        }
    }
}

enum class YjButtonVariant { Primary, Secondary, Ghost, Danger }

@Composable
fun YjTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    color: Color = YjDesign.colors.primary,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Box(
        modifier = modifier
            .heightIn(min = YjSizes.touchTarget)
            .clip(YjDesign.shapes.pill)
            .background(if (pressed && enabled) YjDesign.colors.primarySoft else Color.Transparent)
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
            color = if (enabled) color else YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
fun YjIconButton(
    type: YjIconType,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    tint: Color = YjDesign.colors.textSecondary,
    background: Color = Color.Transparent,
    enabled: Boolean = true,
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.92f else 1f,
        animationSpec = top.crazying.forum.core.ui.theme.YjMotion.pressSpring,
        label = "yj-icon-press",
    )
    Box(
        modifier = modifier
            .size(YjSizes.touchTarget)
            .graphicsLayer { scaleX = scale; scaleY = scale }
            .clip(CircleShape)
            .background(background)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { if (contentDescription != null) this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        YjIcon(type = type, color = if (enabled) tint else YjDesign.colors.textTertiary)
    }
}

@Composable
fun YjAvatar(
    url: String?,
    name: String?,
    modifier: Modifier = Modifier,
    size: Dp = YjSizes.avatarMd,
    background: Color = YjDesign.colors.surfaceAlt,
) {
    var failed by remember(url) { mutableStateOf(false) }
    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .background(background),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank() && !failed) {
            AsyncImage(
                model = ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true },
            )
        } else {
            YjText(
                text = (name ?: "?").trim().take(1).ifBlank { "?" },
                style = YjDesign.typography.bodyStrong,
                color = YjDesign.colors.textSecondary,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun YjGuildLogo(
    url: String?,
    name: String,
    colorHex: String?,
    modifier: Modifier = Modifier,
    size: Dp = 52.dp,
) {
    var failed by remember(url) { mutableStateOf(false) }
    val tint = parseHexColor(colorHex)
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(size * 0.34f))
            .background(tint),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank() && !failed) {
            AsyncImage(
                model = ImageRequest.Builder(androidx.compose.ui.platform.LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = name,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
                onError = { failed = true },
            )
        } else {
            YjText(
                text = name.trim().take(1).ifBlank { "馆" },
                style = YjDesign.typography.title,
                color = Color.White,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun YjTopBar(
    title: String,
    modifier: Modifier = Modifier,
    leading: (@Composable () -> Unit)? = null,
    actions: (@Composable RowScope.() -> Unit)? = null,
    action: (@Composable () -> Unit)? = null,
    showDivider: Boolean = false,
) {
    Column(modifier.fillMaxWidth().statusBarsPadding()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(YjSizes.topBarHeight)
                .padding(horizontal = 4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leading?.invoke()
                Spacer(Modifier.weight(1f))
                actions?.invoke(this)
                action?.invoke()
            }
            YjText(
                text = title,
                modifier = Modifier.align(Alignment.Center),
                style = YjDesign.typography.subtitle,
                color = YjDesign.colors.textPrimary,
                maxLines = 1,
                textAlign = TextAlign.Center,
            )
        }
        if (showDivider) YjDivider()
    }
}

@Composable
fun YjEmpty(
    text: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .background(YjDesign.colors.surfaceAlt),
            contentAlignment = Alignment.Center,
        ) {
            YjIcon(type = YjIconType.Journal, color = YjDesign.colors.textTertiary)
        }
        YjText(
            text = text,
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            textAlign = TextAlign.Center,
        )
        action?.invoke()
    }
}

@Composable
fun YjSkeleton(modifier: Modifier = Modifier, height: Dp = 16.dp) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surfaceAlt),
    )
}

@Composable
fun YjSpinner(
    modifier: Modifier = Modifier,
    contentDescription: String? = null,
    size: Dp = 28.dp,
    strokeWidth: Dp = 3.dp,
) {
    val color = YjDesign.colors.primary
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "yj-spinner")
    val angle by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(900, easing = androidx.compose.animation.core.LinearEasing),
        ),
        label = "yj-spinner-angle",
    )
    androidx.compose.foundation.Canvas(
        modifier = modifier
            .size(size)
            .semantics {
                if (contentDescription != null) this.contentDescription = contentDescription
            },
    ) {
        drawArc(
            color = color,
            startAngle = angle,
            sweepAngle = 280f,
            useCenter = false,
            style = androidx.compose.ui.graphics.drawscope.Stroke(
                width = strokeWidth.toPx(),
                cap = androidx.compose.ui.graphics.StrokeCap.Round,
            ),
        )
    }
}
