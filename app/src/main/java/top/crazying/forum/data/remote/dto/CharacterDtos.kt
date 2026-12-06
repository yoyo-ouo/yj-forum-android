package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class CharacterAbilityDto(
    val category: String = "",
    val detail: String = "",
)

@Serializable
data class CharacterGuildRefDto(
    val mode: String = "none",
    @SerialName("guild_id") val guildId: Long = 0,
    @SerialName("custom_name") val customName: String = "",
)

@Serializable
data class CharacterQuoteInputDto(
    val content: String = "",
)

@Serializable
data class CharacterPayloadDto(
    val name: String = "",
    val alias: String = "",
    val title: String = "",
    val gender: Int = 0,
    val age: String = "",
    val build: String = "",
    val species: String = "",
    val identity: String = "",
    @SerialName("description_html") val descriptionHtml: String = "",
    @SerialName("avatar_media_id") val avatarMediaId: String = "",
    @SerialName("image_media_ids") val imageMediaIds: List<String> = emptyList(),
    val guild: CharacterGuildRefDto = CharacterGuildRefDto(),
    val abilities: List<CharacterAbilityDto> = emptyList(),
    val quotes: List<CharacterQuoteInputDto> = emptyList(),
    @SerialName("quotes_visible") val quotesVisible: Boolean = false,
)

@Serializable
data class CharacterQuoteDto(
    val id: Long = 0,
    val content: String = "",
    @SerialName("is_active") val isActive: Boolean = true,
)

@Serializable
data class CharacterSheetDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val status: Int = 0,
    val version: Int = 1,
    val name: String = "",
    val alias: String = "",
    val title: String = "",
    val gender: Int = 0,
    val age: String = "",
    val build: String = "",
    val species: String = "",
    val identity: String = "",
    @SerialName("description_html") val descriptionHtml: String = "",
    @SerialName("avatar_media_id") val avatarMediaId: String = "",
    val avatar: String = "",
    @SerialName("guild_id") val guildId: Long? = null,
    @SerialName("guild_uuid") val guildUuid: String = "",
    @SerialName("guild_name") val guildName: String = "",
    @SerialName("guild_theme_color") val guildThemeColor: String = "",
    @SerialName("guild_custom_name") val guildCustomName: String = "",
    @SerialName("quotes_visible") val quotesVisible: Boolean = false,
    @SerialName("like_count") val likeCount: Int = 0,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val abilities: List<CharacterAbilityDto> = emptyList(),
    val images: List<String> = emptyList(),
    val quotes: List<CharacterQuoteDto> = emptyList(),
    @SerialName("owner_name") val ownerName: String = "",
    @SerialName("owner_avatar") val ownerAvatar: String = "",
    @SerialName("owner_prefix") val ownerPrefix: String = "",
    val liked: Boolean = false,
    val mine: Boolean = false,
    @SerialName("has_draft") val hasDraft: Boolean = false,
    @SerialName("draft_updated_at") val draftUpdatedAt: String? = null,
    val draft: CharacterPayloadDto? = null,
)

@Serializable
data class CharacterListResponse(
    val success: Boolean = false,
    val items: List<CharacterSheetDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    val page: Int = 1,
    @SerialName("prompt_seen") val promptSeen: Boolean? = null,
    val message: String? = null,
)

@Serializable
data class CharacterDetailResponse(
    val success: Boolean = false,
    val item: CharacterSheetDto? = null,
    val message: String? = null,
)

@Serializable
data class CharacterQuotaDto(
    val used: Int = 0,
    val max: Int = 0,
    val remaining: Int = 0,
)

@Serializable
data class CharacterQuotaResponse(
    val success: Boolean = false,
    val quota: CharacterQuotaDto? = null,
    val message: String? = null,
)

@Serializable
data class CharacterDraftResponse(
    val success: Boolean = false,
    @SerialName("saved_at") val savedAt: String? = null,
    val message: String? = null,
)

@Serializable
data class CharacterLikeResponse(
    val success: Boolean = false,
    val liked: Boolean = false,
    val likes: Int = 0,
    val message: String? = null,
)

@Serializable
data class CharacterBatchItemDto(
    val identifier: String = "",
    val line: Int = 0,
    val payload: CharacterPayloadDto = CharacterPayloadDto(),
)

@Serializable
data class CharacterBatchErrorDto(
    val line: Int = 0,
    val identifier: String = "",
    val field: String = "",
    val code: String = "",
    val message: String = "",
)

@Serializable
data class CharacterBatchPreviewResponse(
    val success: Boolean = false,
    val items: List<CharacterBatchItemDto> = emptyList(),
    val count: Int = 0,
    val quota: CharacterQuotaDto? = null,
    @SerialName("within_quota") val withinQuota: Boolean = false,
    val token: String = "",
    @SerialName("expires_at") val expiresAt: String? = null,
    @SerialName("not_before") val notBefore: String? = null,
    val code: String? = null,
    val message: String? = null,
    val errors: List<CharacterBatchErrorDto> = emptyList(),
)

@Serializable
data class CharacterBatchCreatedDto(
    val id: String = "",
    val name: String = "",
    val identifier: String = "",
)

@Serializable
data class CharacterBatchCreateResponse(
    val success: Boolean = false,
    val items: List<CharacterBatchCreatedDto> = emptyList(),
    val count: Int = 0,
    val quota: CharacterQuotaDto? = null,
    val replayed: Boolean = false,
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class CharacterBatchRequest(
    val content: String,
    val token: String? = null,
)
