package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CreatePostRequest(
    val title: String,
    val content: String,
    val category: String,
    @SerialName("guild_uuid") val guildUuid: String? = null,
    @SerialName("published_at") val publishedAt: String? = null,
)

@Serializable
data class CreatePostResponse(
    val success: Boolean = false,
    val id: String = "",
    val message: String? = null,
    val code: String? = null,
)

@Serializable
data class PostDraftItemDto(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val category: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("guild_id") val guildId: Long? = null,
    @SerialName("guild_uuid") val guildUuid: String = "",
    @SerialName("guild_name") val guildName: String = "",
    @SerialName("guild_theme_color") val guildThemeColor: String = "",
)

@Serializable
data class PostDraftDto(
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val category: String = "",
    val content: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    @SerialName("publish_token") val publishToken: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("scheduled_at") val scheduledAt: String? = null,
    @SerialName("guild_id") val guildId: Long? = null,
    @SerialName("guild_uuid") val guildUuid: String = "",
    @SerialName("guild_name") val guildName: String = "",
    @SerialName("guild_theme_color") val guildThemeColor: String = "",
)

@Serializable
data class DraftListResponse(
    val success: Boolean = false,
    val drafts: List<PostDraftItemDto> = emptyList(),
    val message: String? = null,
)

@Serializable
data class DraftResponse(
    val success: Boolean = false,
    val draft: PostDraftDto? = null,
    val message: String? = null,
)

@Serializable
data class SaveDraftRequest(
    val title: String = "",
    val content: String = "",
    val category: String = "",
    @SerialName("guild_uuid") val guildUuid: String = "",
    @SerialName("scheduled_at") val scheduledAt: String = "",
    @SerialName("publish_token") val publishToken: String = "",
)

@Serializable
data class DraftSaveResponse(
    val success: Boolean = false,
    @SerialName("saved_at") val savedAt: String? = null,
    val message: String? = null,
)

@Serializable
data class DraftCreateResponse(
    val success: Boolean = false,
    val id: String = "",
    val message: String? = null,
)

@Serializable
data class PublishDraftResponse(
    val success: Boolean = false,
    val id: String = "",
    val message: String? = null,
)
