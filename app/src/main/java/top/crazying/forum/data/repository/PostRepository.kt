package top.crazying.forum.data.repository

import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.net.ZeroPowCaptcha
import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.CommentDto
import top.crazying.forum.data.remote.dto.CommentsResponse
import top.crazying.forum.data.remote.dto.CreateCommentRequest
import top.crazying.forum.data.remote.dto.CreatePostRequest
import top.crazying.forum.data.remote.dto.CreatePostResponse
import top.crazying.forum.data.remote.dto.DraftListResponse
import top.crazying.forum.data.remote.dto.DraftResponse
import top.crazying.forum.data.remote.dto.PostDetailResponse
import top.crazying.forum.data.remote.dto.PostsPageResponse
import top.crazying.forum.data.remote.dto.SaveDraftRequest

class PostRepository(
    private val api: ForumApi,
    private val captcha: ZeroPowCaptcha,
) {

    suspend fun list(page: Int = 1, pageSize: Int = 20, category: String? = null): PostsPageResponse {
        val response = apiCall { api.postList(page, pageSize, category?.takeIf { it.isNotBlank() }) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun detail(id: String): PostDetailResponse {
        val response = apiCall { api.postDetail(id, includeComments = 0) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun comments(id: String, limit: Int = 50, beforeId: String? = null): CommentsResponse {
        val response = apiCall { api.postComments(id, limit, beforeId) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun createPost(
        title: String,
        contentHtml: String,
        category: String,
        guildUuid: String? = null,
        publishedAt: String? = null,
    ): CreatePostResponse {
        val response = apiCall {
            api.createPost(
                CreatePostRequest(
                    title = title,
                    content = contentHtml,
                    category = category,
                    guildUuid = guildUuid?.takeIf { it.isNotBlank() },
                    publishedAt = publishedAt?.takeIf { it.isNotBlank() },
                ),
            )
        }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun likePost(id: String): Pair<Boolean, Int> {
        val response = apiCall { api.likePost(id) }
        requireSuccess(response.success, response.message)
        return response.liked to response.likes
    }

    suspend fun favoritePost(id: String): Boolean {
        val response = apiCall { api.favoritePost(id) }
        requireSuccess(response.success, response.message)
        return response.favorited
    }

    suspend fun deletePost(id: String) {
        val response = apiCall { api.deletePost(id) }
        requireSuccess(response.success, response.message)
    }

    suspend fun createComment(postId: String, contentHtml: String, parentId: String? = null): CommentDto {
        suspend fun build(grant: String?) = apiCall {
            api.createComment(
                postId,
                CreateCommentRequest(
                    content = contentHtml,
                    parentId = parentId?.takeIf { it.isNotBlank() },
                    contentFormat = "html",
                    grant = grant,
                ),
            )
        }

        var grant = captcha.grantOrNull()
        var response = try {
            build(grant)
        } catch (error: ApiException) {
            if (!isCaptchaFailure(error)) throw error
            captcha.invalidate()
            grant = captcha.grantOrNull()
            if (grant == null) {
                throw ApiException(message = captcha.lastFailure ?: "人机验证暂不可用，请稍后再试")
            }
            try {
                build(grant)
            } catch (retryError: ApiException) {
                if (isCaptchaFailure(retryError)) captcha.invalidate()
                throw retryError
            }
        }
        if (!response.success) {
            val message = response.message.orEmpty()
            if (message.contains("人机验证") || message == "CAPTCHA_REQUIRED") captcha.invalidate()
            throw ApiException(
                httpStatus = 400,
                code = response.code,
                message = message.ifBlank { "评论失败，请稍后重试" },
            )
        }
        return response.comment ?: throw ApiException(message = "评论结果为空")
    }

    private fun isCaptchaFailure(error: ApiException): Boolean =
        error.isCaptchaRequired || error.message.contains("人机验证")

    suspend fun likeComment(commentId: String): Pair<Boolean, Int> {
        val response = apiCall { api.likeComment(commentId) }
        requireSuccess(response.success, response.message)
        return response.liked to response.likes
    }

    suspend fun deleteComment(commentId: String) {
        val response = apiCall { api.deleteComment(commentId) }
        requireSuccess(response.success, response.message)
    }

    suspend fun drafts(): DraftListResponse {
        val response = apiCall { api.draftList() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun createDraft(): String {
        val response = apiCall { api.createDraft() }
        requireSuccess(response.success, response.message)
        return response.id
    }

    suspend fun draft(id: String): DraftResponse {
        val response = apiCall { api.draftDetail(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun saveDraft(id: String, request: SaveDraftRequest): String {
        val response = apiCall { api.saveDraft(id, request) }
        requireSuccess(response.success, response.message)
        return response.savedAt.orEmpty()
    }

    suspend fun publishDraft(id: String, request: SaveDraftRequest): String {
        val response = apiCall { api.publishDraft(id, request) }
        requireSuccess(response.success, response.message)
        return response.id
    }

    suspend fun deleteDraft(id: String) {
        val response = apiCall { api.deleteDraft(id) }
        requireSuccess(response.success, response.message)
    }
}
