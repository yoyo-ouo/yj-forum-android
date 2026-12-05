package top.crazying.forum.feature.guilds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjGuildLogo
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.guildLogoUrl
import top.crazying.forum.data.remote.dto.GuildDetailDto
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** ApiException.message 本身即人类可读文案；兜底成通用失败提示。 */
internal fun guildErrorMessage(error: Throwable): String =
    error.message?.takeIf { it.isNotBlank() } ?: "操作失败，请稍后重试"

@Composable
internal fun GuildBackButton(onBack: () -> Unit, modifier: Modifier = Modifier) {
    YjIconButton(
        type = YjIconType.Back,
        onClick = onBack,
        modifier = modifier,
        contentDescription = "返回",
        tint = YjDesign.colors.textPrimary,
    )
}

@Composable
internal fun GuildLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        YjSpinner(size = 28.dp, contentDescription = "加载中")
    }
}

@Composable
internal fun GuildError(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(YjSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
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

/** 入馆申请状态：0 待审核 / 1 已通过 / 2 未通过 / 3 已撤回。 */
internal fun joinStatusLabel(status: Int): String = when (status) {
    0 -> "待审核"
    1 -> "已通过"
    2 -> "未通过"
    3 -> "已撤回"
    else -> "处理中"
}

@Composable
internal fun joinStatusColors(status: Int): Pair<Color, Color> = when (status) {
    0 -> YjDesign.colors.warning.copy(alpha = 0.14f) to YjDesign.colors.warning
    1 -> YjDesign.colors.success.copy(alpha = 0.14f) to YjDesign.colors.success
    2 -> YjDesign.colors.danger.copy(alpha = 0.12f) to YjDesign.colors.danger
    else -> YjDesign.colors.surfaceAlt to YjDesign.colors.textTertiary
}

private val GUILD_TIME_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm").withZone(ZoneId.systemDefault())

/** 提交/处理时间：精确到分钟（Formats.kt 只有日期级工具）。 */
internal fun formatGuildTime(raw: String?): String {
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
    return GUILD_TIME_FORMAT.format(instant)
}

/** 申请 / 进度页顶部的会馆摘要（logo + 名称/#id + 简介）。 */
@Composable
internal fun GuildSummaryBanner(guild: GuildDetailDto, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(YjDesign.colors.surface)
            .padding(YjSpacing.lg),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjGuildLogo(
            url = guildLogoUrl(guild.logoFileId, guild.hasLogo),
            name = guild.name,
            colorHex = guild.themeColor,
            size = 46.dp,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                YjText(
                    text = guild.name,
                    modifier = Modifier.weight(1f),
                    style = YjDesign.typography.subtitle,
                    color = YjDesign.colors.textPrimary,
                    maxLines = 1,
                )
                YjText(
                    text = "#${guild.id}",
                    style = YjDesign.typography.label,
                    color = YjDesign.colors.textTertiary,
                    maxLines = 1,
                )
            }
            if (guild.intro.isNotBlank()) {
                YjText(
                    text = guild.intro,
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.textSecondary,
                    maxLines = 2,
                )
            }
        }
    }
}
