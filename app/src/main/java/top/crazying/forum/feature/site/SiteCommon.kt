package top.crazying.forum.feature.site

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

internal fun siteErrorMessage(error: Throwable): String =
    error.message?.takeIf { it.isNotBlank() } ?: "加载失败，请稍后重试"

internal fun siteCodePointCount(text: String): Int = text.codePointCount(0, text.length)

private val SiteTimeFormatter: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

/** 站点时间：精确到分钟；无法解析时返回 —。 */
internal fun formatSiteTime(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return "—"
    val instant = try {
        Instant.parse(value)
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(value).toInstant()
        } catch (_: Exception) {
            null
        }
    } ?: return "—"
    return SiteTimeFormatter.format(instant)
}

/** Bug 反馈四态：0 未处理 / 1 处理中 / 2 已处理 / 3 关闭。 */
internal fun bugStatusLabel(status: Int): String = when (status) {
    0 -> "未处理"
    1 -> "处理中"
    2 -> "已处理"
    3 -> "关闭"
    else -> "未知"
}

@Composable
internal fun bugStatusColors(status: Int): Pair<Color, Color> {
    val colors = YjDesign.colors
    return when (status) {
        0 -> colors.warning.copy(alpha = 0.14f) to colors.warning
        1 -> colors.primary.copy(alpha = 0.14f) to colors.primary
        2 -> colors.success.copy(alpha = 0.14f) to colors.success
        else -> colors.surfaceAlt to colors.textTertiary
    }
}

@Composable
internal fun BugStatusChip(status: Int, modifier: Modifier = Modifier) {
    val (background, contentColor) = bugStatusColors(status)
    YjChip(
        text = bugStatusLabel(status),
        modifier = modifier,
        background = background,
        contentColor = contentColor,
    )
}

/** 站点页统一骨架：顶栏（返回）+ 内容区（自带底部导航栏留白）。 */
@Composable
internal fun SiteScaffold(
    title: String,
    onBack: () -> Unit,
    actions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(YjDesign.colors.background)
            .navigationBarsPadding(),
    ) {
        YjTopBar(
            title = title,
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = onBack,
                    contentDescription = "返回",
                )
            },
            actions = actions,
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f), content = content)
    }
}

@Composable
internal fun SiteLoading(modifier: Modifier = Modifier, text: String = "加载中") {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        YjSpinner(size = 28.dp, contentDescription = text)
    }
}

@Composable
internal fun SiteErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(YjSpacing.xxl),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        YjText(
            text = message,
            style = YjDesign.typography.body,
            color = YjDesign.colors.danger,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(YjSpacing.lg))
        YjButton(text = "重试", onClick = onRetry)
    }
}
