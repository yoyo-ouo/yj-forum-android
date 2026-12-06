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
        return try {
            val response = apiCall { api.checkUpdate(version = version) }
            requireSuccess(response.success, response.message, response.code)
            response
        } catch (error: ApiException) {
            // 服务端以 404 + NO_RELEASE 表示该平台暂无发布，视为正常空态。
            if (error.code == "NO_RELEASE") {
                CheckResponse(success = false, code = "NO_RELEASE", message = error.message)
            } else {
                throw error
            }
        }
    }

    suspend fun releases(page: Int = 1): List<ReleaseDto> {
        return try {
            val response = apiCall { api.releases(page = page) }
            requireSuccess(response.success, response.message, response.code)
            response.items
        } catch (error: ApiException) {
            if (error.code == "NO_RELEASE") emptyList() else throw error
        }
    }

    suspend fun health(): HealthResponse = apiCall { api.health() }
}
