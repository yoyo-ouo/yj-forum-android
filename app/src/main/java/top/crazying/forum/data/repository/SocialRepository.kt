package top.crazying.forum.data.repository

import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.FollowListResponse
import top.crazying.forum.data.remote.dto.SearchHotResponse
import top.crazying.forum.data.remote.dto.SearchResponse
import top.crazying.forum.data.remote.dto.SearchSuggestResponse
import top.crazying.forum.data.remote.dto.UserCommentsResponse
import top.crazying.forum.data.remote.dto.UserFavoritesResponse
import top.crazying.forum.data.remote.dto.UserPostsResponse

class SocialRepository(private val api: ForumApi) {

    suspend fun userPosts(id: String, page: Int = 1): UserPostsResponse {
        val response = apiCall { api.userPosts(id, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun userComments(id: String, page: Int = 1): UserCommentsResponse {
        val response = apiCall { api.userCommentList(id, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun userFavorites(id: String, page: Int = 1): UserFavoritesResponse {
        val response = apiCall { api.userFavorites(id, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun following(id: String, page: Int = 1): FollowListResponse {
        val response = apiCall { api.userFollowing(id, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun followers(id: String, page: Int = 1): FollowListResponse {
        val response = apiCall { api.userFollowers(id, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun mutual(id: String, page: Int = 1): FollowListResponse {
        val response = apiCall { api.userMutual(id, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun toggleFollow(id: String): Boolean {
        val response = apiCall { api.toggleFollow(id) }
        requireSuccess(response.success, response.message)
        return response.following
    }



    suspend fun search(keyword: String, type: String = "both", page: Int = 1): SearchResponse {
        val response = apiCall { api.search(keyword, type, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun hotSearches(): SearchHotResponse {
        val response = apiCall { api.searchHot() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun suggest(keyword: String): SearchSuggestResponse {
        val response = apiCall { api.searchSuggest(keyword) }
        requireSuccess(response.success, response.message)
        return response
    }
}
