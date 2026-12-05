package top.crazying.forum.core.util

import androidx.compose.ui.graphics.Color
import top.crazying.forum.BuildConfig
import java.time.Duration
import java.time.Instant
import java.time.LocalDate
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private const val FALLBACK_COLOR = 0xFF6A8C89

fun parseHexColor(raw: String?, fallback: Long = FALLBACK_COLOR): Color {
    val text = raw?.trim().orEmpty().removePrefix("#")
    if (text.length != 6 && text.length != 8) return Color(fallback)
    return try {
        val value = if (text.length == 8) text.toLong(16) else ("FF" + text).toLong(16)
        Color(value)
    } catch (_: NumberFormatException) {
        Color(fallback)
    }
}

private val API_ORIGIN: String by lazy {
    val base = BuildConfig.API_BASE_URL
    val idx = base.indexOf("/ov2/api")
    if (idx >= 0) base.substring(0, idx) else base.trimEnd('/')
}

/** 把服务端返回的头像/媒体/相对路径统一解析为可加载的绝对 URL。 */
fun resolveMediaUrl(raw: String?): String? {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return null
    if (value.startsWith("http://") || value.startsWith("https://")) return value
    if (value.startsWith("/")) return API_ORIGIN + value
    if (value.matches(Regex("^MD[A-Za-z0-9]{8,62}$"))) return BuildConfig.API_BASE_URL + "media/" + value
    return API_ORIGIN + "/" + value
}

fun guildLogoUrl(logoFileId: String?, hasLogo: Boolean): String? {
    if (!hasLogo) return null
    return resolveMediaUrl(logoFileId)
}

private fun parseInstant(raw: String?): Instant? {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return null
    return try {
        Instant.parse(value)
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(value).toInstant()
        } catch (_: Exception) {
            null
        }
    }
}

fun timeAgo(raw: String?): String {
    val instant = parseInstant(raw) ?: return ""
    val seconds = Duration.between(instant, Instant.now()).seconds.coerceAtLeast(0)
    return when {
        seconds < 60 -> "刚刚"
        seconds < 3600 -> "${seconds / 60} 分钟前"
        seconds < 86_400 -> "${seconds / 3600} 小时前"
        seconds < 86_400 * 7 -> "${seconds / 86_400} 天前"
        else -> formatDate(raw)
    }
}

fun formatDate(raw: String?): String {
    val instant = parseInstant(raw) ?: return "—"
    val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    return "%d-%02d-%02d".format(date.year, date.monthValue, date.dayOfMonth)
}

fun formatDateCn(raw: String?): String {
    val instant = parseInstant(raw) ?: return "—"
    val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    return "${date.year} 年 ${date.monthValue} 月 ${date.dayOfMonth} 日"
}

fun formatCount(value: Int): String = when {
    value >= 10_000 -> "%.1f".format(value / 10_000f).removeSuffix(".0") + "w"
    value >= 1_000 -> "%.1f".format(value / 1_000f).removeSuffix(".0") + "k"
    else -> value.toString()
}

fun formatSize(bytes: Long): String {
    if (bytes <= 0) return "—"
    val mb = bytes / 1024.0 / 1024.0
    return if (mb >= 1) "%.1f MB".format(mb) else "%.0f KB".format(bytes / 1024.0)
}

fun formatRelativeDay(raw: String?): String {
    val instant = parseInstant(raw) ?: return "—"
    val date = instant.atZone(ZoneId.systemDefault()).toLocalDate()
    val today = LocalDate.now()
    return when {
        date == today -> "今天"
        date == today.minusDays(1) -> "昨天"
        else -> date.format(DateTimeFormatter.ofPattern("M 月 d 日"))
    }
}
