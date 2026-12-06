package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class WorldParentDto(
    val id: Long = 0,
    @SerialName("sender_name") val senderName: String = "",
    @SerialName("sender_avatar") val senderAvatar: String = "",
    val content: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class WorldMessageDto(
    val id: Long = 0,
    @SerialName("sender_id") val senderId: String = "",
    @SerialName("sender_name") val senderName: String = "",
    @SerialName("sender_avatar") val senderAvatar: String = "",
    val content: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    @SerialName("parent_id") val parentId: Long? = null,
    @SerialName("guild_id") val guildId: String = "",
    @SerialName("guild_name") val guildName: String = "",
    @SerialName("is_leader") val isLeader: Boolean = false,
    @SerialName("is_admin") val isAdmin: Boolean = false,
    @SerialName("admin_id") val adminId: String = "",
    val parent: WorldParentDto? = null,
    @SerialName("created_at") val createdAt: String = "",
)

@Serializable
data class WorldListResponse(
    val success: Boolean = false,
    val items: List<WorldMessageDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    @SerialName("next_before_id") val nextBeforeId: Long = 0,
    val message: String? = null,
)

@Serializable
data class WorldSendRequest(
    @SerialName("content_html") val contentHtml: String,
    @SerialName("parent_id") val parentId: Long? = null,
)

@Serializable
data class WorldSendResponse(
    val success: Boolean = false,
    val id: Long = 0,
    val parent: WorldParentDto? = null,
    val message: String? = null,
    val code: String? = null,
)
