package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GuildMemberDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val prefix: String = "",
    val intro: String = "",
    @SerialName("is_leader") val isLeader: Boolean = false,
    @SerialName("joined_at") val joinedAt: String? = null,
    val kind: String = "member",
    @SerialName("character_id") val characterId: String = "",
    @SerialName("character_name") val characterName: String = "",
    @SerialName("character_title") val characterTitle: String = "",
)

@Serializable
data class GuildMembersResponse(
    val success: Boolean = false,
    val members: List<GuildMemberDto> = emptyList(),
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 24,
    @SerialName("has_more") val hasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class GuildIntroSummaryDto(
    val uuid: String = "",
    val slug: String = "",
    val name: String = "",
    val intro: String = "",
    @SerialName("theme_color") val themeColor: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("category_count") val categoryCount: Int = 0,
    @SerialName("cover_file_id") val coverFileId: String = "",
)

@Serializable
data class GuildIntroResponse(
    val success: Boolean = false,
    val guild: GuildIntroSummaryDto? = null,
    val content: String = "",
    val message: String? = null,
)

@Serializable
data class GuildSummaryDto(
    val uuid: String = "",
    val slug: String = "",
    val name: String = "",
    @SerialName("theme_color") val themeColor: String = "",
)

@Serializable
data class GuildLeaderResponse(
    val success: Boolean = false,
    val guild: GuildSummaryDto? = null,
    val leader: GuildLeaderInfoDto? = null,
    @SerialName("leader_bio") val leaderBio: String = "",
    val content: String = "",
    val message: String? = null,
)

@Serializable
data class GuildLeaderInfoDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val intro: String = "",
    val bio: String = "",
    val title: String = "",
)

@Serializable
data class ArticleDto(
    val id: String = "",
    @SerialName("guild_id") val guildId: Long = 0,
    val title: String = "",
    val summary: String = "",
    val content: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    @SerialName("author_user_id") val authorUserId: String? = null,
    val views: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val author: ArticleAuthorDto? = null,
    val participants: List<ArticleParticipantDto> = emptyList(),
    @SerialName("guild_slug") val guildSlug: String = "",
    @SerialName("guild_name") val guildName: String = "",
    @SerialName("guild_theme_color") val guildThemeColor: String = "",
)

@Serializable
data class ArticleDetailResponse(
    val success: Boolean = false,
    val article: ArticleDto? = null,
    val message: String? = null,
)

@Serializable
data class ArticleSearchItemDto(
    val id: String = "",
    val title: String = "",
    @SerialName("guild_name") val guildName: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class ArticleSearchResponse(
    val success: Boolean = false,
    val articles: List<ArticleSearchItemDto> = emptyList(),
    val total: Int = 0,
    @SerialName("has_more") val hasMore: Boolean = false,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 10,
    val message: String? = null,
)
