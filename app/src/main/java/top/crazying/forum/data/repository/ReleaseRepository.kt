package top.crazying.forum.data.repository

import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.CheckResponse
import top.crazying.forum.data.remote.dto.HealthResponse
import top.crazying.forum.data.remote.dto.ReleaseDto

class ReleaseRepository(private val api: ForumApi) {

    suspend fun check(version: String): CheckResponse {
        val response = apiCall { api.checkUpdate(version = version) }
        // 无发布版本时服务端可能返回 NO_RELEASE；视为“已是最新/暂无版本”。
        if (!response.success && response.code != "NO_RELEASE") {
            requireSuccess(response.success, response.message, response.code)
        }
        return response
    }

    suspend fun releases(page: Int = 1): List<ReleaseDto> {
        return try {
            val response = apiCall { api.releases(page = page) }
            if (response.success) response.items else emptyList()
        } catch (error: ApiException) {
            if (error.code == "NO_RELEASE") emptyList() else throw error
        }
    }

    suspend fun health(): HealthResponse = apiCall { api.health() }
}
