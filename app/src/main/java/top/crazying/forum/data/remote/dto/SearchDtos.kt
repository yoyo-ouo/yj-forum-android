package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class SearchKeywordDto(
    val keyword: String = "",
    val count: Int = 0,
)

@Serializable
data class SearchResponse(
    val success: Boolean = false,
    val keyword: String = "",
    val page: Int = 1,
    @SerialName("page_size") val pageSize: Int = 20,
    val posts: List<PostItemDto> = emptyList(),
    @SerialName("posts_total") val postsTotal: Int = 0,
    @SerialName("posts_has_more") val postsHasMore: Boolean = false,
    val users: List<UserBriefDto> = emptyList(),
    @SerialName("users_total") val usersTotal: Int = 0,
    @SerialName("users_has_more") val usersHasMore: Boolean = false,
    val message: String? = null,
)

@Serializable
data class SearchHotResponse(
    val success: Boolean = false,
    val mode: String = "hot",
    val items: List<SearchKeywordDto> = emptyList(),
    val message: String? = null,
)

@Serializable
data class SearchSuggestResponse(
    val success: Boolean = false,
    val items: List<SearchKeywordDto> = emptyList(),
    val message: String? = null,
)
