package top.crazying.forum.feature.postdetail

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjConfirmDialog
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjSkeleton
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.CommentDto
import top.crazying.forum.data.remote.dto.PostDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.data.repository.SessionState
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId

/** 评论区在 LazyColumn 里的固定下标：正文 item 恒为 0，评论标题恒为 1。 */
private const val CommentsHeaderItemIndex = 1

/**
 * 帖子详情页：正文 + 评论 + 点赞/收藏/分享/举报/删除 + 底部评论输入栏。
 *
 * 正文与评论并行加载、各自骨架/错误重试；下拉刷新同时重拉两者。
 */
@Composable
fun PostDetailScreen(
    container: AppContainer,
    postId: String,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenReport: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val state = remember(container, postId) { PostDetailState(container, postId, scope) }
    val listState = rememberLazyListState()
    val context = LocalContext.current
    val session by container.authRepository.state.collectAsState()
    val viewerId = (session as? SessionState.LoggedIn)?.user?.id.orEmpty()
    var confirmDeletePost by remember { mutableStateOf(false) }
    var commentToDelete by remember { mutableStateOf<CommentDto?>(null) }

    LaunchedEffect(state) { state.load() }

    val threads = remember(state.comments) { buildCommentThreads(state.comments) }

    fun scrollToComments() {
        scope.launch { listState.animateScrollToItem(CommentsHeaderItemIndex) }
    }

    fun sharePost() {
        val post = state.post ?: return
        val siteBase = top.crazying.forum.BuildConfig.API_BASE_URL.substringBefore("/ov2/api")
        val url = "$siteBase/post/${post.id.ifBlank { postId }}"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, post.title)
            putExtra(Intent.EXTRA_TEXT, if (post.title.isBlank()) url else "${post.title}\n$url")
        }
        val started = runCatching {
            context.startActivity(Intent.createChooser(intent, "分享帖子"))
        }.isSuccess
        if (!started) {
            copyLinkToClipboard(context, url)
            container.toast.success("链接已复制")
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "帖子详情",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
            showDivider = true,
        )

        Box(modifier = Modifier.weight(1f)) {
            YjPullRefresh(refreshing = state.refreshing, onRefresh = state::refresh) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = YjSpacing.md, bottom = YjSpacing.xxl),
                    verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
                ) {
                    item(key = "post-detail") {
                        Box(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
                            val post = state.post
                            when {
                                post != null -> PostDetailBody(
                                    post = post,
                                    liked = state.liked,
                                    favorited = state.favorited,
                                    canDelete = viewerId.isNotBlank() && viewerId == post.userId,
                                    commentCount = state.commentCount,
                                    contentRepository = container.contentRepository,
                                    onOpenUser = onOpenUser,
                                    onLike = state::toggleLike,
                                    onFavorite = state::toggleFavorite,
                                    onComment = { scrollToComments() },
                                    onShare = { sharePost() },
                                    onReport = { onOpenReport(postId) },
                                    onDelete = { confirmDeletePost = true },
                                )
                                state.detailLoading -> PostDetailSkeleton()
                                else -> PostDetailError(message = state.detailError, onRetry = state::retryDetail)
                            }
                        }
                    }

                    item(key = "comments-header") {
                        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
                            YjSectionTitle(
                                text = "评论",
                                trailing = {
                                    if (state.commentsLoading && state.comments.isEmpty()) {
                                        YjSpinner(size = 16.dp, strokeWidth = 2.dp, contentDescription = "评论加载中")
                                    } else {
                                        YjText(
                                            text = formatCount(state.commentCount),
                                            style = YjDesign.typography.caption,
                                            color = colors.textTertiary,
                                            maxLines = 1,
                                        )
                                    }
                                },
                            )
                        }
                    }

                    when {
                        state.commentsLoading && state.comments.isEmpty() -> item(key = "comments-loading") {
                            CommentListSkeleton()
                        }

                        state.comments.isEmpty() && state.commentsError != null -> item(key = "comments-error") {
                            CommentsError(message = state.commentsError, onRetry = state::retryComments)
                        }

                        threads.isEmpty() -> item(key = "comments-empty") {
                            YjEmpty(text = "还没有评论，快来抢沙发～", modifier = Modifier.fillMaxWidth())
                        }

                        else -> {
                            items(threads, key = { thread -> thread.root.id }) { thread ->
                                CommentThreadItem(
                                    thread = thread,
                                    viewerId = viewerId,
                                    contentRepository = container.contentRepository,
                                    onOpenUser = onOpenUser,
                                    onLike = { comment -> state.toggleCommentLike(comment.id) },
                                    onReply = { comment -> state.replyTo(comment) },
                                    onDelete = { comment -> commentToDelete = comment },
                                )
                            }
                            if (state.commentsHasMore) {
                                item(key = "comments-load-more") {
                                    LoadMoreComments(
                                        loading = state.loadingMoreComments,
                                        onLoadMore = state::loadMoreComments,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        if (state.post != null) {
            CommentInputBar(state = state)
        }
    }

    if (confirmDeletePost) {
        YjConfirmDialog(
            visible = true,
            title = "删除帖子",
            message = "删除后无法恢复，确定删除这篇帖子吗？",
            confirmText = if (state.deletingPost) "删除中…" else "删除",
            onConfirm = {
                confirmDeletePost = false
                state.deletePost(onDeleted = onBack)
            },
            onDismiss = { if (!state.deletingPost) confirmDeletePost = false },
            confirmDanger = true,
            dismissible = !state.deletingPost,
        )
    }

    val pendingComment = commentToDelete
    if (pendingComment != null) {
        YjConfirmDialog(
            visible = true,
            title = "删除评论",
            message = "确定删除这条评论吗？",
            confirmText = "删除",
            onConfirm = {
                commentToDelete = null
                state.deleteComment(pendingComment.id)
            },
            onDismiss = { commentToDelete = null },
            confirmDanger = true,
        )
    }
}

@Composable
private fun PostDetailBody(
    post: PostDto,
    liked: Boolean,
    favorited: Boolean,
    canDelete: Boolean,
    commentCount: Int,
    contentRepository: ContentRepository,
    onOpenUser: (String) -> Unit,
    onLike: () -> Unit,
    onFavorite: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
) {
    val colors = YjDesign.colors
    YjCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CategoryChip(category = post.category)
            GuildChip(
                name = post.guildName.orEmpty(),
                colorHex = post.guildThemeColor,
                modifier = Modifier.weight(1f, fill = false),
            )
        }
        if (isScheduled(post.publishedAt)) {
            ScheduledChip(publishedAt = post.publishedAt)
        }
        YjText(
            text = post.title.ifBlank { "无标题" },
            style = YjDesign.typography.headline,
            color = colors.textPrimary,
        )
        AuthorRow(post = post, onOpenUser = onOpenUser)
        if (post.content.isNotBlank()) {
            if (post.contentFormat.equals("markdown", ignoreCase = true)) {
                YjText(
                    text = post.content,
                    style = YjDesign.typography.body,
                    color = colors.textPrimary,
                )
            } else {
                RichText(html = post.content, contentRepository = contentRepository)
            }
        } else {
            YjText(text = "（无正文）", style = YjDesign.typography.body, color = colors.textTertiary)
        }
        YjDivider()
        PostActionBar(
            likes = post.likes,
            liked = liked,
            favorited = favorited,
            commentCount = commentCount,
            canDelete = canDelete,
            onLike = onLike,
            onFavorite = onFavorite,
            onComment = onComment,
            onShare = onShare,
            onReport = onReport,
            onDelete = onDelete,
        )
    }
}

@Composable
private fun AuthorRow(post: PostDto, onOpenUser: (String) -> Unit) {
    val colors = YjDesign.colors
    val displayName = post.userName.ifBlank { "匿名" }
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Button,
                    onClick = { onOpenUser(post.userId) },
                )
                .semantics { contentDescription = "查看 $displayName 的主页" },
            contentAlignment = Alignment.Center,
        ) {
            YjAvatar(
                url = resolveMediaUrl(post.userAvatar),
                name = displayName,
                size = 36.dp,
            )
        }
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
                            onClick = { onOpenUser(post.userId) },
                        )
                        .semantics { contentDescription = "查看 $displayName 的主页" },
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (post.userGuildName.isNotBlank()) {
                    YjChip(
                        text = if (post.userIsLeader) "${post.userGuildName}·馆长" else post.userGuildName,
                        background = parseHexColor(post.userGuildThemeColor),
                        contentColor = Color.White,
                    )
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjText(
                    text = timeAgo(post.createdAt ?: post.publishedAt),
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
                YjText(text = "·", style = YjDesign.typography.caption, color = colors.textTertiary, maxLines = 1)
                YjIcon(type = YjIconType.Eye, size = 13.dp, color = colors.textTertiary)
                YjText(
                    text = formatCount(post.views),
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun PostActionBar(
    likes: Int,
    liked: Boolean,
    favorited: Boolean,
    commentCount: Int,
    canDelete: Boolean,
    onLike: () -> Unit,
    onFavorite: () -> Unit,
    onComment: () -> Unit,
    onShare: () -> Unit,
    onReport: () -> Unit,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(2.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        PostAction(
            icon = YjIconType.Like,
            text = formatCount(likes),
            description = if (liked) "取消点赞" else "点赞",
            active = liked,
            onClick = onLike,
            modifier = Modifier.weight(1f),
        )
        PostAction(
            icon = YjIconType.Bookmark,
            text = if (favorited) "已收藏" else "收藏",
            description = if (favorited) "取消收藏" else "收藏帖子",
            active = favorited,
            onClick = onFavorite,
            modifier = Modifier.weight(1f),
        )
        PostAction(
            icon = YjIconType.Comment,
            text = formatCount(commentCount),
            description = "查看评论",
            onClick = onComment,
            modifier = Modifier.weight(1f),
        )
        PostAction(
            icon = YjIconType.Share,
            text = "分享",
            description = "分享帖子",
            onClick = onShare,
            modifier = Modifier.weight(1f),
        )
        PostAction(
            icon = YjIconType.Flag,
            text = "举报",
            description = "举报帖子",
            onClick = onReport,
            modifier = Modifier.weight(1f),
        )
        if (canDelete) {
            PostAction(
                icon = YjIconType.Close,
                text = "删除",
                description = "删除帖子",
                danger = true,
                onClick = onDelete,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

@Composable
private fun PostAction(
    icon: YjIconType,
    text: String,
    description: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    active: Boolean = false,
    danger: Boolean = false,
) {
    val colors = YjDesign.colors
    val tint = when {
        danger -> colors.danger
        active -> colors.primary
        else -> colors.textSecondary
    }
    Column(
        modifier = modifier
            .heightIn(min = YjSizes.touchTarget)
            .clip(YjDesign.shapes.cardSmall)
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .semantics { contentDescription = description }
            .padding(vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        YjIcon(type = icon, size = 19.dp, color = tint)
        YjText(
            text = text,
            style = YjDesign.typography.label,
            color = tint,
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryChip(category: String) {
    val key = categoryKey(category)
    val color = categoryColor(key)
    YjChip(
        text = categoryLabel(key),
        background = color.copy(alpha = 0.14f),
        contentColor = color,
    )
}

@Composable
private fun GuildChip(name: String, colorHex: String?, modifier: Modifier = Modifier) {
    val guildName = name.takeIf { it.isNotBlank() }
    val background = if (guildName != null) parseHexColor(colorHex) else PublicSpaceColor
    YjChip(text = guildName ?: "公共空间", modifier = modifier, background = background, contentColor = Color.White)
}

@Composable
private fun ScheduledChip(publishedAt: String?) {
    val colors = YjDesign.colors
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(9.dp))
            .background(colors.warning.copy(alpha = 0.14f))
            .padding(horizontal = 8.dp, vertical = 3.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        YjIcon(type = YjIconType.Clock, size = 12.dp, color = colors.warning)
        YjText(
            text = "定时发布 ${formatScheduledAt(publishedAt)}",
            style = YjDesign.typography.label,
            color = colors.warning,
            maxLines = 1,
        )
    }
}

@Composable
private fun PostDetailSkeleton() {
    val colors = YjDesign.colors
    YjCard(modifier = Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            YjSkeleton(Modifier.fillMaxWidth(0.14f), 18.dp)
            YjSkeleton(Modifier.fillMaxWidth(0.22f), 18.dp)
        }
        YjSkeleton(Modifier.fillMaxWidth(0.85f), 24.dp)
        Row(horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(36.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceAlt),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                YjSkeleton(Modifier.fillMaxWidth(0.36f), 12.dp)
                YjSkeleton(Modifier.fillMaxWidth(0.26f), 10.dp)
            }
        }
        YjSkeleton(Modifier.fillMaxWidth(), 14.dp)
        YjSkeleton(Modifier.fillMaxWidth(), 14.dp)
        YjSkeleton(Modifier.fillMaxWidth(0.7f), 14.dp)
    }
}

@Composable
private fun PostDetailError(message: String?, onRetry: () -> Unit) {
    YjCard(modifier = Modifier.fillMaxWidth()) {
        YjText(
            text = "帖子加载失败",
            style = YjDesign.typography.subtitle,
            color = YjDesign.colors.textPrimary,
        )
        YjText(
            text = message?.takeIf { it.isNotBlank() } ?: "帖子不存在或已删除，请稍后重试",
            style = YjDesign.typography.body,
            color = YjDesign.colors.textSecondary,
        )
        YjButton(
            text = "重试",
            onClick = onRetry,
            variant = YjButtonVariant.Secondary,
            modifier = Modifier.fillMaxWidth(),
        )
    }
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

private fun copyLinkToClipboard(context: Context, text: String) {
    val manager = context.getSystemService(ClipboardManager::class.java) ?: return
    manager.setPrimaryClip(ClipData.newPlainText("帖子链接", text))
}

private fun parseInstantOrNull(raw: String?): Instant? {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return null
    return try {
        Instant.parse(value)
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(value).toInstant()
        } catch (_: Exception) {
            null
        }
    }
}

/** published_at 在未来即视为定时帖（留 5 秒余量防时钟抖动）。 */
private fun isScheduled(publishedAt: String?): Boolean {
    val instant = parseInstantOrNull(publishedAt) ?: return false
    return instant.isAfter(Instant.now().plusSeconds(5))
}

private fun formatScheduledAt(raw: String?): String {
    val instant = parseInstantOrNull(raw) ?: return ""
    val dateTime = instant.atZone(ZoneId.systemDefault()).toLocalDateTime()
    return "%d-%02d-%02d %02d:%02d".format(
        dateTime.year,
        dateTime.monthValue,
        dateTime.dayOfMonth,
        dateTime.hour,
        dateTime.minute,
    )
}
