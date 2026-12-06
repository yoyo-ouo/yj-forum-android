package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class MessageActorDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
)

@Serializable
data class LikeMessageDto(
    val id: String = "",
    val actor: MessageActorDto? = null,
    @SerialName("target_type") val targetType: String = "",
    @SerialName("target_id") val targetId: String = "",
    @SerialName("post_id") val postId: String = "",
    @SerialName("post_title") val postTitle: String = "",
    @SerialName("comment_id") val commentId: String = "",
    @SerialName("comment_excerpt") val commentExcerpt: String = "",
    @SerialName("target_title") val targetTitle: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class CommentMessageDto(
    val id: String = "",
    val actor: MessageActorDto? = null,
    @SerialName("comment_id") val commentId: String = "",
    @SerialName("post_id") val postId: String = "",
    @SerialName("post_title") val postTitle: String = "",
    val excerpt: String = "",
    @SerialName("parent_id") val parentId: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class MentionMessageDto(
    val id: Long = 0,
    @SerialName("actor_id") val actorId: String = "",
    @SerialName("actor_name") val actorName: String = "",
    @SerialName("actor_avatar") val actorAvatar: String = "",
    val kind: String = "comment",
    @SerialName("target_type") val targetType: String = "",
    @SerialName("target_id") val targetId: String = "",
    @SerialName("post_id") val postId: String = "",
    @SerialName("post_title") val postTitle: String = "",
    @SerialName("comment_id") val commentId: String = "",
    @SerialName("world_message_id") val worldMessageId: String = "",
    val excerpt: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class SystemMessageDto(
    val id: Long = 0,
    val type: String = "",
    val title: String = "",
    @SerialName("body_html") val bodyHtml: String = "",
    val link: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class MessageSummaryResponse(
    val success: Boolean = false,
    val likes: Int = 0,
    val comments: Int = 0,
    val mentions: Int = 0,
    val system: Int = 0,
    val chat: Int = 0,
    val message: String? = null,
)

@Serializable
data class MessagesPageResponse(
    val success: Boolean = false,
    val items: List<LikeMessageDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_cursor") val nextCursor: String = "",
    val message: String? = null,
)

@Serializable
data class CommentsMessagesResponse(
    val success: Boolean = false,
    val items: List<CommentMessageDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_cursor") val nextCursor: String = "",
    val message: String? = null,
)

@Serializable
data class MentionsMessagesResponse(
    val success: Boolean = false,
    val items: List<MentionMessageDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_cursor") val nextCursor: String = "",
    val message: String? = null,
)

@Serializable
data class SystemMessagesResponse(
    val success: Boolean = false,
    val items: List<SystemMessageDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_cursor") val nextCursor: String = "",
    val message: String? = null,
)

@Serializable
data class AllMessagesResponse(
    val success: Boolean = false,
    val likes: MessagesPageResponse? = null,
    val comments: CommentsMessagesResponse? = null,
    val mentions: MentionsMessagesResponse? = null,
    val system: SystemMessagesResponse? = null,
    val message: String? = null,
)

@Serializable
data class ChatMessageDto(
    val id: Long = 0,
    @SerialName("sender_type") val senderType: String = "user",
    @SerialName("sender_name") val senderName: String = "",
    @SerialName("sender_avatar") val senderAvatar: String = "",
    @SerialName("admin_id") val adminId: String = "",
    @SerialName("content_html") val contentHtml: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class ChatListResponse(
    val success: Boolean = false,
    val items: List<ChatMessageDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_cursor") val nextCursor: String = "",
    val message: String? = null,
)

@Serializable
data class SendChatRequest(
    @SerialName("content_html") val contentHtml: String,
)

@Serializable
data class SendChatResponse(
    val success: Boolean = false,
    val id: Long = 0,
    val message: String? = null,
)

@Serializable
data class ChatReadRequest(
    @SerialName("last_message_id") val lastMessageId: Long = 0,
)

@Serializable
data class MarkReadRequest(
    val category: String,
    @SerialName("last_read_at") val lastReadAt: String = "",
)
