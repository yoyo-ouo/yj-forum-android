package top.crazying.forum.data.repository

import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.ArticleDetailResponse
import top.crazying.forum.data.remote.dto.ArticleListResponse
import top.crazying.forum.data.remote.dto.ArticleSearchResponse
import top.crazying.forum.data.remote.dto.GuildIntroResponse
import top.crazying.forum.data.remote.dto.GuildLeaderResponse
import top.crazying.forum.data.remote.dto.GuildMembersResponse
import top.crazying.forum.data.remote.dto.RankingsResponse

class FeedRepository(private val api: ForumApi) {



    suspend fun guildMembers(slug: String, page: Int = 1): GuildMembersResponse {
        val response = apiCall { api.guildMembers(slug, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun guildIntro(slug: String): GuildIntroResponse {
        val response = apiCall { api.guildIntro(slug) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun guildLeader(slug: String): GuildLeaderResponse {
        val response = apiCall { api.guildLeader(slug) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun articleDetail(id: String): ArticleDetailResponse {
        val response = apiCall { api.articleDetail(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun randomArticles(limit: Int = 12): ArticleListResponse {
        val response = apiCall { api.randomArticles(limit) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun searchArticles(keyword: String, page: Int = 1): ArticleSearchResponse {
        val response = apiCall { api.searchArticles(keyword, page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun rankings(limit: Int = 5): RankingsResponse {
        val response = apiCall { api.rankings(limit) }
        requireSuccess(response.success, response.message)
        return response
    }
}
