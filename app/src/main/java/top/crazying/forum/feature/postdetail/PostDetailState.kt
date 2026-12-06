package top.crazying.forum.feature.postdetail

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.data.remote.dto.CommentDto
import top.crazying.forum.data.remote.dto.PostDto
import top.crazying.forum.di.AppContainer

/** 评论每页条数：与 Web 首屏一致。 */
internal const val CommentPageSize = 50

/** 评论正文上限：按码点计，与服务端「纯文本 1-500 字」口径一致。 */
internal const val CommentMaxLength = 500

/**
 * 帖子详情页状态。
 *
 * 正文与评论各自独立加载、独立重试：正文失败不影响评论区，评论慢/失败也不拖住正文首屏。
 * 所有请求都由页面传入的 scope 承载（离开页面即取消）；写操作成功后就地更新列表。
 */
internal class PostDetailState(
    private val container: AppContainer,
    private val postId: String,
    private val scope: CoroutineScope,
) {
    private val repository get() = container.postRepository

    // ---------- 正文 ----------

    var post by mutableStateOf<PostDto?>(null)
        private set
    var liked by mutableStateOf(false)
        private set
    var favorited by mutableStateOf(false)
        private set
    var detailLoading by mutableStateOf(true)
        private set
    var detailError by mutableStateOf<String?>(null)
        private set

    // ---------- 评论 ----------

    /** 服务端返回升序（最旧在前）；展示时主评论 reverse 成最新在前，回复组内保持升序。 */
    var comments by mutableStateOf<List<CommentDto>>(emptyList())
        private set
    var commentsLoading by mutableStateOf(true)
        private set
    var commentsError by mutableStateOf<String?>(null)
        private set
    var commentsHasMore by mutableStateOf(false)
        private set
    var loadingMoreComments by mutableStateOf(false)
        private set
    private var commentsCursor = ""

    // ---------- 刷新 ----------

    var refreshing by mutableStateOf(false)
        private set

    // ---------- 评论输入 ----------

    var draft by mutableStateOf("")
        private set
    var replyTarget by mutableStateOf<CommentDto?>(null)
        private set
    var submitting by mutableStateOf(false)
        private set

    // ---------- 写操作 ----------

    var likingPost by mutableStateOf(false)
        private set
    var favoriting by mutableStateOf(false)
        private set
    var deletingPost by mutableStateOf(false)
        private set
    var deletingCommentId by mutableStateOf<String?>(null)
        private set
    var likingCommentIds by mutableStateOf<Set<String>>(emptySet())
        private set

    /** 已加载到的主评论数（parent_id 为空）：操作栏与评论区标题共用。 */
    val commentCount: Int get() = comments.count { it.parentId.isNullOrBlank() }

    /** 输入框字数：按码点计，emoji 不会被算成 2 个字。 */
    val draftLength: Int get() = draft.codePointCount(0, draft.length)

    /** 首次进入：正文与评论并行发起，互不阻塞。 */
    fun load() {
        loadDetail()
        loadComments()
    }

    fun retryDetail() = loadDetail()

    fun retryComments() = loadComments()

    private fun loadDetail(silent: Boolean = false) {
        if (!silent) {
            detailLoading = true
            detailError = null
        }
        scope.launch { fetchDetail(silent) }
    }

    private suspend fun fetchDetail(silent: Boolean) {
        try {
            val response = repository.detail(postId)
            val fetched = response.post ?: throw ApiException(message = "帖子不存在或已删除")
            post = fetched
            liked = response.liked
            favorited = response.favorited
            detailError = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (silent) container.toast.error(error.detailMessage()) else detailError = error.detailMessage()
        } finally {
            if (!silent) detailLoading = false
        }
    }

    private fun loadComments(silent: Boolean = false) {
        if (!silent) {
            commentsLoading = true
            commentsError = null
        }
        scope.launch { fetchComments(silent) }
    }

    private suspend fun fetchComments(silent: Boolean) {
        try {
            val response = repository.comments(postId, CommentPageSize)
            comments = response.comments.distinctBy { it.id }
            commentsHasMore = response.hasMore
            commentsCursor = response.nextCursor
            commentsError = null
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            if (silent) container.toast.error(error.detailMessage()) else commentsError = error.detailMessage()
        } finally {
            if (!silent) commentsLoading = false
        }
    }

    /** 下拉刷新：详情与评论一起重拉；失败保留旧内容只 toast，不打断阅读。 */
    fun refresh() {
        if (refreshing) return
        refreshing = true
        scope.launch {
            try {
                coroutineScope {
                    launch { fetchDetail(silent = true) }
                    launch { fetchComments(silent = true) }
                }
            } finally {
                refreshing = false
            }
        }
    }

    /** 「加载更早」：把更早一页去重拼到前面，整体保持升序；has_more 由服务端控制。 */
    fun loadMoreComments() {
        if (loadingMoreComments || commentsLoading || !commentsHasMore) return
        val cursor = commentsCursor
        if (cursor.isBlank()) return
        loadingMoreComments = true
        scope.launch {
            try {
                val response = repository.comments(postId, CommentPageSize, cursor)
                val seen = comments.mapTo(HashSet()) { it.id }
                val older = response.comments.filter { seen.add(it.id) }
                comments = older + comments
                commentsHasMore = response.hasMore
                commentsCursor = response.nextCursor
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.detailMessage())
            } finally {
                loadingMoreComments = false
            }
        }
    }

    // ---------- 帖子操作 ----------

    fun toggleLike() {
        if (likingPost) return
        likingPost = true
        scope.launch {
            try {
                val (nowLiked, likes) = repository.likePost(postId)
                liked = nowLiked
                post = post?.copy(likes = likes)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.detailMessage())
            } finally {
                likingPost = false
            }
        }
    }

    fun toggleFavorite() {
        if (favoriting) return
        favoriting = true
        scope.launch {
            try {
                favorited = repository.favoritePost(postId)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.detailMessage())
            } finally {
                favoriting = false
            }
        }
    }

    fun deletePost(onDeleted: () -> Unit) {
        if (deletingPost) return
        deletingPost = true
        scope.launch {
            try {
                repository.deletePost(postId)
                container.toast.success("帖子已删除")
                onDeleted()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.detailMessage())
            } finally {
                deletingPost = false
            }
        }
    }

    // ---------- 评论操作 ----------

    fun toggleCommentLike(commentId: String) {
        if (likingCommentIds.contains(commentId)) return
        likingCommentIds = likingCommentIds + commentId
        scope.launch {
            try {
                val (nowLiked, likes) = repository.likeComment(commentId)
                comments = comments.map { comment ->
                    if (comment.id == commentId) comment.copy(likes = likes, likedByMe = nowLiked) else comment
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.detailMessage())
            } finally {
                likingCommentIds = likingCommentIds - commentId
            }
        }
    }

    /** 删除评论成功后按服务端最新口径重拉评论（父级缺失/归并规则以服务端为准）。 */
    fun deleteComment(commentId: String) {
        if (deletingCommentId != null) return
        deletingCommentId = commentId
        scope.launch {
            try {
                repository.deleteComment(commentId)
                comments = comments.filterNot { it.id == commentId }
                container.toast.success("评论已删除")
                fetchComments(silent = true)
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.detailMessage())
            } finally {
                deletingCommentId = null
            }
        }
    }

    // ---------- 输入 ----------

    fun updateDraft(value: String) {
        draft = truncateCodePoints(value, CommentMaxLength)
    }

    fun replyTo(comment: CommentDto) {
        replyTarget = comment
    }

    fun cancelReply() {
        replyTarget = null
    }

    /** 发送评论：纯文本转义后包 <p>（换行转 <br>）；发送中禁用防重。 */
    fun submitComment() {
        if (submitting) return
        val raw = draft.trim()
        if (raw.isBlank()) {
            container.toast.warning("请先输入内容")
            return
        }
        val target = replyTarget
        submitting = true
        scope.launch {
            try {
                val created = repository.createComment(postId, raw.toCommentHtml(), target?.id)
                if (comments.none { it.id == created.id }) {
                    comments = comments + created
                }
                draft = ""
                replyTarget = null
                container.toast.success(if (target != null) "回复发送成功" else "评论发送成功")
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.detailMessage())
            } finally {
                submitting = false
            }
        }
    }
}

/** 纯文本 → 评论 HTML：转义标签字符、换行转 <br>、整体包 <p>。 */
internal fun String.toCommentHtml(): String {
    val escaped = replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
        .replace("\r\n", "\n")
        .replace("\r", "\n")
    return "<p>" + escaped.split("\n").joinToString("<br>") + "</p>"
}

/** 按码点截断，避免代理对（emoji）被截成半个字符。 */
internal fun truncateCodePoints(value: String, max: Int): String {
    if (value.codePointCount(0, value.length) <= max) return value
    return value.substring(0, value.offsetByCodePoints(0, max))
}

/** 页面内统一的错误文案：ApiException 自带服务端文案，空消息兜底。 */
private fun Throwable.detailMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试"
