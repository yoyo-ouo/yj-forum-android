package top.crazying.forum.domain.model

data class Guild(
    val id: Long,
    val slug: String,
    val name: String,
    val intro: String,
    val themeColor: String,
    val memberCount: Int,
)
