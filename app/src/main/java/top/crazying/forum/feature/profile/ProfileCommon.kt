package top.crazying.forum.feature.profile

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.Canvas
import androidx.core.net.toUri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.ui.theme.YjThemeMode

/** 二级页统一骨架：返回顶栏 + 内容区（内容自行滚动）。 */
@Composable
internal fun ProfilePage(
    title: String,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(modifier = Modifier.fillMaxSize().background(YjDesign.colors.background)) {
        YjTopBar(
            title = title,
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = onBack,
                    contentDescription = "返回",
                )
            },
        )
        content()
    }
}

/** 页面内容：竖向滚动 + 水平留白 + 底部安全区。 */
@Composable
internal fun ProfileContent(
    modifier: Modifier = Modifier,
    verticalArrangement: Arrangement.Vertical = Arrangement.spacedBy(YjSpacing.md),
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
        verticalArrangement = verticalArrangement,
        content = content,
    )
}

/** 无描边、无阴影的扁平列表分组。 */
@Composable
internal fun ProfileMenuGroup(
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(YjDesign.colors.surface)
            .padding(vertical = YjSpacing.xs),
        content = content,
    )
}

/** 设置类列表行：图标 + 标题 + 右侧文案 + 箭头，行间无分割线。 */
@Composable
internal fun ProfileMenuRow(
    title: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: YjIconType? = null,
    trailingText: String? = null,
    danger: Boolean = false,
    enabled: Boolean = true,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(YjDesign.shapes.cardSmall)
            .background(if (pressed && enabled) colors.surfaceAlt else Color.Transparent)
            .clickable(
                enabled = enabled,
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (danger) colors.danger.copy(alpha = 0.12f) else colors.primarySoft),
                contentAlignment = Alignment.Center,
            ) {
                YjIcon(
                    type = icon,
                    size = 18.dp,
                    color = if (danger) colors.danger else colors.primary,
                )
            }
        }
        YjText(
            text = title,
            modifier = Modifier.weight(1f),
            style = YjDesign.typography.bodyStrong,
            color = if (danger) colors.danger else colors.textPrimary,
            maxLines = 1,
        )
        if (!trailingText.isNullOrBlank()) {
            YjText(
                text = trailingText,
                style = YjDesign.typography.caption,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        if (!danger && enabled) {
            YjIcon(type = YjIconType.ChevronRight, size = 16.dp, color = colors.textTertiary)
        }
    }
}

/** 扁平单选项（主题等）：左侧图标 + 标题/说明 + 右侧自绘圆点。 */
@Composable
internal fun ProfileRadioRow(
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    icon: YjIconType? = null,
) {
    val colors = YjDesign.colors
    val accent = colors.primary
    val ring = if (selected) accent else colors.textTertiary
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .clip(YjDesign.shapes.cardSmall)
            .background(if (pressed) colors.surfaceAlt else Color.Transparent)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.RadioButton,
                onClick = onClick,
            )
            .semantics { this.selected = selected }
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        if (icon != null) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(11.dp))
                    .background(if (selected) accent.copy(alpha = 0.16f) else colors.surfaceAlt),
                contentAlignment = Alignment.Center,
            ) {
                YjIcon(type = icon, size = 18.dp, color = if (selected) accent else colors.textSecondary)
            }
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            YjText(
                text = title,
                style = if (selected) YjDesign.typography.bodyStrong else YjDesign.typography.body,
                color = if (selected) colors.textPrimary else colors.textSecondary,
                maxLines = 1,
            )
            if (!subtitle.isNullOrBlank()) {
                YjText(
                    text = subtitle,
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                )
            }
        }
        Canvas(modifier = Modifier.size(22.dp)) {
            val stroke = 1.8.dp.toPx()
            val radius = size.minDimension / 2f - stroke / 2f
            drawCircle(color = ring, radius = radius, style = Stroke(width = stroke))
            if (selected) {
                drawCircle(color = accent, radius = size.minDimension * 0.27f)
            }
        }
    }
}

/** 三列统计中的单列。 */
@Composable
internal fun ProfileStat(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        YjText(
            text = value,
            style = YjDesign.typography.subtitle,
            color = YjDesign.colors.textPrimary,
            maxLines = 1,
        )
        YjText(
            text = label,
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

/** 与 YjTextField 标签保持一致的字段标题。 */
@Composable
internal fun ProfileFieldLabel(text: String, modifier: Modifier = Modifier) {
    YjText(
        text = text,
        modifier = modifier.padding(start = 3.dp),
        style = YjDesign.typography.label,
        color = YjDesign.colors.textTertiary,
    )
}

/** 主题模式的中文名。 */
internal fun themeModeLabel(mode: YjThemeMode): String = when (mode) {
    YjThemeMode.Light -> "亮色"
    YjThemeMode.Dark -> "暗色"
    YjThemeMode.System -> "跟随系统"
}

/** 与服务端一致的字符计数口径：按码点而非 UTF-16 单元。 */
internal fun codePointLength(text: String): Int = text.codePointCount(0, text.length)

/** 用系统浏览器打开外部链接；无可用应用时返回 false。 */
internal fun openExternalUrl(context: Context, url: String): Boolean {
    return try {
        context.startActivity(Intent(Intent.ACTION_VIEW, url.toUri()))
        true
    } catch (_: ActivityNotFoundException) {
        false
    } catch (_: SecurityException) {
        false
    }
}
