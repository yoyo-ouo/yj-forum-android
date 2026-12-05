package top.crazying.forum.data.remote

import okhttp3.MultipartBody
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query
import top.crazying.forum.data.remote.dto.*

interface ForumApi {

    // ---- 认证 / 用户 ----
    @POST("auth/login")
    suspend fun login(@Body request: LoginRequest): LoginResponse

    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequest): LoginResponse

    @POST("auth/register/code")
    suspend fun sendRegisterCode(@Body request: SendCodeRequest): BasicResponse

    @POST("auth/password/reset/link")
    suspend fun sendResetLink(@Body request: ResetLinkRequest): BasicResponse

    @POST("auth/logout")
    suspend fun logout(): BasicResponse

    @GET("users/me")
    suspend fun me(): MeResponse

    @PATCH("users/me")
    suspend fun updateMe(@Body request: UpdateProfileRequest): BasicResponse

    @Multipart
    @POST("users/me/avatar")
    suspend fun uploadAvatar(@Part avatar: MultipartBody.Part): AvatarUploadResponse

    @POST("users/me/sign-in")
    suspend fun signIn(): SignInResponse

    @GET("users/{id}")
    suspend fun userProfile(@Path("id") id: String): UserProfileResponse

    @GET("users/{id}/comments")
    suspend fun userComments(
        @Path("id") id: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 1,
    ): CommentsTotalResponse

    // ---- 人机验证 ----
    @GET("captcha/config")
    suspend fun captchaConfig(): CaptchaConfigResponse

    @GET("captcha/app/challenge")
    suspend fun captchaAppChallenge(): CaptchaChallengeResponse

    @POST("captcha/app/verify")
    suspend fun captchaAppVerify(@Body request: CaptchaVerifyRequest): CaptchaVerifyResponse

    // ---- 帖子 ----
    @GET("posts/random")
    suspend fun randomPosts(
        @Query("limit") limit: Int = 20,
        @Query("scope") scope: String = "all",
    ): RandomPostsResponse

    @POST("posts/{id}/report")
    suspend fun reportPost(@Path("id") id: String, @Body request: ReportRequest): BasicResponse

    // ---- 会馆 ----
    @GET("guilds")
    suspend fun guildList(): GuildListResponse

    @GET("guilds/{slug}")
    suspend fun guildDetail(@Path("slug") slug: String): GuildDetailResponse

    @GET("guilds/{slug}/posts")
    suspend fun guildPosts(
        @Path("slug") slug: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): GuildPostsResponse

    @GET("guilds/{slug}/posts/random")
    suspend fun guildRandomPosts(
        @Path("slug") slug: String,
        @Query("limit") limit: Int = 8,
        @Query("exclude") exclude: String? = null,
    ): GuildRandomPostsResponse

    @POST("guilds/{slug}/join")
    suspend fun joinGuild(@Path("slug") slug: String, @Body request: JoinRequestBody): JoinResponse

    @POST("guilds/{slug}/join/cancel")
    suspend fun cancelJoinGuild(@Path("slug") slug: String): BasicResponse

    @GET("join-request")
    suspend fun myJoinRequest(): MyJoinRequestResponse

    // ---- 期刊 / 文章 ----
    @GET("newspaper/issues")
    suspend fun newspaperIssues(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 12,
    ): NewspaperListResponse

    @GET("newspaper/issues/{id}")
    suspend fun newspaperIssue(@Path("id") id: Long): NewspaperDetailResponse

    @GET("articles")
    suspend fun articles(@Query("page") page: Int = 1): ArticleListResponse

    // ---- 引用卡 / 更新 / 健康 ----
    @GET("embeds")
    suspend fun embeds(
        @Query("users") users: String? = null,
        @Query("posts") posts: String? = null,
        @Query("articles") articles: String? = null,
        @Query("characters") characters: String? = null,
    ): EmbedResponse

    @GET("downloads/check")
    suspend fun checkUpdate(
        @Query("platform") platform: String = "android",
        @Query("version") version: String,
    ): CheckResponse

    @GET("downloads/releases")
    suspend fun releases(
        @Query("platform") platform: String = "android",
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): ReleasesResponse

    @GET("healthz")
    suspend fun health(): HealthResponse
}

