package top.crazying.forum.data.repository

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.SignInData
import top.crazying.forum.data.remote.dto.UpdateProfileRequest
import top.crazying.forum.data.remote.dto.UserDto
import top.crazying.forum.data.remote.dto.UserProfileResponse
import java.io.File

class UserRepository(private val api: ForumApi) {

    suspend fun me(): UserDto {
        val response = apiCall { api.me() }
        requireSuccess(response.success, response.message)
        return response.user ?: error("账号信息为空")
    }

    suspend fun profile(id: String): UserProfileResponse {
        val response = apiCall { api.userProfile(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun replyCount(id: String): Int {
        val response = apiCall { api.userComments(id, page = 1, pageSize = 1) }
        return if (response.success) response.total else 0
    }

    suspend fun signIn(): SignInData {
        val response = apiCall { api.signIn() }
        requireSuccess(response.success, response.message)
        return response.data ?: error("签到结果为空")
    }

    suspend fun updateProfile(request: UpdateProfileRequest) {
        val response = apiCall { api.updateMe(request) }
        requireSuccess(response.success, response.message, response.code)
    }

    suspend fun uploadAvatar(file: File, mimeType: String = "image/jpeg"): String {
        val body = file.asRequestBody(mimeType.toMediaType())
        val part = MultipartBody.Part.createFormData("avatar", file.name, body)
        val response = apiCall { api.uploadAvatar(part) }
        requireSuccess(response.success, response.message)
        return response.avatar
    }
}
