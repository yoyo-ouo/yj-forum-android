package top.crazying.forum.feature.postdetail

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSkeleton
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.CommentDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.feature.newspaper.RichText

/**
 * 评论展示用的单层归并视图：
 * 后代沿 parent_id 回溯到「最近存在的顶层祖先」挂到该主评论下（父级缺失则提升为顶层，避免评论消失）；
 * 主评论最新在前，回复组内保持服务端升序。
 */
internal data class CommentThread(
    val root: CommentDto,
    val replies: List<CommentThreadReply>,
)

internal data class CommentThreadReply(
    val comment: CommentDto,
    val replyToName: String?,
)

internal fun buildCommentThreads(comments: List<CommentDto>): List<CommentThread> {
    if (comments.isEmpty()) return emptyList()
    val byId = comments.associateBy { it.id }
    val promoted = HashSet<String>()
    val replies = LinkedHashMap<String, MutableList<CommentThreadReply>>()
    for (comment in comments) {
        val parentId = comment.parentId?.takeIf { it.isNotBlank() } ?: continue
        var cursor: CommentDto? = byId[parentId]
        val seen = HashSet<String>()
        var rootId: String? = null
        while (cursor != null && seen.add(cursor.id)) {
            val nextParent = cursor.parentId?.takeIf { it.isNotBlank() }
            if (nextParent == null) {
                rootId = cursor.id
                break
            }
            cursor = byId[nextParent]
        }
        if (rootId == null) {
            promoted += comment.id
        } else {
            val replyToName = if (parentId == rootId) null else byId[parentId]?.userName?.takeIf { it.isNotBlank() }
            replies.getOrPut(rootId) { mutableListOf() } += CommentThreadReply(comment = comment, replyToName = replyToName)
        }
    }
    val roots = comments.filter { it.parentId.isNullOrBlank() || it.id in promoted }
    return roots.asReversed().map { root -> CommentThread(root = root, replies = replies[root.id].orEmpty()) }
}

/** 一条主评论 + 其缩进的回复组。 */
@Composable
internal fun CommentThreadItem(
    thread: CommentThread,
    viewerId: String,
    contentRepository: ContentRepository,
    onOpenUser: (String) -> Unit,
    onLike: (CommentDto) -> Unit,
    onReply: (CommentDto) -> Unit,
    onDelete: (CommentDto) -> Unit,
) {
    val colors = YjDesign.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .padding(YjSpacing.md),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        CommentRow(
            comment = thread.root,
            replyToName = null,
            compact = false,
            canDelete = viewerId.isNotBlank() && viewerId == thread.root.userId,
            contentRepository = contentRepository,
            onOpenUser = onOpenUser,
            onLike = { onLike(thread.root) },
            onReply = { onReply(thread.root) },
            onDelete = { onDelete(thread.root) },
        )
        if (thread.replies.isNotEmpty()) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(start = 40.dp),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                thread.replies.forEach { reply ->
                    CommentRow(
                        comment = reply.comment,
                        replyToName = reply.replyToName,
                        compact = true,
                        canDelete = viewerId.isNotBlank() && viewerId == reply.comment.userId,
                        contentRepository = contentRepository,
                        onOpenUser = onOpenUser,
                        onLike = { onLike(reply.comment) },
                        onReply = { onReply(reply.comment) },
                        onDelete = { onDelete(reply.comment) },
                    )
                }
            }
        }
    }
}

/** 单条评论：头像/名字（点击进主页）、会馆 chip、时间、正文（HTML 或 markdown 原文）。 */
@Composable
private fun CommentRow(
    comment: CommentDto,
    replyToName: String?,
    compact: Boolean,
    canDelete: Boolean,
    contentRepository: ContentRepository,
    onOpenUser: (String) -> Unit,
    onLike: () -> Unit,
    onReply: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = YjDesign.colors
    val displayName = comment.userName.ifBlank { "匿名" }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjAvatar(
            url = resolveMediaUrl(comment.userAvatar),
            name = displayName,
            size = if (compact) 26.dp else 32.dp,
            modifier = Modifier
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = { onOpenUser(comment.userId) },
                )
                .semantics { contentDescription = "查看 $displayName 的主页" },
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjText(
                    text = displayName,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = { onOpenUser(comment.userId) },
                        )
                        .semantics { contentDescription = "查看 $displayName 的主页" },
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
                if (comment.userGuildName.isNotBlank()) {
                    YjChip(
                        text = if (comment.userIsLeader) "${comment.userGuildName}·馆长" else comment.userGuildName,
                        background = parseHexColor(comment.userGuildThemeColor),
                        contentColor = Color.White,
                    )
                }
                YjText(
                    text = timeAgo(comment.createdAt),
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            if (replyToName != null) {
                YjText(
                    text = "回复 @$replyToName",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            if (comment.content.isNotBlank()) {
                if (comment.contentFormat.equals("markdown", ignoreCase = true)) {
                    YjText(
                        text = comment.content,
                        style = YjDesign.typography.body,
                        color = colors.textPrimary,
                    )
                } else {
                    RichText(html = comment.content, contentRepository = contentRepository)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.xs),
            ) {
                CommentAction(
                    icon = YjIconType.Like,
                    text = if (comment.likes > 0) formatCount(comment.likes) else "点赞",
                    description = if (comment.likedByMe) "取消点赞" else "点赞评论",
                    active = comment.likedByMe,
                    onClick = onLike,
                )
                CommentAction(
                    icon = YjIconType.Comment,
                    text = "回复",
                    description = "回复评论",
                    onClick = onReply,
                )
                if (canDelete) {
                    CommentAction(
                        icon = YjIconType.Close,
                        text = "删除",
                        description = "删除评论",
                        danger = true,
                        onClick = onDelete,
                    )
                }
            }
        }
    }
}

@Composable
private fun CommentAction(
    icon: YjIconType,
    text: String,
    description: String,
    onClick: () -> Unit,
    active: Boolean = false,
    danger: Boolean = false,
) {
    val colors = YjDesign.colors
    val tint = when {
        danger -> colors.danger
        active -> colors.primary
        else -> colors.textTertiary
    }
    Row(
        modifier = Modifier
            .heightIn(min = 36.dp)
            .clip(YjDesign.shapes.pill)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .padding(horizontal = 6.dp, vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        YjIcon(type = icon, size = 14.dp, color = tint)
        YjText(text = text, style = YjDesign.typography.label, color = tint, maxLines = 1)
    }
}

/** 评论区骨架：正文先出，评论单独出骨架。 */
@Composable
internal fun CommentListSkeleton() {
    val colors = YjDesign.colors
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        repeat(3) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YjDesign.shapes.card)
                    .background(colors.surface)
                    .padding(YjSpacing.md),
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(colors.surfaceAlt),
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    YjSkeleton(Modifier.fillMaxWidth(0.32f), 12.dp)
                    YjSkeleton(Modifier.fillMaxWidth(), 12.dp)
                    YjSkeleton(Modifier.fillMaxWidth(0.7f), 12.dp)
                }
            }
        }
    }
}

/** 评论加载失败：内联重试，不影响正文阅读。 */
@Composable
internal fun CommentsError(message: String?, onRetry: () -> Unit) {
    YjCard(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
        YjText(
            text = "评论加载失败",
            style = YjDesign.typography.bodyStrong,
            color = YjDesign.colors.textPrimary,
        )
        YjText(
            text = message?.takeIf { it.isNotBlank() } ?: "请稍后重试",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textSecondary,
        )
        YjTextButton(text = "重试", onClick = onRetry)
    }
}

/** 「加载更早的评论」：放在列表末尾（主评论最新在前，更早的在下方）。 */
@Composable
internal fun LoadMoreComments(loading: Boolean, onLoadMore: () -> Unit) {
    Box(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        contentAlignment = Alignment.Center,
    ) {
        if (loading) {
            YjSpinner(size = 20.dp, strokeWidth = 2.dp, contentDescription = "加载更早的评论")
        } else {
            YjTextButton(text = "加载更早的评论", onClick = onLoadMore)
        }
    }
}

/** 底部固定输入栏：多行、≤500 字计数、回复态可取消、发送中禁用防重。 */
@Composable
internal fun CommentInputBar(state: PostDetailState) {
    val colors = YjDesign.colors
    val replyTarget = state.replyTarget
    val canSend = state.draft.isNotBlank() && !state.submitting
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface)
            .navigationBarsPadding()
            .imePadding(),
    ) {
        YjDivider()
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (replyTarget != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(YjDesign.shapes.cardSmall)
                        .background(colors.primarySoft)
                        .padding(start = 10.dp, end = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    YjText(
                        text = "回复 @${replyTarget.userName.ifBlank { "匿名" }}",
                        modifier = Modifier.weight(1f),
                        style = YjDesign.typography.label,
                        color = colors.primary,
                        maxLines = 1,
                    )
                    YjIconButton(
                        type = YjIconType.Close,
                        onClick = state::cancelReply,
                        contentDescription = "取消回复",
                        tint = colors.textTertiary,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjTextField(
                    value = state.draft,
                    onValueChange = state::updateDraft,
                    modifier = Modifier.weight(1f),
                    placeholder = if (replyTarget != null) {
                        "回复 ${replyTarget.userName.ifBlank { "匿名" }}…"
                    } else {
                        "写下你的评论…"
                    },
                    singleLine = false,
                    minLines = 1,
                    maxLines = 4,
                    counter = "${state.draftLength}/$CommentMaxLength",
                )
                if (state.submitting) {
                    Box(
                        modifier = Modifier.size(YjSizes.touchTarget),
                        contentAlignment = Alignment.Center,
                    ) {
                        YjSpinner(size = 20.dp, strokeWidth = 2.2.dp, contentDescription = "发送中")
                    }
                } else {
                    YjIconButton(
                        type = YjIconType.Send,
                        onClick = state::submitComment,
                        contentDescription = "发送评论",
                        tint = if (canSend) colors.primary else colors.textTertiary,
                        enabled = canSend,
                    )
                }
            }
        }
    }
}
