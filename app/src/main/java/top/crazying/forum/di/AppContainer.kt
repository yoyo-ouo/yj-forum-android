package top.crazying.forum.di

import android.content.Context
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import top.crazying.forum.BuildConfig
import top.crazying.forum.core.net.NetworkJson
import top.crazying.forum.core.net.OriginInterceptor
import top.crazying.forum.core.net.PersistentCookieJar
import top.crazying.forum.core.net.ZeroPowCaptcha
import top.crazying.forum.core.net.apiOrigin
import top.crazying.forum.core.prefs.AppPreferences
import top.crazying.forum.core.ui.components.YjToastController
import top.crazying.forum.data.remote.ForumApi
import top.crazying.forum.data.repository.AuthRepository
import top.crazying.forum.data.repository.CharacterRepository
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.data.repository.FeedRepository
import top.crazying.forum.data.repository.MessageRepository
import top.crazying.forum.data.repository.PostRepository
import top.crazying.forum.data.repository.ReleaseRepository
import top.crazying.forum.data.repository.SiteRepository
import top.crazying.forum.data.repository.SocialRepository
import top.crazying.forum.data.repository.UserRepository
import top.crazying.forum.data.repository.WorldRepository
import java.io.File
import java.util.concurrent.TimeUnit

/** 手写依赖容器：替代 Hilt，保持构建链轻量。 */
class AppContainer(context: Context) {

    val toast = YjToastController()
    val prefs = AppPreferences(context.applicationContext)
    val cookieJar = PersistentCookieJar(context.applicationContext)

    /** 401 全局回调：由 OkHttp 线程触发，再切回登录门。 */
    @Volatile private var sessionExpiredHandler: (() -> Unit)? = null

    private val httpCache = okhttp3.Cache(File(context.applicationContext.cacheDir, "http"), 10L * 1024 * 1024)

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cache(httpCache)
        .cookieJar(cookieJar)
        .addInterceptor { chain ->
            val response = chain.proceed(chain.request())
            if (response.code == 401) sessionExpiredHandler?.invoke()
            response
        }
        .addInterceptor(OriginInterceptor(apiOrigin(BuildConfig.API_BASE_URL)))
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                // BASIC 会把完整 URL（含搜索关键词）写进 logcat；生产与调试都关闭。
                level = HttpLoggingInterceptor.Level.NONE
            },
        )
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(30, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .callTimeout(45, TimeUnit.SECONDS)
        .build()

    private val retrofit: Retrofit = Retrofit.Builder()
        .baseUrl(BuildConfig.API_BASE_URL)
        .client(okHttpClient)
        .addConverterFactory(NetworkJson.asConverterFactory("application/json".toMediaType()))
        .build()

    private val forumApi: ForumApi = retrofit.create(ForumApi::class.java)

    val captcha = ZeroPowCaptcha(forumApi)
    val authRepository = AuthRepository(forumApi, captcha, cookieJar)
    val contentRepository = ContentRepository(forumApi)
    val userRepository = UserRepository(forumApi)
    val postRepository = PostRepository(forumApi, captcha)
    val socialRepository = SocialRepository(forumApi)
    val feedRepository = FeedRepository(forumApi)
    val siteRepository = SiteRepository(forumApi)
    val messageRepository = MessageRepository(forumApi)
    val worldRepository = WorldRepository(forumApi)
    val characterRepository = CharacterRepository(forumApi)
    val releaseRepository = ReleaseRepository(forumApi)

    init {
        sessionExpiredHandler = { authRepository.onUnauthorized() }
    }
}

