package top.crazying.forum.data.repository

import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.WorldListResponse
import top.crazying.forum.data.remote.dto.WorldSendRequest
import top.crazying.forum.data.remote.dto.WorldSendResponse

class WorldRepository(private val api: ForumApi) {

    suspend fun messages(
        beforeId: Long? = null,
        afterId: Long? = null,
        limit: Int = 50,
    ): WorldListResponse {
        val response = apiCall { api.worldMessages(beforeId, afterId, null, limit) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun send(contentHtml: String, parentId: Long? = null): WorldSendResponse {
        val response = apiCall { api.sendWorldMessage(WorldSendRequest(contentHtml, parentId)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }
}
