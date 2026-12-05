package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.crazying.forum.domain.model.Guild

@Serializable
data class GuildsResponse(
    val guilds: List<GuildDto> = emptyList(),
    val success: Boolean = true,
)

@Serializable
data class GuildDto(
    val id: Long = 0,
    val uuid: String = "",
    val slug: String = "",
    val name: String = "",
    val intro: String = "",
    @SerialName("theme_color") val themeColor: String = "#6A8C89",
    @SerialName("member_count") val memberCount: Int = 0,
    @SerialName("has_logo") val hasLogo: Boolean = false,
)

fun GuildDto.toDomain(): Guild = Guild(
    id = id,
    slug = slug.ifBlank { uuid },
    name = name,
    intro = intro,
    themeColor = themeColor,
    memberCount = memberCount,
)
