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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.FeedItemDto
import top.crazying.forum.data.remote.dto.NewspaperIssueDto

/** 期刊行卡片：封面 / 期号 / 标题 / 摘要 / 稿件数；整卡点击进入期刊。 */
@Composable
internal fun JournalIssueCard(
    issue: NewspaperIssueDto,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开期刊",
                onClick = onClick,
            )
            .padding(YjSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        JournalCover(issue = issue)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            YjText(
                text = "第 ${issue.issueNo} 期",
                style = YjDesign.typography.label,
                color = colors.primary,
                maxLines = 1,
            )
            YjText(
                text = issue.title.ifBlank { "妖精论坛报" },
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 2,
            )
            if (issue.summary.isNotBlank()) {
                YjText(
                    text = issue.summary,
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                    maxLines = 2,
                )
            }
            YjText(
                text = "共 ${issue.itemCount} 篇稿件",
                style = YjDesign.typography.caption,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun JournalCover(issue: NewspaperIssueDto) {
    val colors = YjDesign.colors
    val url = resolveMediaUrl(issue.coverMediaId)
    Box(
        modifier = Modifier
            .width(72.dp)
            .height(96.dp)
            .clip(YjDesign.shapes.cardSmall)
            .background(colors.surfaceAlt),
        contentAlignment = Alignment.Center,
    ) {
        if (url != null) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current)
                    .data(url)
                    .crossfade(true)
                    .build(),
                contentDescription = issue.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            YjText(
                text = "第 ${issue.issueNo} 期",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

/** 文章卡片（纯展示，主体不响应点击）。 */
@Composable
internal fun ArticleCard(
    article: FeedItemDto,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = YjDesign.colors
    val author = article.author?.name?.takeIf { it.isNotBlank() }
        ?: article.userName.ifBlank { "匿名" }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(YjSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(YjDesign.shapes.cardSmall)
                .background(colors.primarySoft),
            contentAlignment = Alignment.Center,
        ) {
            YjIcon(type = YjIconType.Journal, size = 22.dp, color = colors.primary)
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YjChip(text = "文章", background = colors.primarySoft, contentColor = colors.primary)
                val guildName = article.guildName?.takeIf { it.isNotBlank() }
                if (guildName != null) {
                    YjChip(
                        text = guildName,
                        background = parseHexColor(article.guildThemeColor),
                        contentColor = Color.White,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjText(
                    text = article.userName.ifBlank { "匿名" },
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
                YjText(
                    text = "·",
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
                YjText(
                    text = timeAgo(article.createdAt ?: article.updatedAt),
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            if (article.title.isNotBlank()) {
                YjText(
                    text = article.title,
                    style = YjDesign.typography.subtitle,
                    color = colors.textPrimary,
                    maxLines = 2,
                )
            }
            if (article.summary.isNotBlank()) {
                YjText(
                    text = article.summary,
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                    maxLines = 2,
                )
            }
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    YjIcon(type = YjIconType.Eye, size = 15.dp, color = colors.textTertiary)
                    YjText(
                        text = formatCount(article.views),
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
                YjText(
                    text = "执笔 $author",
                    modifier = Modifier.weight(1f, fill = false),
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
                YjText(
                    text = "参与 ${article.participantsCount}",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}
