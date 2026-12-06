package top.crazying.forum.data.repository

import okhttp3.MediaType.Companion.toMediaType
import okhttp3.MultipartBody
import okhttp3.RequestBody.Companion.asRequestBody
import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.BasicResponse
import top.crazying.forum.data.remote.dto.DeleteAccountRequest
import top.crazying.forum.data.remote.dto.EmailChangeNewRequest
import top.crazying.forum.data.remote.dto.EmailCodeConfirmRequest
import top.crazying.forum.data.remote.dto.SignInData
import top.crazying.forum.data.remote.dto.UpdateProfileRequest
import top.crazying.forum.data.remote.dto.UserDto
import top.crazying.forum.data.remote.dto.UserProfileResponse
import java.io.File

class UserRepository(private val api: ForumApi) {


    suspend fun profile(id: String): UserProfileResponse {
        val response = apiCall { api.userProfile(id) }
        requireSuccess(response.success, response.message)
        return response
    }

    suspend fun replyCount(id: String): Int {
        val response = apiCall { api.userCommentList(id, page = 1, pageSize = 1) }
        requireSuccess(response.success, response.message)
        return response.total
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

    suspend fun sendVerifyEmail(): BasicResponse {
        val response = apiCall { api.sendVerifyEmail() }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun confirmVerifyEmail(code: String): BasicResponse {
        val response = apiCall { api.confirmVerifyEmail(EmailCodeConfirmRequest(code)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun sendEmailChangeOldCode(): BasicResponse {
        val response = apiCall { api.sendEmailChangeOldCode() }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun verifyEmailChangeOld(code: String): BasicResponse {
        val response = apiCall { api.verifyEmailChangeOld(EmailCodeConfirmRequest(code)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun sendEmailChangeNewCode(newEmail: String): BasicResponse {
        val response = apiCall { api.sendEmailChangeNewCode(EmailChangeNewRequest(newEmail)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun confirmEmailChange(code: String): BasicResponse {
        val response = apiCall { api.confirmEmailChange(EmailCodeConfirmRequest(code)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }

    suspend fun deleteAccount(mode: String, password: String, confirmName: String): BasicResponse {
        val response = apiCall { api.deleteAccount(DeleteAccountRequest(mode, password, confirmName)) }
        requireSuccess(response.success, response.message, response.code)
        return response
    }
}
