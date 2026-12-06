package top.crazying.forum.feature.posts

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.PostItemDto

/**
 * 帖子卡：header（头像 + 徽章 + 作者/时间 + 标题）、summary（独立全宽摘要）、footer（统计 + 三点）。
 * 无描边、无阴影、无渐变、无高光。
 */
@Composable
internal fun PostCard(
    post: PostItemDto,
    showGuildTag: Boolean,
    onMoreClick: (PostItemDto) -> Unit,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = YjDesign.colors
    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
            .padding(YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        // header 容器：标题在头像右侧，与摘要分开。
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            YjAvatar(
                url = resolveMediaUrl(post.userAvatar),
                name = post.userName,
                size = YjSizes.avatarMd,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    CategoryBadge(category = post.category)
                    if (showGuildTag) SpaceBadge(post = post)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    YjText(
                        text = post.userName.ifBlank { "匿名" },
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
                        text = timeAgo(post.createdAt ?: post.publishedAt),
                        style = YjDesign.typography.caption,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
                if (post.title.isNotBlank()) {
                    YjText(
                        text = post.title,
                        style = YjDesign.typography.subtitle,
                        color = colors.textPrimary,
                        maxLines = 2,
                    )
                }
            }
        }

        // summary 容器：摘要单独一块、全宽靠左、2 行截断。
        if (post.summary.isNotBlank()) {
            YjText(
                text = post.summary,
                modifier = Modifier.fillMaxWidth(),
                style = YjDesign.typography.body,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }

        // footer 容器：浏览/赞/评论整体靠右，最右是三点。
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End,
        ) {
            PostStat(icon = YjIconType.Eye, value = post.views)
            Spacer(Modifier.width(12.dp))
            PostStat(icon = YjIconType.Like, value = post.likes)
            Spacer(Modifier.width(12.dp))
            PostStat(icon = YjIconType.Comment, value = post.commentCount)
            Spacer(Modifier.width(4.dp))
            PostMoreButton(onClick = { onMoreClick(post) })
        }
    }
}

@Composable
private fun PostMoreButton(onClick: () -> Unit) {
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = "更多操作" },
        contentAlignment = Alignment.Center,
    ) {
        YjIcon(type = YjIconType.Dots, size = 18.dp, color = YjDesign.colors.textTertiary)
    }
}

@Composable
private fun PostStat(icon: YjIconType, value: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        YjIcon(type = icon, size = 15.dp, color = YjDesign.colors.textTertiary)
        YjText(
            text = formatCount(value),
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryBadge(category: String) {
    val key = categoryKey(category)
    val color = categoryColor(key)
    YjChip(
        text = categoryLabel(key),
        background = color.copy(alpha = 0.14f),
        contentColor = color,
    )
}

@Composable
private fun SpaceBadge(post: PostItemDto) {
    val guildName = post.guildName?.takeIf { it.isNotBlank() }
    val background = if (guildName != null) parseHexColor(post.guildThemeColor) else PublicSpaceColor
    YjChip(text = guildName ?: "公共空间", background = background, contentColor = Color.White)
}

private val PublicSpaceColor = Color(0xFF3F5854)

/** 服务端分类是 key（general/talk/...）；兼容直接返回中文的旧数据。 */
private fun categoryKey(raw: String): String = when (raw) {
    "综合" -> "general"
    "闲聊" -> "talk"
    "求助" -> "question"
    "分享" -> "share"
    "创作" -> "creative"
    else -> raw
}

private fun categoryLabel(key: String): String = when (key) {
    "general" -> "综合"
    "talk" -> "闲聊"
    "question" -> "求助"
    "share" -> "分享"
    "creative" -> "创作"
    else -> key.ifBlank { "综合" }
}

/** 与 Web 端一致的低透明度分类底色，只用于徽章这种小面积强调。 */
private fun categoryColor(key: String): Color = when (key) {
    "general" -> Color(0xFF6A8C89)
    "talk" -> Color(0xFFF59E0B)
    "question" -> Color(0xFFEF4444)
    "share" -> Color(0xFF10B981)
    "creative" -> Color(0xFF8B5CF6)
    else -> Color(0xFF6A8C89)
}
