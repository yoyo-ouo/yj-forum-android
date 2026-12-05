package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class GuildLeaderDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val intro: String = "",
    val bio: String = "",
    val title: String = "",
)

@Serializable
data class GuildItemDto(
    val id: Long = 0,
    val uuid: String = "",
    val slug: String = "",
    val name: String = "",
    val intro: String = "",
    @SerialName("theme_color") val themeColor: String = "",
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("has_logo") val hasLogo: Boolean = false,
    @SerialName("logo_version") val logoVersion: Int = 0,
    @SerialName("logo_file_id") val logoFileId: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    val leader: GuildLeaderDto? = null,
)

@Serializable
data class GuildListResponse(
    val success: Boolean = false,
    val guilds: List<GuildItemDto> = emptyList(),
    val message: String? = null,
)

@Serializable
data class GuildCategoryDto(
    val id: Long = 0,
    @SerialName("guild_id") val guildId: Long = 0,
    val name: String = "",
    val sort: Int = 0,
)

@Serializable
data class GuildAnnouncementDto(
    val id: Long = 0,
    @SerialName("guild_id") val guildId: Long = 0,
    val content: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class GuildDetailDto(
    val id: Long = 0,
    val uuid: String = "",
    val slug: String = "",
    val name: String = "",
    val intro: String = "",
    @SerialName("theme_color") val themeColor: String = "",
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("has_logo") val hasLogo: Boolean = false,
    @SerialName("logo_version") val logoVersion: Int = 0,
    @SerialName("logo_file_id") val logoFileId: String? = null,
    @SerialName("leader_user_id") val leaderUserId: String? = null,
    @SerialName("leader_bio") val leaderBio: String = "",
    @SerialName("leader_title") val leaderTitle: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val leader: GuildLeaderDto? = null,
    val categories: List<GuildCategoryDto> = emptyList(),
    val announcements: List<GuildAnnouncementDto> = emptyList(),
)

@Serializable
data class GuildJoinRequestDto(
    val id: Long = 0,
    @SerialName("guild_id") val guildId: Long = 0,
    @SerialName("user_id") val userId: String = "",
    val status: Int = 0,
    val reason: String = "",
    @SerialName("handled_note") val handledNote: String = "",
    @SerialName("handled_at") val handledAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class GuildBriefDto(
    val id: Long = 0,
    val slug: String = "",
    val name: String = "",
    @SerialName("theme_color") val themeColor: String = "",
)

@Serializable
data class PendingJoinApplicationDto(
    val request: GuildJoinRequestDto? = null,
    val guild: GuildBriefDto? = null,
)

@Serializable
data class GuildMyStateDto(
    @SerialName("is_member") val isMember: Boolean = false,
    @SerialName("is_leader") val isLeader: Boolean = false,
    @SerialName("has_pending_request") val hasPendingRequest: Boolean = false,
    @SerialName("request_id") val requestId: Long = 0,
    @SerialName("current_guild") val currentGuild: GuildMembershipDto? = null,
    @SerialName("latest_request") val latestRequest: GuildJoinRequestDto? = null,
    @SerialName("pending_elsewhere") val pendingElsewhere: PendingJoinApplicationDto? = null,
)

@Serializable
data class GuildDetailResponse(
    val success: Boolean = false,
    val guild: GuildDetailDto? = null,
    @SerialName("my_state") val myState: GuildMyStateDto? = null,
    val message: String? = null,
)

@Serializable
data class MyJoinRequestData(
    val request: GuildJoinRequestDto? = null,
    val guild: GuildBriefDto? = null,
)

@Serializable
data class MyJoinRequestResponse(
    val success: Boolean = false,
    val data: MyJoinRequestData? = null,
    val message: String? = null,
)

@Serializable
data class JoinRequestBody(val reason: String = "")

@Serializable
data class JoinResponse(
    val success: Boolean = false,
    val code: String? = null,
    @SerialName("request_id") val requestId: Long = 0,
    val message: String = "",
    val guild: GuildBriefDto? = null,
)

@Serializable
data class GuildPostsResponse(
    val success: Boolean = false,
    val posts: List<PostItemDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    val message: String? = null,
)

@Serializable
data class GuildRandomPostsResponse(
    val success: Boolean = false,
    val posts: List<PostItemDto> = emptyList(),
    val guild: GuildBriefDto? = null,
    val message: String? = null,
)

@Serializable
data class ReleaseDto(
    val version: String = "",
    val channel: String = "",
    val date: String = "",
    val size: Long = 0,
    val url: String = "",
    val filename: String = "",
    val sha256: String = "",
    val notes: List<String> = emptyList(),
    @SerialName("notes_markdown") val notesMarkdown: String = "",
    val mandatory: Boolean = false,
    val platform: String = "",
)

@Serializable
data class CheckResponse(
    val success: Boolean = false,
    val available: Boolean = false,
    val mandatory: Boolean = false,
    val current: String = "",
    val latest: String = "",
    @SerialName("min_version") val minVersion: String = "",
    val release: ReleaseDto? = null,
    @SerialName("download_url") val downloadUrl: String = "",
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class ReleasesResponse(
    val success: Boolean = false,
    val items: List<ReleaseDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class HealthResponse(
    val ok: Boolean = false,
    val service: String = "",
    val db: String? = null,
    val s3: String? = null,
)
