package top.crazying.forum.data.repository

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.net.PersistentCookieJar
import top.crazying.forum.core.net.ZeroPowCaptcha
import top.crazying.forum.core.net.apiCall
import top.crazying.forum.core.net.requireSuccess
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.LoginRequest
import top.crazying.forum.data.remote.dto.RegisterRequest
import top.crazying.forum.data.remote.dto.ResetLinkRequest
import top.crazying.forum.data.remote.dto.SendCodeRequest
import top.crazying.forum.data.remote.dto.UserDto

sealed interface SessionState {
    data object Loading : SessionState
    data object LoggedOut : SessionState
    data class LoggedIn(val user: UserDto) : SessionState
}

class AuthRepository(
    private val api: ForumApi,
    private val captcha: ZeroPowCaptcha,
    private val cookieJar: PersistentCookieJar,
) {
    private val _state = MutableStateFlow<SessionState>(SessionState.Loading)
    val state: StateFlow<SessionState> = _state.asStateFlow()

    suspend fun restore() {
        val me = try {
            apiCall { api.me() }
        } catch (_: Exception) {
            null
        }
        _state.value = if (me?.success == true && me.user != null) {
            SessionState.LoggedIn(me.user)
        } else {
            SessionState.LoggedOut
        }
    }

    suspend fun refreshMe(): UserDto? {
        val me = apiCall { api.me() }
        if (me.success && me.user != null) {
            _state.value = SessionState.LoggedIn(me.user)
            return me.user
        }
        _state.value = SessionState.LoggedOut
        cookieJar.clear()
        return null
    }

    suspend fun login(name: String, password: String): Result<UserDto> = runCancellable {
        var grant = captcha.grantOrNull()
        val first = try {
            apiCall { api.login(LoginRequest(name = name, password = password, grant = grant)) }
        } catch (error: ApiException) {
            if (error.isCaptchaRequired) {
                if (grant == null) throw ApiException(message = captcha.lastFailure ?: "人机验证暂不可用，请稍后再试")
                captcha.invalidate()
                grant = captcha.grantOrNull()
                apiCall { api.login(LoginRequest(name = name, password = password, grant = grant)) }
            } else {
                throw error
            }
        }
        requireSuccess(first.success, first.message, first.code)
        val me = apiCall { api.me() }
        if (me.success && me.user != null) {
            _state.value = SessionState.LoggedIn(me.user)
            me.user
        } else {
            throw ApiException(message = me.message ?: "登录成功但读取账号失败")
        }
    }

    suspend fun sendRegisterCode(email: String): Result<Unit> = runCancellable {
        val grant = captcha.grantOrNull()
        val response = apiCall { api.sendRegisterCode(SendCodeRequest(email = email, grant = grant)) }
        requireSuccess(response.success, response.message, response.code)
    }

    suspend fun register(name: String, email: String, password: String, code: String): Result<UserDto> = runCancellable {
        var grant = captcha.grantOrNull()
        val first = try {
            apiCall { api.register(RegisterRequest(name = name, email = email, password = password, code = code, grant = grant)) }
        } catch (error: ApiException) {
            if (error.isCaptchaRequired) {
                if (grant == null) throw ApiException(message = captcha.lastFailure ?: "人机验证暂不可用，请稍后再试")
                captcha.invalidate()
                grant = captcha.grantOrNull()
                apiCall { api.register(RegisterRequest(name = name, email = email, password = password, code = code, grant = grant)) }
            } else {
                throw error
            }
        }
        requireSuccess(first.success, first.message, first.code)
        val me = apiCall { api.me() }
        if (me.success && me.user != null) {
            _state.value = SessionState.LoggedIn(me.user)
            me.user
        } else {
            throw ApiException(message = me.message ?: "注册成功但读取账号失败")
        }
    }

    suspend fun sendResetLink(email: String): Result<Unit> = runCancellable {
        val grant = captcha.grantOrNull()
        val response = apiCall { api.sendResetLink(ResetLinkRequest(email = email, grant = grant)) }
        requireSuccess(response.success, response.message, response.code)
    }

    suspend fun logout() {
        try {
            apiCall { api.logout() }
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            // 本地状态仍要清掉
        }
        cookieJar.clear()
        _state.value = SessionState.LoggedOut
    }

    fun onUnauthorized() {
        cookieJar.clear()
        _state.value = SessionState.LoggedOut
    }

    /** runCatching 会把协程取消当成失败吞掉；这里保留取消语义。 */
    private inline fun <T> runCancellable(block: () -> T): Result<T> =
        try {
            Result.success(block())
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Throwable) {
            Result.failure(error)
        }
}
