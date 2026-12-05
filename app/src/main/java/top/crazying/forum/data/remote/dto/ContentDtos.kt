package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PostItemDto(
    val id: String = "",
    @SerialName("user_id") val userId: String = "",
    val title: String = "",
    val summary: String = "",
    val category: String = "",
    val likes: Int = 0,
    val views: Int = 0,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("published_at") val publishedAt: String = "",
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
data class RandomPostsResponse(
    val success: Boolean = false,
    val scope: String = "",
    val posts: List<PostItemDto> = emptyList(),
    val message: String? = null,
)

@Serializable
data class PostsPageResponse(
    val success: Boolean = false,
    val posts: List<PostItemDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    val message: String? = null,
)

@Serializable
data class ReportRequest(val reason: String, val detail: String = "")

@Serializable
data class NewspaperIssueItemDto(
    val id: Long = 0,
    @SerialName("issue_id") val issueId: Long = 0,
    @SerialName("submission_id") val submissionId: Long? = null,
    @SerialName("author_id") val authorId: String = "",
    @SerialName("author_name") val authorName: String = "",
    @SerialName("author_avatar") val authorAvatar: String = "",
    val title: String = "",
    val category: String = "",
    @SerialName("content_html") val contentHtml: String = "",
    @SerialName("sort_order") val sortOrder: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
)

@Serializable
data class NewspaperIssueDto(
    val id: Long = 0,
    @SerialName("issue_no") val issueNo: Int = 0,
    val title: String = "",
    val summary: String = "",
    @SerialName("cover_media_id") val coverMediaId: String? = null,
    @SerialName("editor_name") val editorName: String = "",
    val status: Int = 0,
    @SerialName("published_at") val publishedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("item_count") val itemCount: Int = 0,
    val items: List<NewspaperIssueItemDto> = emptyList(),
)

@Serializable
data class NewspaperListResponse(
    val success: Boolean = false,
    val items: List<NewspaperIssueDto> = emptyList(),
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 12,
    @SerialName("has_more") val hasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class NewspaperDetailResponse(
    val success: Boolean = false,
    val issue: NewspaperIssueDto? = null,
    val message: String? = null,
)

@Serializable
data class ArticleAuthorDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
)

@Serializable
data class ArticleParticipantDto(
    @SerialName("user_id") val userId: String = "",
    @SerialName("user_name") val userName: String = "",
    val avatar: String = "",
)

@Serializable
data class FeedItemDto(
    val type: String = "",
    val id: String = "",
    val title: String = "",
    val summary: String = "",
    val category: String = "",
    val likes: Int = 0,
    val views: Int = 0,
    @SerialName("comment_count") val commentCount: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    @SerialName("user_id") val userId: String = "",
    @SerialName("user_name") val userName: String = "",
    @SerialName("user_avatar") val userAvatar: String = "",
    @SerialName("user_guild_name") val userGuildName: String = "",
    @SerialName("user_guild_theme_color") val userGuildThemeColor: String = "",
    @SerialName("user_is_leader") val userIsLeader: Boolean = false,
    @SerialName("guild_id") val guildId: Long? = null,
    @SerialName("guild_name") val guildName: String? = null,
    @SerialName("guild_theme_color") val guildThemeColor: String? = null,
    val author: ArticleAuthorDto? = null,
    @SerialName("participants_count") val participantsCount: Int = 0,
)

@Serializable
data class ArticleListResponse(
    val success: Boolean = false,
    val items: List<FeedItemDto> = emptyList(),
    @SerialName("has_more") val hasMore: Boolean = false,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 12,
    val message: String? = null,
)

@Serializable
data class EmbedUserDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val prefix: String = "",
    val intro: String = "",
    val guild: GuildBriefDto? = null,
)

@Serializable
data class EmbedPostDto(
    val id: String = "",
    val title: String = "",
    @SerialName("user_id") val userId: String = "",
    @SerialName("user_name") val userName: String = "",
    @SerialName("user_avatar") val userAvatar: String = "",
    val category: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("guild_name") val guildName: String = "",
)

@Serializable
data class EmbedArticleDto(
    val id: String = "",
    val title: String = "",
    @SerialName("author_id") val authorId: String = "",
    @SerialName("author_name") val authorName: String = "",
    @SerialName("author_avatar") val authorAvatar: String = "",
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("guild_name") val guildName: String = "",
)

@Serializable
data class EmbedCharacterDto(
    val id: String = "",
    val name: String = "",
    val title: String = "",
    val alias: String = "",
    val avatar: String = "",
    @SerialName("owner_id") val ownerId: String = "",
    @SerialName("owner_name") val ownerName: String = "",
    @SerialName("owner_avatar") val ownerAvatar: String = "",
    val abilities: List<String> = emptyList(),
    @SerialName("like_count") val likeCount: Int = 0,
)

@Serializable
data class EmbedResponse(
    val success: Boolean = false,
    val users: List<EmbedUserDto> = emptyList(),
    val posts: List<EmbedPostDto> = emptyList(),
    val articles: List<EmbedArticleDto> = emptyList(),
    val characters: List<EmbedCharacterDto> = emptyList(),
    val message: String? = null,
)
