package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

// ---- Rankings ----

@Serializable
data class RankingPostDto(
    val id: String = "",
    val title: String = "",
    val views: Int = 0,
    val likes: Int = 0,
    @SerialName("user_name") val userName: String = "",
    @SerialName("guild_name") val guildName: String = "",
)

@Serializable
data class RankingGuildDto(
    val id: Long = 0,
    val slug: String = "",
    val name: String = "",
    @SerialName("theme_color") val themeColor: String = "",
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("logo_file_id") val logoFileId: String = "",
    @SerialName("has_logo") val hasLogo: Boolean = false,
)

@Serializable
data class RankingUserDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val views: Long = 0,
    @SerialName("post_count") val postCount: Int = 0,
)

@Serializable
data class RankingIssueDto(
    val id: Long = 0,
    @SerialName("issue_no") val issueNo: Int = 0,
    val title: String = "",
    @SerialName("item_count") val itemCount: Int = 0,
    @SerialName("published_at") val publishedAt: String? = null,
)

@Serializable
data class RankingsDto(
    val posts: List<RankingPostDto> = emptyList(),
    val guilds: List<RankingGuildDto> = emptyList(),
    val users: List<RankingUserDto> = emptyList(),
    val issues: List<RankingIssueDto> = emptyList(),
)

@Serializable
data class RankingsResponse(
    val success: Boolean = false,
    val data: RankingsDto? = null,
    val message: String? = null,
)

// ---- Guides ----

@Serializable
data class GuideNodeItemDto(
    val id: String = "",
    @SerialName("parent_id") val parentId: String? = null,
    val title: String = "",
    val kind: String = "",
    val sort: Int = 0,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class GuideNodeDto(
    val id: String = "",
    @SerialName("parent_id") val parentId: String? = null,
    val title: String = "",
    val kind: String = "",
    val sort: Int = 0,
    val content: String = "",
    @SerialName("content_format") val contentFormat: String = "html",
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class GuidesDataDto(
    val nodes: List<GuideNodeItemDto> = emptyList(),
)

@Serializable
data class GuidesResponse(
    val success: Boolean = false,
    val data: GuidesDataDto? = null,
    val message: String? = null,
)

@Serializable
data class GuideDetailDataDto(
    val node: GuideNodeDto? = null,
)

@Serializable
data class GuideDetailResponse(
    val success: Boolean = false,
    val data: GuideDetailDataDto? = null,
    val message: String? = null,
)

// ---- Changelog ----

@Serializable
data class ChangelogDto(
    val id: Long = 0,
    val version: String = "",
    val title: String = "",
    @SerialName("content_html") val contentHtml: String = "",
    @SerialName("published_at") val publishedAt: String? = null,
)

@Serializable
data class ChangelogListResponse(
    val success: Boolean = false,
    val items: List<ChangelogDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    val message: String? = null,
)

@Serializable
data class ChangelogDetailResponse(
    val success: Boolean = false,
    val item: ChangelogDto? = null,
    val message: String? = null,
)

// ---- Bug reports ----

@Serializable
data class BugReportItemDto(
    val id: Long = 0,
    val title: String = "",
    val detail: String = "",
    val status: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class BugReportDto(
    val id: Long = 0,
    val title: String = "",
    val detail: String = "",
    val steps: String = "",
    val status: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class BugReportLogDto(
    @SerialName("from_status") val fromStatus: Int? = null,
    @SerialName("to_status") val toStatus: Int = 0,
    val note: String = "",
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class BugReportListDataDto(
    val items: List<BugReportItemDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 10,
    @SerialName("has_more") val hasMore: Boolean = false,
)

@Serializable
data class BugReportListResponse(
    val success: Boolean = false,
    val data: BugReportListDataDto? = null,
    val message: String? = null,
)

@Serializable
data class BugReportStatDto(
    val status: Int = 0,
    val count: Int = 0,
)

@Serializable
data class BugReportStatsDataDto(
    val stats: List<BugReportStatDto> = emptyList(),
)

@Serializable
data class BugReportStatsResponse(
    val success: Boolean = false,
    val data: BugReportStatsDataDto? = null,
    val message: String? = null,
)

@Serializable
data class BugReportDetailDataDto(
    val report: BugReportDto? = null,
    val logs: List<BugReportLogDto> = emptyList(),
)

@Serializable
data class BugReportDetailResponse(
    val success: Boolean = false,
    val data: BugReportDetailDataDto? = null,
    val message: String? = null,
)

@Serializable
data class ReportBugRequest(
    val title: String,
    val detail: String,
    val steps: String = "",
    val contact: String = "",
    @SerialName("page_url") val pageUrl: String = "",
    val grant: String? = null,
    val altcha: String? = null,
)

// ---- Site config ----

@Serializable
data class SiteThemeDto(
    val mode: String = "auto",
    val start: String = "",
    val end: String = "",
)

@Serializable
data class SiteDailyQuoteConfigDto(
    val enabled: Boolean = false,
    val provider: String = "",
)

@Serializable
data class SiteAnnouncementDto(
    val enabled: Boolean = false,
    val text: String = "",
    val version: Int = 0,
    @SerialName("updated_at") val updatedAt: String = "",
)

@Serializable
data class SiteConfigDataDto(
    val theme: SiteThemeDto? = null,
    @SerialName("daily_quote") val dailyQuote: SiteDailyQuoteConfigDto? = null,
    val announcement: SiteAnnouncementDto? = null,
    @SerialName("newspaper_categories") val newspaperCategories: List<String> = emptyList(),
)

@Serializable
data class SiteConfigResponse(
    val success: Boolean = false,
    val data: SiteConfigDataDto? = null,
    val message: String? = null,
)

@Serializable
data class DailyQuoteResponse(
    val success: Boolean = false,
    val text: String = "",
    val source: String = "",
    val message: String? = null,
)
