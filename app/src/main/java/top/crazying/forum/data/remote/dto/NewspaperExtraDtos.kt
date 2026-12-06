package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NewspaperSubmissionIssueDto(
    val id: Long = 0,
    @SerialName("issue_no") val issueNo: Int = 0,
    val title: String = "",
    val status: Int = 0,
    @SerialName("published_at") val publishedAt: String? = null,
)

@Serializable
data class NewspaperSubmissionDto(
    val id: Long = 0,
    @SerialName("user_id") val userId: String = "",
    val title: String = "",
    val category: String = "",
    val status: Int = 0,
    @SerialName("content_html") val contentHtml: String = "",
    @SerialName("review_note") val reviewNote: String = "",
    @SerialName("reviewed_at") val reviewedAt: String? = null,
    @SerialName("created_at") val createdAt: String? = null,
    @SerialName("updated_at") val updatedAt: String? = null,
    val issue: NewspaperSubmissionIssueDto? = null,
)

@Serializable
data class NewspaperSubmissionListResponse(
    val success: Boolean = false,
    val items: List<NewspaperSubmissionDto> = emptyList(),
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 12,
    @SerialName("has_more") val hasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class NewspaperSubmissionDetailResponse(
    val success: Boolean = false,
    val submission: NewspaperSubmissionDto? = null,
    val message: String? = null,
)

@Serializable
data class CreateSubmissionRequest(
    val title: String,
    val category: String,
    @SerialName("content_html") val contentHtml: String,
    @SerialName("client_token") val clientToken: String = "",
    val grant: String? = null,
    val altcha: String? = null,
)

@Serializable
data class CreateSubmissionResponse(
    val success: Boolean = false,
    val id: Long = 0,
    val created: Boolean = false,
    val message: String? = null,
    val code: String? = null,
)

@Serializable
data class MediaUploadResponse(
    val success: Boolean = false,
    val id: String = "",
    val url: String = "",
    val message: String? = null,
)
