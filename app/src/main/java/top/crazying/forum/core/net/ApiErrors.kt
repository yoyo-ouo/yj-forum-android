package top.crazying.forum.core.net

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import retrofit2.HttpException
import java.io.IOException

val NetworkJson = Json {
    ignoreUnknownKeys = true
    explicitNulls = false
    coerceInputValues = true
}

@Serializable
data class ErrorBody(
    val success: Boolean = false,
    val message: String? = null,
    val code: String? = null,
)

class ApiException(
    val httpStatus: Int = 0,
    val code: String? = null,
    override val message: String,
    cause: Throwable? = null,
) : Exception(message, cause) {
    val isUnauthorized: Boolean
        get() = httpStatus == 401 || message.contains("请先登录") || message.contains("登录已过期") || message.contains("未登录")
    val isCaptchaRequired: Boolean
        get() = code == "CAPTCHA_REQUIRED" || message == "CAPTCHA_REQUIRED" || message.contains("人机验证")
    val isRateLimited: Boolean get() = httpStatus == 429
}

private fun defaultMessage(status: Int): String = when (status) {
    400 -> "请求参数有误"
    401 -> "登录已过期，请重新登录"
    403 -> "没有权限执行该操作"
    404 -> "内容不存在"
    409 -> "当前状态不允许该操作"
    413 -> "内容或文件过大"
    429 -> "操作过于频繁，请稍后再试"
    500 -> "服务器开小差了，请稍后重试"
    502, 503 -> "服务暂时不可用，请稍后重试"
    else -> "请求失败，请稍后重试"
}

fun parseHttpException(error: HttpException): ApiException {
    val status = error.code()
    val raw = try {
        error.response()?.errorBody()?.string()
    } catch (_: Exception) {
        null
    }
    val body = raw?.takeIf { it.isNotBlank() }?.let {
        try {
            NetworkJson.decodeFromString<ErrorBody>(it)
        } catch (_: Exception) {
            null
        }
    }
    return ApiException(
        httpStatus = status,
        code = body?.code,
        message = body?.message?.takeIf { it.isNotBlank() } ?: defaultMessage(status),
        cause = error,
    )
}

suspend fun <T> apiCall(block: suspend () -> T): T {
    return try {
        block()
    } catch (error: HttpException) {
        throw parseHttpException(error)
    } catch (error: IOException) {
        throw ApiException(message = "网络连接失败，请检查网络后重试", cause = error)
    } catch (error: kotlinx.serialization.SerializationException) {
        throw ApiException(message = "数据解析失败，请稍后重试", cause = error)
    }
}

fun requireSuccess(success: Boolean, message: String?, code: String? = null, httpStatus: Int = 200) {
    if (!success) {
        throw ApiException(httpStatus = httpStatus, code = code, message = message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试")
    }
}
