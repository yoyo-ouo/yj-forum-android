package top.crazying.forum.feature.search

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjSkeleton
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.ArticleSearchItemDto
import top.crazying.forum.data.remote.dto.CharacterSheetDto
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.remote.dto.UserBriefDto

/** 搜索结果区块标题（「全部」页分节用）。 */
@Composable
internal fun SearchSectionHeader(title: String) {
    YjSectionTitle(
        text = title,
        modifier = Modifier.padding(horizontal = YjSpacing.lg, vertical = YjSpacing.xs),
    )
}

/** 帖子结果卡：分类/会馆徽章 + 标题 + 摘要 + 作者与统计。 */
@Composable
internal fun SearchPostRow(
    post: PostItemDto,
    onClick: () -> Unit,
    onOpenAuthor: (String) -> Unit = {},
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开帖子",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YjChip(text = searchCategoryLabel(post.category))
            val guildName = post.guildName?.takeIf { it.isNotBlank() }
            if (guildName != null) {
                YjChip(
                    text = guildName,
                    background = parseHexColor(post.guildThemeColor),
                    contentColor = Color.White,
                )
            }
        }
        if (post.title.isNotBlank()) {
            YjText(
                text = post.title,
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 2,
            )
        }
        if (post.summary.isNotBlank()) {
            YjText(
                text = post.summary,
                style = YjDesign.typography.body,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            SearchAuthorName(post = post, onOpenAuthor = onOpenAuthor)
            YjText(
                text = timeAgo(post.createdAt ?: post.publishedAt),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            SearchMiniStat(YjIconType.Eye, post.views)
            SearchMiniStat(YjIconType.Like, post.likes)
            SearchMiniStat(YjIconType.Comment, post.commentCount)
        }
    }
}

/** 列表里的作者名可点：进入作者主页（父卡片的点击由子元素消费）。 */
@Composable
private fun SearchAuthorName(post: PostItemDto, onOpenAuthor: (String) -> Unit) {
    val name = post.userName.ifBlank { "匿名" }
    if (post.userId.isBlank()) {
        YjText(
            text = name,
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
        return
    }
    val interaction = remember { MutableInteractionSource() }
    Box(
        modifier = Modifier
            .clip(YjDesign.shapes.cardSmall)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开作者主页",
                onClick = { onOpenAuthor(post.userId) },
            )
            .padding(horizontal = 2.dp, vertical = 2.dp),
    ) {
        YjText(
            text = name,
            style = YjDesign.typography.label,
            color = YjDesign.colors.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun SearchMiniStat(icon: YjIconType, value: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        YjIcon(type = icon, size = 14.dp, color = YjDesign.colors.textTertiary)
        YjText(
            text = formatCount(value),
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

/** 用户结果行：头像 + 名字/前缀 + 简介 + 关注/互关标记。 */
@Composable
internal fun SearchUserRow(user: UserBriefDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开用户主页",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjAvatar(url = resolveMediaUrl(user.avatar), name = user.name, size = 44.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YjText(
                    text = user.name.ifBlank { "未命名" },
                    modifier = Modifier.weight(1f, fill = false),
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (user.prefix.isNotBlank()) YjChip(text = user.prefix)
                if (user.isFollowing) {
                    YjChip(
                        text = if (user.isMutual) "互关" else "已关注",
                        background = colors.success.copy(alpha = 0.12f),
                        contentColor = colors.success,
                    )
                }
            }
            YjText(
                text = user.intro.ifBlank { "这个人很懒，什么都没留下~" },
                style = YjDesign.typography.caption,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
    }
}

/** 文章结果行：图标 + 标题 + 会馆/时间。 */
@Composable
internal fun SearchArticleRow(article: ArticleSearchItemDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开文章",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(colors.primarySoft),
            contentAlignment = Alignment.Center,
        ) {
            YjIcon(type = YjIconType.Journal, size = 20.dp, color = colors.primary)
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            YjText(
                text = article.title.ifBlank { "无标题" },
                style = YjDesign.typography.bodyStrong,
                color = colors.textPrimary,
                maxLines = 2,
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (article.guildName.isNotBlank()) {
                    YjText(
                        text = article.guildName,
                        style = YjDesign.typography.label,
                        color = colors.primary,
                        maxLines = 1,
                    )
                }
                YjText(
                    text = timeAgo(article.createdAt),
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 角色结果行：头像 + 名字/称号 + 别称 + 能力标签。 */
@Composable
internal fun SearchCharacterRow(sheet: CharacterSheetDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开角色卡",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjAvatar(url = resolveMediaUrl(sheet.avatar), name = sheet.name, size = 46.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YjText(
                    text = sheet.name.ifBlank { "未命名角色" },
                    modifier = Modifier.weight(1f, fill = false),
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (sheet.title.isNotBlank()) YjChip(text = sheet.title)
                YjText(
                    text = "♥ ${formatCount(sheet.likeCount)}",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            if (sheet.alias.isNotBlank()) {
                YjText(
                    text = "别称 · ${sheet.alias}",
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            if (sheet.abilities.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    sheet.abilities.take(3).forEach { ability ->
                        YjChip(
                            text = abilityLabel(ability.category, ability.detail),
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                }
            }
        }
    }
}

private fun abilityLabel(category: String, detail: String): String =
    if (detail.isBlank()) category else "$category · $detail"

/** 服务端分类是 key；兼容直接返回中文的旧数据（与帖子卡口径一致）。 */
private fun searchCategoryLabel(raw: String): String = when (raw) {
    "general", "综合" -> "综合"
    "talk", "闲聊" -> "闲聊"
    "question", "求助" -> "求助"
    "share", "分享" -> "分享"
    "creative", "创意", "创作" -> "创作"
    else -> raw.ifBlank { "综合" }
}

@Composable
internal fun SearchLoadingBlock() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        repeat(3) {
            YjSkeleton(height = 76.dp)
        }
    }
}

@Composable
internal fun SearchErrorBlock(message: String, onRetry: () -> Unit) {
    YjEmpty(
        text = message,
        modifier = Modifier.fillMaxWidth(),
        action = {
            YjButton(text = "重试", onClick = onRetry, variant = YjButtonVariant.Secondary)
        },
    )
}

@Composable
internal fun SearchEmptyBlock(text: String) {
    YjEmpty(text = text, modifier = Modifier.fillMaxWidth())
}

@Composable
internal fun SearchMoreLoadingRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjSpinner(size = 18.dp, strokeWidth = 2.dp, contentDescription = "加载更多")
        Spacer(Modifier.width(YjSpacing.sm))
        YjText(
            text = "加载中…",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
internal fun SearchEndRow() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.md),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = "没有更多了",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}
