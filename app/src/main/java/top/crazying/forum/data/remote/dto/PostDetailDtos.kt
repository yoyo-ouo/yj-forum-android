package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Full post payload returned by GET /posts/:id. */
@Serializable
data class PostDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val title: String = "",
    val content: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    val summary: String = "",
    val category: String = "",
    val likes: Int = 0,
    val views: Int = 0,
    val status: Int = 1,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("user_name") val userName: String = "",
    @SerialName("user_avatar") val userAvatar: String = "",
    @SerialName("user_guild_name") val userGuildName: String = "",
    @SerialName("user_guild_theme_color") val userGuildThemeColor: String = "",
    @SerialName("user_is_leader") val userIsLeader: Boolean = false,
    @SerialName("guild_id") val guildId: Long? = null,
    @SerialName("guild_name") val guildName: String? = null,
    @SerialName("guild_theme_color") val guildThemeColor: String? = null,
)

@Serializable
data class CommentDto(
    val id: String = "",
    @SerialName("post_id") val postId: String = "",
    @SerialName("user_id") val userId: String = "",
    val content: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    @SerialName("parent_id") val parentId: String? = null,
    val likes: Int = 0,
    val status: Int = 1,
    @SerialName("liked_by_me") val likedByMe: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("user_name") val userName: String = "",
    @SerialName("user_avatar") val userAvatar: String = "",
    @SerialName("user_guild_name") val userGuildName: String = "",
    @SerialName("user_guild_theme_color") val userGuildThemeColor: String = "",
    @SerialName("user_is_leader") val userIsLeader: Boolean = false,
)

/** Comment plus its post context (GET /users/:id/comments). */
@Serializable
data class ReplyItemDto(
    val id: String = "",
    @SerialName("post_id") val postId: String = "",
    @SerialName("user_id") val userId: String = "",
    val content: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    @SerialName("parent_id") val parentId: String? = null,
    val likes: Int = 0,
    val status: Int = 1,
    @SerialName("liked_by_me") val likedByMe: Boolean = false,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("user_name") val userName: String = "",
    @SerialName("user_avatar") val userAvatar: String = "",
    @SerialName("user_guild_name") val userGuildName: String = "",
    @SerialName("user_guild_theme_color") val userGuildThemeColor: String = "",
    @SerialName("user_is_leader") val userIsLeader: Boolean = false,
    @SerialName("post_title") val postTitle: String = "",
)

@Serializable
data class PostDetailResponse(
    val success: Boolean = false,
    val post: PostDto? = null,
    val comments: List<CommentDto> = emptyList(),
    val liked: Boolean = false,
    val favorited: Boolean = false,
    val message: String? = null,
)

@Serializable
data class CommentsResponse(
    val success: Boolean = false,
    val comments: List<CommentDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_cursor") val nextCursor: String = "",
    val message: String? = null,
)

@Serializable
data class CreateCommentRequest(
    val content: String,
    @SerialName("parent_id") val parentId: String? = null,
    @SerialName("content_format") val contentFormat: String = "html",
    val grant: String? = null,
    val altcha: String? = null,
)

@Serializable
data class CommentMutationResponse(
    val success: Boolean = false,
    val comment: CommentDto? = null,
    val message: String? = null,
    val code: String? = null,
)

@Serializable
data class LikeResponse(
    val success: Boolean = false,
    val liked: Boolean = false,
    val likes: Int = 0,
    val message: String? = null,
)

@Serializable
data class FavoriteResponse(
    val success: Boolean = false,
    val favorited: Boolean = false,
    val message: String? = null,
)
