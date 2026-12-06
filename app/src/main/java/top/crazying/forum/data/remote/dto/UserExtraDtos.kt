package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Compact user entry used by follow lists and search results. */
@Serializable
data class UserBriefDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val prefix: String = "",
    val intro: String = "",
    @SerialName("is_self") val isSelf: Boolean = false,
    @SerialName("is_following") val isFollowing: Boolean = false,
    @SerialName("is_mutual") val isMutual: Boolean = false,
)

@Serializable
data class UserPostsResponse(
    val success: Boolean = false,
    val posts: List<PostItemDto> = emptyList(),
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    @SerialName("has_more") val hasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class UserCommentsResponse(
    val success: Boolean = false,
    val comments: List<ReplyItemDto> = emptyList(),
    val total: Int = 0,
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    @SerialName("has_more") val hasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class UserFavoritesResponse(
    val success: Boolean = false,
    val posts: List<PostItemDto> = emptyList(),
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    @SerialName("has_more") val hasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class FollowListResponse(
    val success: Boolean = false,
    val users: List<UserBriefDto> = emptyList(),
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    @SerialName("has_more") val hasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class ToggleFollowResponse(
    val success: Boolean = false,
    val following: Boolean = false,
    val message: String? = null,
)

@Serializable
data class EmailCodeConfirmRequest(
    val code: String,
)

@Serializable
data class EmailChangeNewRequest(
    @SerialName("newEmail") val newEmail: String,
)

@Serializable
data class DeleteAccountRequest(
    val mode: String,
    val password: String,
    @SerialName("confirmName") val confirmName: String,
)
