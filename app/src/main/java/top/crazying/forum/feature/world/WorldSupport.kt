package top.crazying.forum.feature.world

import org.jsoup.Jsoup

internal const val WORLD_PAGE_SIZE = 50
internal const val WORLD_MAX_CHARS = 2000
internal const val WORLD_POLL_INTERVAL_MS = 5_000L

internal fun Throwable.worldErrorText(): String =
    message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试"

/** 纯文本 → 服务端可净化的简单富文本（保留换行，转义 HTML 特殊字符）。 */
internal fun worldPlainToHtml(raw: String): String {
    val escaped = raw.trim()
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
    return "<p>" + escaped.replace("\r\n", "\n").replace("\n", "<br>") + "</p>"
}

/** 按码点计数（Emoji 不会算成 2 个字）。 */
internal fun worldCodePointLength(text: String): Int = text.codePointCount(0, text.length)

/** 气泡用的轻量 HTML → 纯文本（保留换行；图片/链接不展开）。 */
internal fun worldHtmlToPlainText(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return ""
    if ('<' !in value) return value
    return try {
        val document = Jsoup.parse(value)
        document.select("br").append("\\n")
        document.select("p").prepend("\\n\\n")
        document.select("div").prepend("\\n")
        document.select("li").prepend("• ")
        document.body().text()
            .replace("\\n", "\n")
            .replace(Regex("[ \\t]+\\n"), "\n")
            .replace(Regex("\\n{3,}"), "\n\n")
            .trim()
    } catch (_: Exception) {
        value
    }
}
