package top.crazying.forum.core.net

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.crazying.forum.BuildConfig
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.CaptchaConfigResponse
import top.crazying.forum.data.remote.dto.CaptchaVerifyRequest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/**
 * APP 零 PoW 通道：一次 HMAC 换 grant；grant 5 分钟、绑 IP、可复用。
 * 并发调用共享同一个 in-flight 请求，网络请求在锁外执行。
 */
class ZeroPowCaptcha(
    private val api: ForumApi,
    private val scope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO),
) {
    private val mutex = Mutex()
    private var inFlight: Deferred<String?>? = null

    @Volatile private var grant: String? = null
    @Volatile private var expiresAtMillis: Long = 0
    @Volatile private var appEnabled: Boolean? = null

    /** 最近一次失败原因（用于给用户明确提示，而非无限「稍后再试」）。 */
    @Volatile var lastFailure: String? = null
        private set

    private var configCache: CaptchaConfigResponse? = null
    private var configAtMillis = 0L

    val isAppEnabled: Boolean? get() = appEnabled

    suspend fun grantOrNull(): String? {
        val cached = grant
        if (!cached.isNullOrBlank() && System.currentTimeMillis() < expiresAtMillis) return cached

        val job = mutex.withLock {
            val again = grant
            if (!again.isNullOrBlank() && System.currentTimeMillis() < expiresAtMillis) {
                null
            } else {
                inFlight ?: scope.async { fetchGrant() }.also { inFlight = it }
            }
        }
        if (job == null) return grant
        return try {
            job.await()
        } finally {
            mutex.withLock { if (inFlight === job) inFlight = null }
        }
    }

    private suspend fun fetchGrant(): String? {
        val secret = BuildConfig.ALTCHA_APP_SECRET
        if (secret.isBlank()) {
            appEnabled = false
            lastFailure = "客户端未配置人机验证密钥，请升级到最新版本"
            return null
        }
        return try {
            val config = cachedConfig()
            appEnabled = config.success && config.enabled && config.appEnabled
            if (config.success && config.enabled && !config.appEnabled) {
                lastFailure = "服务端未开启 APP 验证通道，请联系管理员"
                return null
            }
            if (appEnabled != true) {
                lastFailure = "服务端未启用人机验证"
                return null
            }
            val challenge = api.captchaAppChallenge()
            if (!challenge.success || challenge.challenge.isBlank()) {
                lastFailure = "人机验证服务暂不可用，请稍后再试"
                return null
            }
            val signature = hmacHex(secret, "app-captcha:v1:${challenge.challenge}:${challenge.timestamp}")
            val verify = api.captchaAppVerify(
                CaptchaVerifyRequest(
                    challenge = challenge.challenge,
                    timestamp = challenge.timestamp,
                    signature = signature,
                ),
            )
            if (!verify.success || verify.grant.isBlank()) {
                lastFailure = "人机验证失败，请稍后再试"
                return null
            }
            grant = verify.grant
            val ttl = (verify.expiresIn.coerceAtLeast(60) - 20).toLong() * 1000L
            expiresAtMillis = System.currentTimeMillis() + ttl
            lastFailure = null
            verify.grant
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (_: Exception) {
            lastFailure = "人机验证服务暂不可用，请稍后再试"
            return null
        }
    }

    private suspend fun cachedConfig(): CaptchaConfigResponse {
        val now = System.currentTimeMillis()
        configCache?.let { if (now - configAtMillis < CONFIG_TTL_MILLIS) return it }
        val fresh = api.captchaConfig()
        configCache = fresh
        configAtMillis = now
        return fresh
    }

    fun invalidate() {
        grant = null
        expiresAtMillis = 0
        lastFailure = null
    }

    private fun hmacHex(secret: String, message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val bytes = mac.doFinal(message.toByteArray(Charsets.UTF_8))
        return bytes.joinToString(separator = "") { String.format(java.util.Locale.ROOT, "%02x", it) }
    }

    private companion object {
        const val CONFIG_TTL_MILLIS = 5 * 60 * 1000L
    }
}
