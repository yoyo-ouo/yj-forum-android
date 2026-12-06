package top.crazying.forum.data.remote

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.PUT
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
        @Query("category") category: String? = null,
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

    // ---- 帖子列表 / 详情 / 写操作 ----
    @GET("posts")
    suspend fun postList(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
        @Query("category") category: String? = null,
    ): PostsPageResponse

    @GET("posts/{id}")
    suspend fun postDetail(
        @Path("id") id: String,
        @Query("include_comments") includeComments: Int = 0,
        @Query("track") track: Int = 1,
    ): PostDetailResponse

    @POST("posts")
    suspend fun createPost(@Body request: CreatePostRequest): CreatePostResponse

    @POST("posts/{id}/like")
    suspend fun likePost(@Path("id") id: String): LikeResponse

    @POST("posts/{id}/favorite")
    suspend fun favoritePost(@Path("id") id: String): FavoriteResponse

    @POST("posts/{id}/delete")
    suspend fun deletePost(@Path("id") id: String): BasicResponse

    @GET("posts/{id}/comments")
    suspend fun postComments(
        @Path("id") id: String,
        @Query("limit") limit: Int = 50,
        @Query("before_id") beforeId: String? = null,
    ): CommentsResponse

    @POST("posts/{id}/comments")
    suspend fun createComment(@Path("id") id: String, @Body request: CreateCommentRequest): CommentMutationResponse

    @DELETE("comments/{id}")
    suspend fun deleteComment(@Path("id") id: String): BasicResponse

    @POST("comments/{id}/like")
    suspend fun likeComment(@Path("id") id: String): LikeResponse

    // ---- 草稿 ----
    @GET("posts/drafts")
    suspend fun draftList(): DraftListResponse

    @POST("posts/drafts")
    suspend fun createDraft(): DraftCreateResponse

    @GET("posts/drafts/{id}")
    suspend fun draftDetail(@Path("id") id: String): DraftResponse

    @PUT("posts/drafts/{id}")
    suspend fun saveDraft(@Path("id") id: String, @Body request: SaveDraftRequest): DraftSaveResponse

    @POST("posts/drafts/{id}/publish")
    suspend fun publishDraft(@Path("id") id: String, @Body request: SaveDraftRequest): PublishDraftResponse

    @DELETE("posts/drafts/{id}")
    suspend fun deleteDraft(@Path("id") id: String): BasicResponse

    // ---- 用户内容 / 关注 ----
    @GET("users/{id}/posts")
    suspend fun userPosts(
        @Path("id") id: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): UserPostsResponse

    @GET("users/{id}/favorites")
    suspend fun userFavorites(
        @Path("id") id: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): UserFavoritesResponse

    @GET("users/{id}/following")
    suspend fun userFollowing(
        @Path("id") id: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): FollowListResponse

    @GET("users/{id}/followers")
    suspend fun userFollowers(
        @Path("id") id: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): FollowListResponse

    @GET("users/{id}/mutual")
    suspend fun userMutual(
        @Path("id") id: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): FollowListResponse

    @GET("users/{id}/comments")
    suspend fun userCommentList(
        @Path("id") id: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): UserCommentsResponse

    @POST("users/{id}/follow")
    suspend fun toggleFollow(@Path("id") id: String): ToggleFollowResponse

    // ---- 会馆子页 / 信息流 / 文章 ----
    @GET("guilds/{slug}/members")
    suspend fun guildMembers(
        @Path("slug") slug: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 24,
    ): GuildMembersResponse

    @GET("guilds/{slug}/leader")
    suspend fun guildLeader(@Path("slug") slug: String): GuildLeaderResponse

    @GET("guilds/{slug}/intro")
    suspend fun guildIntro(@Path("slug") slug: String): GuildIntroResponse

    @GET("articles/{id}")
    suspend fun articleDetail(@Path("id") id: String): ArticleDetailResponse

    @GET("articles/random")
    suspend fun randomArticles(@Query("limit") limit: Int = 12): ArticleListResponse

    @GET("articles/search")
    suspend fun searchArticles(
        @Query("k") keyword: String,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 10,
    ): ArticleSearchResponse

    // ---- 搜索 ----
    @GET("search")
    suspend fun search(
        @Query("k") keyword: String,
        @Query("type") type: String = "both",
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): SearchResponse

    @GET("search/hot")
    suspend fun searchHot(@Query("mode") mode: String = "hot"): SearchHotResponse

    @GET("search/suggest")
    suspend fun searchSuggest(@Query("k") keyword: String): SearchSuggestResponse

    // ---- 消息中心 ----
    @GET("messages/summary")
    suspend fun messageSummary(): MessageSummaryResponse

    @GET("messages/all")
    suspend fun messagesAll(
        @Query("likes_cursor") likesCursor: String? = null,
        @Query("comments_cursor") commentsCursor: String? = null,
        @Query("mentions_cursor") mentionsCursor: String? = null,
        @Query("system_cursor") systemCursor: String? = null,
    ): AllMessagesResponse

    @GET("messages/likes")
    suspend fun messageLikes(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20,
    ): MessagesPageResponse

    @GET("messages/comments")
    suspend fun messageComments(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20,
    ): CommentsMessagesResponse

    @GET("messages/mentions")
    suspend fun messageMentions(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20,
    ): MentionsMessagesResponse

    @GET("messages/system")
    suspend fun messageSystem(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20,
    ): SystemMessagesResponse

    @GET("messages/chat")
    suspend fun chatList(
        @Query("cursor") cursor: String? = null,
        @Query("limit") limit: Int = 20,
    ): ChatListResponse

    @POST("messages/chat")
    suspend fun sendChat(@Body request: SendChatRequest): SendChatResponse

    @POST("messages/chat/read")
    suspend fun markChatRead(@Body request: ChatReadRequest): BasicResponse

    @POST("messages/read")
    suspend fun markMessagesRead(@Body request: MarkReadRequest): BasicResponse

    // ---- 账号安全 ----
    @POST("users/me/verify-email")
    suspend fun sendVerifyEmail(): BasicResponse

    @POST("users/me/verify-email/confirm")
    suspend fun confirmVerifyEmail(@Body request: EmailCodeConfirmRequest): BasicResponse

    @POST("users/me/email-change/code")
    suspend fun sendEmailChangeOldCode(): BasicResponse

    @POST("users/me/email-change/verify-old")
    suspend fun verifyEmailChangeOld(@Body request: EmailCodeConfirmRequest): BasicResponse

    @POST("users/me/email-change/new-code")
    suspend fun sendEmailChangeNewCode(@Body request: EmailChangeNewRequest): BasicResponse

    @POST("users/me/email-change/confirm")
    suspend fun confirmEmailChange(@Body request: EmailCodeConfirmRequest): BasicResponse

    @POST("users/me/delete")
    suspend fun deleteAccount(@Body request: DeleteAccountRequest): BasicResponse

    // ---- 世界频道 ----
    @GET("world/messages")
    suspend fun worldMessages(
        @Query("before_id") beforeId: Long? = null,
        @Query("after_id") afterId: Long? = null,
        @Query("around_id") aroundId: Long? = null,
        @Query("limit") limit: Int = 50,
    ): WorldListResponse

    @POST("world/messages")
    suspend fun sendWorldMessage(@Body request: WorldSendRequest): WorldSendResponse

    // ---- 角色设定卡 ----
    @GET("character-sheets/mine")
    suspend fun myCharacters(): CharacterListResponse

    @GET("character-sheets/user/{userId}")
    suspend fun userCharacters(@Path("userId") userId: String): CharacterListResponse

    @GET("character-sheets/search")
    suspend fun searchCharacters(
        @Query("k") keyword: String = "",
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 10,
    ): CharacterListResponse

    @GET("character-sheets/quota")
    suspend fun characterQuota(): CharacterQuotaResponse

    @POST("character-sheets")
    suspend fun createCharacter(): CharacterDetailResponse

    @GET("character-sheets/{id}")
    suspend fun characterDetail(@Path("id") id: String): CharacterDetailResponse

    @PUT("character-sheets/{id}/draft")
    suspend fun saveCharacterDraft(@Path("id") id: String, @Body payload: CharacterPayloadDto): CharacterDraftResponse

    @DELETE("character-sheets/{id}/draft")
    suspend fun discardCharacterDraft(@Path("id") id: String): BasicResponse

    @POST("character-sheets/{id}/publish")
    suspend fun publishCharacter(@Path("id") id: String, @Body payload: CharacterPayloadDto): CharacterDetailResponse

    @POST("character-sheets/{id}/like")
    suspend fun likeCharacter(@Path("id") id: String): CharacterLikeResponse

    @DELETE("character-sheets/{id}")
    suspend fun deleteCharacter(@Path("id") id: String): BasicResponse

    @POST("character-sheets/batch/preview")
    suspend fun characterBatchPreview(@Body request: CharacterBatchRequest): CharacterBatchPreviewResponse

    @POST("character-sheets/batch")
    suspend fun characterBatchCreate(@Body request: CharacterBatchRequest): CharacterBatchCreateResponse

    // ---- 站点内容 ----
    @GET("rankings")
    suspend fun rankings(@Query("limit") limit: Int = 5): RankingsResponse

    @GET("site/config")
    suspend fun siteConfig(): SiteConfigResponse

    @GET("site/daily-quote")
    suspend fun dailyQuote(): DailyQuoteResponse

    @GET("guides")
    suspend fun guides(): GuidesResponse

    @GET("guides/{id}")
    suspend fun guideDetail(@Path("id") id: String): GuideDetailResponse

    @GET("changelogs")
    suspend fun changelogs(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 20,
    ): ChangelogListResponse

    @GET("changelogs/{id}")
    suspend fun changelogDetail(@Path("id") id: Long): ChangelogDetailResponse

    @GET("reports/bug")
    suspend fun bugReports(
        @Query("status") status: Int? = null,
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 12,
    ): BugReportListResponse

    @GET("reports/bug/stats")
    suspend fun bugReportStats(): BugReportStatsResponse

    @GET("reports/bug/{id}")
    suspend fun bugReportDetail(@Path("id") id: Long): BugReportDetailResponse

    @POST("reports/bug")
    suspend fun reportBug(@Body request: ReportBugRequest): BasicResponse

    // ---- 论坛报投稿 ----
    @GET("newspaper/submissions/mine")
    suspend fun mySubmissions(
        @Query("page") page: Int = 1,
        @Query("page_size") pageSize: Int = 12,
    ): NewspaperSubmissionListResponse

    @GET("newspaper/submissions/{id}")
    suspend fun mySubmission(@Path("id") id: Long): NewspaperSubmissionDetailResponse

    @POST("newspaper/submissions")
    suspend fun createSubmission(@Body request: CreateSubmissionRequest): CreateSubmissionResponse

    @PUT("newspaper/submissions/{id}")
    suspend fun updateSubmission(@Path("id") id: Long, @Body request: CreateSubmissionRequest): BasicResponse

    @POST("newspaper/submissions/{id}/withdraw")
    suspend fun withdrawSubmission(@Path("id") id: Long): BasicResponse

    // ---- 媒体 ----
    @Multipart
    @POST("media/images")
    suspend fun uploadMedia(
        @Part file: MultipartBody.Part,
        @Part("scene") scene: RequestBody? = null,
    ): MediaUploadResponse
}

