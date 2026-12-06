package top.crazying.forum.core.net

import android.content.Context
import androidx.core.content.edit
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import okhttp3.Interceptor
import okhttp3.Response

/** 同步持久化 Cookie：服务端用 HttpOnly forum_session，重启后仍保持登录。 */
class PersistentCookieJar(context: Context) : CookieJar {
    private val appContext = context.applicationContext
    private val prefs by lazy { appContext.getSharedPreferences("yj_cookies", Context.MODE_PRIVATE) }
    private val lock = Any()
    private val raw = linkedSetOf<String>()
    private var loaded = false

    private fun ensureLoaded() {
        if (loaded) return
        prefs.getStringSet(KEY, emptySet())?.let { raw.addAll(it) }
        loaded = true
    }

    @Suppress("DEPRECATION")
    override fun loadForRequest(url: HttpUrl): List<Cookie> = synchronized(lock) {
        ensureLoaded()
        raw.mapNotNull { value -> Cookie.parse(url, value) }.filter { it.matches(url) }
    }

    @Suppress("DEPRECATION")
    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        synchronized(lock) {
            ensureLoaded()
            for (cookie in cookies) {
                val iterator = raw.iterator()
                while (iterator.hasNext()) {
                    val existing = Cookie.parse(url, iterator.next()) ?: continue
                    if (existing.name == cookie.name && existing.domain == cookie.domain && existing.path == cookie.path) {
                        iterator.remove()
                    }
                }
                raw.add(cookie.toString())
            }
            prefs.edit { putStringSet(KEY, HashSet(raw)) }
        }
    }

    fun clear() {
        synchronized(lock) {
            ensureLoaded()
            raw.clear()
            prefs.edit { remove(KEY) }
        }
    }

    private companion object {
        const val KEY = "cookies"
    }
}

/** 原生客户端必须补同源 Origin/Referer，否则服务端 CSRF 中间件会 403。 */
class OriginInterceptor(private val origin: String) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val builder = request.newBuilder().header("Accept", "application/json")
        if (request.method != "GET" && request.method != "HEAD" && request.method != "OPTIONS") {
            builder.header("Origin", origin)
            builder.header("Referer", "$origin/")
        }
        return chain.proceed(builder.build())
    }
}

fun apiOrigin(baseUrl: String): String {
    val index = baseUrl.indexOf("/ov2/api")
    return if (index >= 0) baseUrl.substring(0, index) else baseUrl.trimEnd('/')
}
