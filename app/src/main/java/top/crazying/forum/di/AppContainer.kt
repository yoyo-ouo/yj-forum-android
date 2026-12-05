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
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.data.repository.ReleaseRepository
import top.crazying.forum.data.repository.UserRepository
import java.util.concurrent.TimeUnit

/** 手写依赖容器：替代 Hilt，保持构建链轻量。 */
class AppContainer(context: Context) {

    val toast = YjToastController()
    val prefs = AppPreferences(context.applicationContext)
    val cookieJar = PersistentCookieJar(context.applicationContext)

    val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .addInterceptor(OriginInterceptor(apiOrigin(BuildConfig.API_BASE_URL)))
        .addInterceptor(
            HttpLoggingInterceptor().apply {
                level = if (BuildConfig.DEBUG) HttpLoggingInterceptor.Level.BASIC else HttpLoggingInterceptor.Level.NONE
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
    val releaseRepository = ReleaseRepository(forumApi)
}

