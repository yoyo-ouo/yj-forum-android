package top.crazying.forum.data.repository

import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.ArticleListResponse
import top.crazying.forum.data.remote.dto.BasicResponse
import top.crazying.forum.data.remote.dto.EmbedResponse
import top.crazying.forum.data.remote.dto.GuildDetailResponse
import top.crazying.forum.data.remote.dto.GuildItemDto
import top.crazying.forum.data.remote.dto.GuildPostsResponse
import top.crazying.forum.data.remote.dto.GuildRandomPostsResponse
import top.crazying.forum.data.remote.dto.JoinRequestBody
import top.crazying.forum.data.remote.dto.JoinResponse
import top.crazying.forum.data.remote.dto.MyJoinRequestResponse
import top.crazying.forum.data.remote.dto.NewspaperDetailResponse
import top.crazying.forum.data.remote.dto.NewspaperListResponse
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.remote.dto.ReportRequest

class ContentRepository(private val api: ForumApi) {

    suspend fun randomPosts(limit: Int = 20): List<PostItemDto> {
        val response = apiCall { api.randomPosts(limit = limit) }
        requireSuccess(response.success, response.message)
        return response.posts
    }

    suspend fun reportPost(id: String, reason: String, detail: String): BasicResponse {
        val response = apiCall { api.reportPost(id, ReportRequest(reason, detail)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun guilds(): List<GuildItemDto> {
        val response = apiCall { api.guildList() }
        requireSuccess(response.success, response.message)
        return response.guilds
    }

    suspend fun guildDetail(slug: String): GuildDetailResponse {
        val response = apiCall { api.guildDetail(slug) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun guildPosts(
        slug: String,
        page: Int,
        pageSize: Int = 20,
        category: String? = null,
    ): GuildPostsResponse {
        val response = apiCall { api.guildPosts(slug, page, pageSize, category?.takeIf { it.isNotBlank() }) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun guildRandomPosts(slug: String, limit: Int = 8, exclude: Set<String> = emptySet()): GuildRandomPostsResponse {
        val response = apiCall {
            api.guildRandomPosts(
                slug = slug,
                limit = limit,
                exclude = exclude.take(100).joinToString(",").takeIf { it.isNotBlank() },
            )
        }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun joinGuild(slug: String, reason: String): JoinResponse {
        val response = apiCall { api.joinGuild(slug, JoinRequestBody(reason)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun cancelJoinGuild(slug: String): BasicResponse {
        val response = apiCall { api.cancelJoinGuild(slug) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun myJoinRequest(): MyJoinRequestResponse {
        val response = apiCall { api.myJoinRequest() }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun newspaperIssues(page: Int, pageSize: Int = 12): NewspaperListResponse {
        val response = apiCall { api.newspaperIssues(page, pageSize) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun newspaperIssue(id: Long): NewspaperDetailResponse {
        val response = apiCall { api.newspaperIssue(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun articles(page: Int): ArticleListResponse {
        val response = apiCall { api.articles(page) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun embeds(
        users: Collection<String> = emptyList(),
        posts: Collection<String> = emptyList(),
        articles: Collection<String> = emptyList(),
        characters: Collection<String> = emptyList(),
    ): EmbedResponse {
        val response = apiCall {
            api.embeds(
                users = users.take(30).joinToString(",").takeIf { it.isNotBlank() },
                posts = posts.take(30).joinToString(",").takeIf { it.isNotBlank() },
                articles = articles.take(30).joinToString(",").takeIf { it.isNotBlank() },
                characters = characters.take(30).joinToString(",").takeIf { it.isNotBlank() },
            )
        }
        requireSuccess(response.success, response.message)
        return response
    }
}
