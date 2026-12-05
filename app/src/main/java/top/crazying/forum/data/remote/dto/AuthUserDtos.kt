package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class LoginRequest(
    val name: String,
    val password: String,
    val remember: Boolean = true,
    val grant: String? = null,
)

@Serializable
data class LoginResponse(
    val success: Boolean = false,
    val id: String = "",
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class RegisterRequest(
    val name: String,
    val email: String,
    val password: String,
    val code: String,
    val grant: String? = null,
)

@Serializable
data class SendCodeRequest(val email: String, val grant: String? = null)

@Serializable
data class ResetLinkRequest(val email: String, val grant: String? = null)

@Serializable
data class BasicResponse(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    val id: String? = null,
)

@Serializable
data class UserDto(
    val id: String = "",
    val name: String = "",
    val avatar: String = "",
    val email: String = "",
    val gender: Int = 0,
    val age: String = "",
    val intro: String = "",
    val region: String = "",
    val spirit: Int = 0,
    @SerialName("last_sign_in") val lastSignIn: String = "",
    val prefix: String = "",
    @SerialName("email_verified") val emailVerified: Int = 0,
    @SerialName("created_at") val createdAt: String? = null,
)

@Serializable
data class GuildMembershipDto(
    val id: Long = 0,
    val uuid: String = "",
    val slug: String = "",
    val name: String = "",
    @SerialName("theme_color") val themeColor: String = "",
    @SerialName("is_leader") val isLeader: Boolean = false,
)

@Serializable
data class MeResponse(
    val success: Boolean = false,
    val code: String? = null,
    val message: String? = null,
    val user: UserDto? = null,
    val guild: GuildMembershipDto? = null,
    @SerialName("is_leader") val isLeader: Boolean = false,
)

@Serializable
data class CaptchaConfigResponse(
    val success: Boolean = false,
    val enabled: Boolean = false,
    @SerialName("app_enabled") val appEnabled: Boolean = false,
    val algorithm: String = "",
    val cost: Int = 0,
)

@Serializable
data class CaptchaChallengeResponse(
    val success: Boolean = false,
    val challenge: String = "",
    val timestamp: Long = 0,
    @SerialName("expires_in") val expiresIn: Int = 0,
    val message: String? = null,
)

@Serializable
data class CaptchaVerifyRequest(
    val challenge: String,
    val timestamp: Long,
    val signature: String,
)

@Serializable
data class CaptchaVerifyResponse(
    val success: Boolean = false,
    val grant: String = "",
    @SerialName("expires_in") val expiresIn: Int = 0,
    val message: String? = null,
)

@Serializable
data class StatsDto(
    @SerialName("post_count") val postCount: Int = 0,
    @SerialName("total_likes") val totalLikes: Int = 0,
    @SerialName("total_views") val totalViews: Int = 0,
)

@Serializable
data class FollowStatsDto(
    @SerialName("following_count") val followingCount: Int = 0,
    @SerialName("follower_count") val followerCount: Int = 0,
)

@Serializable
data class UserProfileResponse(
    val success: Boolean = false,
    val message: String? = null,
    val user: UserDto? = null,
    val stats: StatsDto? = null,
    @SerialName("follow_stats") val followStats: FollowStatsDto? = null,
    @SerialName("is_following") val isFollowing: Boolean = false,
    @SerialName("is_self") val isSelf: Boolean = false,
    val guild: GuildMembershipDto? = null,
    @SerialName("is_leader") val isLeader: Boolean = false,
)

@Serializable
data class CommentsTotalResponse(
    val success: Boolean = false,
    val total: Int = 0,
    val message: String? = null,
)

@Serializable
data class SignInData(
    val spirit: Int = 0,
    @SerialName("last_sign_in") val lastSignIn: String = "",
)

@Serializable
data class SignInResponse(
    val success: Boolean = false,
    val data: SignInData? = null,
    val message: String? = null,
)

@Serializable
data class AvatarUploadResponse(
    val success: Boolean = false,
    val avatar: String = "",
    val message: String? = null,
)

@Serializable
data class UpdateProfileRequest(
    @SerialName("Name") val name: String? = null,
    val gender: Int? = null,
    val age: String? = null,
    val intro: String? = null,
    val region: String? = null,
    val avatar: String? = null,
)
