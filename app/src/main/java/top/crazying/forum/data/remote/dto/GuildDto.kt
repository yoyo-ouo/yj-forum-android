package top.crazying.forum.data.remote.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import top.crazying.forum.domain.model.Guild

@Serializable
data class GuildsResponse(
    val guilds: List<GuildDto> = emptyList(),
    val success: Boolean = true,
    val code: String? = null,
    val message: String? = null,
)

@Serializable
data class GuildDto(
    val id: Long,
    val uuid: String = "",
    val slug: String,
    val name: String,
    val intro: String = "",
    @SerialName("theme_color") val themeColor: String = "#3F5F5C",
    @SerialName("member_count") val memberCount: Int = 0,
)

fun GuildDto.toDomain(): Guild = Guild(
    id = id,
    slug = slug.ifBlank { uuid },
    name = name,
    intro = intro,
    themeColor = themeColor,
    memberCount = memberCount,
)
