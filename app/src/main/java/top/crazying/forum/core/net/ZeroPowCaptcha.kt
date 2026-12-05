package top.crazying.forum.core.net

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import top.crazying.forum.BuildConfig
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.remote.dto.CaptchaVerifyRequest
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** APP 零 PoW 通道：一次 HMAC 换 grant；grant 5 分钟、绑 IP、可复用。 */
class ZeroPowCaptcha(private val api: ForumApi) {
    private val mutex = Mutex()

    @Volatile private var grant: String? = null
    @Volatile private var expiresAtMillis: Long = 0
    @Volatile private var appEnabled: Boolean? = null

    val isAppEnabled: Boolean? get() = appEnabled

    suspend fun grantOrNull(): String? = mutex.withLock {
        val cached = grant
        if (!cached.isNullOrBlank() && System.currentTimeMillis() < expiresAtMillis) return cached
        grant = null
        expiresAtMillis = 0
        val secret = BuildConfig.ALTCHA_APP_SECRET
        if (secret.isBlank()) {
            appEnabled = false
            return null
        }
        try {
            val config = api.captchaConfig()
            appEnabled = config.success && config.enabled && config.appEnabled
            if (appEnabled != true) return null
            val challenge = api.captchaAppChallenge()
            if (!challenge.success || challenge.challenge.isBlank()) return null
            val signature = hmacHex(secret, "app-captcha:v1:${challenge.challenge}:${challenge.timestamp}")
            val verify = api.captchaAppVerify(
                CaptchaVerifyRequest(
                    challenge = challenge.challenge,
                    timestamp = challenge.timestamp,
                    signature = signature,
                ),
            )
            if (!verify.success || verify.grant.isBlank()) return null
            grant = verify.grant
            val ttl = (verify.expiresIn.coerceAtLeast(60) - 20).toLong() * 1000L
            expiresAtMillis = System.currentTimeMillis() + ttl
            return verify.grant
        } catch (_: Exception) {
            return null
        }
    }

    fun invalidate() {
        grant = null
        expiresAtMillis = 0
    }

    private fun hmacHex(secret: String, message: String): String {
        val mac = Mac.getInstance("HmacSHA256")
        mac.init(SecretKeySpec(secret.toByteArray(Charsets.UTF_8), "HmacSHA256"))
        val bytes = mac.doFinal(message.toByteArray(Charsets.UTF_8))
        return bytes.joinToString(separator = "") { "%02x".format(it) }
    }
}
