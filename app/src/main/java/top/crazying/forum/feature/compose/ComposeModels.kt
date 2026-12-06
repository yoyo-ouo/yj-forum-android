package top.crazying.forum.feature.compose

import android.content.Context
import kotlinx.serialization.Serializable
import android.net.Uri
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import top.crazying.forum.core.net.ApiException
import java.io.File
import java.time.LocalDateTime
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.DateTimeParseException
import java.util.UUID
import kotlin.random.Random

/** 编辑器本地快照：旋转/重建时恢复尚未自动保存的输入。 */
@Serializable
internal data class ComposeSnapshot(
    val title: String = "",
    val blocks: List<BodyBlock> = emptyList(),
    val target: String = "public",
    val publicCategory: String = "",
    val guildCategory: String = "",
    val scheduleEnabled: Boolean = false,
    val scheduleInput: String = "",
    val publishToken: String = "",
)

/** 发帖目标空间：公共广场或（已加入的）会馆。 */
internal enum class ComposeTarget { Public, Guild }

/** 分类项：`key` 提交给服务端，`label` 用于展示（会馆自定义分类两者相同）。 */
internal data class ComposeCategory(val key: String, val label: String)

/** 公共空间固定分类（服务端 `general/talk/question/share/creative`）。 */
internal val PUBLIC_CATEGORIES: List<ComposeCategory> = listOf(
    ComposeCategory("general", "综合"),
    ComposeCategory("talk", "闲聊"),
    ComposeCategory("question", "求助"),
    ComposeCategory("share", "分享"),
    ComposeCategory("creative", "创作"),
)

internal fun categoryLabel(key: String): String =
    PUBLIC_CATEGORIES.firstOrNull { it.key == key }?.label ?: key.ifBlank { "综合" }

internal const val TITLE_MAX_LENGTH = 100
internal const val AUTO_SAVE_DELAY_MS = 1500L

/** 与服务端一致：定时发布最早为当前时间 1 分钟后、最晚 365 天。 */
internal const val SCHEDULE_MIN_AHEAD_SECONDS = 60L
internal const val SCHEDULE_MAX_AHEAD_SECONDS = 365L * 24 * 60 * 60

/** 定时发布输入格式：本地时区的 `yyyy-MM-dd HH:mm`。 */
internal val SCHEDULE_INPUT_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")
internal const val SCHEDULE_INPUT_HINT = "yyyy-MM-dd HH:mm"

/** 编辑器正文块：段落（多行） / 小标题 / 引用 / 图片，序列化为 HTML 提交。 */
@Serializable
internal sealed interface BodyBlock {
    val id: String

    @Serializable
    data class Paragraph(override val id: String = newBlockId(), val text: String = "") : BodyBlock
    @Serializable
    data class Heading(override val id: String = newBlockId(), val text: String = "") : BodyBlock
    @Serializable
    data class Quote(override val id: String = newBlockId(), val text: String = "") : BodyBlock
    @Serializable
    data class Image(override val id: String = newBlockId(), val url: String, val alt: String = "") : BodyBlock
}

internal fun newBlockId(): String = UUID.randomUUID().toString()

internal fun codePointLength(text: String): Int = text.codePointCount(0, text.length)

/** 按码点截断（标题上限 100 字，避免代理对被拆开）。 */
internal fun String.takeCodePoints(max: Int): String {
    if (max <= 0 || isEmpty()) return ""
    if (codePointLength(this) <= max) return this
    var count = 0
    var index = 0
    while (index < length && count < max) {
        index += Character.charCount(codePointAt(index))
        count += 1
    }
    return substring(0, index)
}

/**
 * 正文 HTML 生成与解析：
 * - 纯文本先转义，空行分段（`<p>`），段内换行变 `<br>`；
 * - 小标题 `<h3>`、引用 `<blockquote>`、图片 `<img src="…" />`；
 * - 载入草稿时用 Jsoup 把旧 HTML（含 Web 端 TipTap 产物）还原成块。
 */
internal object ComposeHtml {

    private val PARAGRAPH_BREAK = Regex("\\n[ \\t]*\\n")

    fun escape(raw: String): String = buildString(raw.length) {
        for (ch in raw) {
            when (ch) {
                '&' -> append("&amp;")
                '<' -> append("&lt;")
                '>' -> append("&gt;")
                '"' -> append("&quot;")
                else -> append(ch)
            }
        }
    }

    /** 多行纯文本 → `<p>…<br>…</p>`；空行分段。 */
    fun paragraph(raw: String): String {
        val normalized = raw.replace("\r\n", "\n").replace('\r', '\n')
        val parts = normalized.split(PARAGRAPH_BREAK).map { it.trim() }.filter { it.isNotEmpty() }
        if (parts.isEmpty()) return ""
        return buildString {
            parts.forEach { part ->
                append("<p>")
                append(part.split('\n').joinToString("<br>") { line -> escape(line.trimEnd()) })
                append("</p>")
            }
        }
    }

    fun toHtml(blocks: List<BodyBlock>): String = buildString {
        blocks.forEach { block ->
            when (block) {
                is BodyBlock.Paragraph -> append(paragraph(block.text))
                is BodyBlock.Heading -> {
                    val text = block.text.trim()
                    if (text.isNotEmpty()) append("<h3>").append(escape(text)).append("</h3>")
                }
                is BodyBlock.Quote -> {
                    val inner = paragraph(block.text)
                    if (inner.isNotEmpty()) append("<blockquote>").append(inner).append("</blockquote>")
                }
                is BodyBlock.Image -> {
                    val url = block.url.trim()
                    if (url.isNotEmpty()) append("<img src=\"").append(escape(url)).append("\" />")
                }
            }
        }
    }

    /** 是否有可发布的正文（至少一个字或一张图）。 */
    fun hasContent(blocks: List<BodyBlock>): Boolean = blocks.any { block ->
        when (block) {
            is BodyBlock.Paragraph -> block.text.isNotBlank()
            is BodyBlock.Heading -> block.text.isNotBlank()
            is BodyBlock.Quote -> block.text.isNotBlank()
            is BodyBlock.Image -> block.url.isNotBlank()
        }
    }

    /** 正文字数（不含空白）。 */
    fun textLength(blocks: List<BodyBlock>): Int = blocks.sumOf { block ->
        when (block) {
            is BodyBlock.Paragraph -> block.text.count { !it.isWhitespace() }
            is BodyBlock.Heading -> block.text.count { !it.isWhitespace() }
            is BodyBlock.Quote -> block.text.count { !it.isWhitespace() }
            is BodyBlock.Image -> 0
        }
    }

    fun fromHtml(html: String?): List<BodyBlock> {
        val source = html?.trim().orEmpty()
        if (source.isEmpty()) return emptyList()
        val body = runCatching { Jsoup.parseBodyFragment(source).body() }.getOrNull()
            ?: return listOf(BodyBlock.Paragraph(text = source))
        val blocks = mutableListOf<BodyBlock>()
        appendBlocks(body.childNodes(), blocks)
        if (blocks.isEmpty()) {
            val text = body.text().trim()
            if (text.isNotEmpty()) blocks += BodyBlock.Paragraph(text = text)
        }
        return blocks
    }

    private fun appendBlocks(nodes: List<Node>, out: MutableList<BodyBlock>) {
        for (node in nodes) {
            if (node is TextNode) {
                val text = node.wholeText.replace('\u00A0', ' ').trim()
                if (text.isNotEmpty()) out += BodyBlock.Paragraph(text = text)
                continue
            }
            if (node !is Element) continue
            when (node.normalName()) {
                "p", "div", "section", "article", "header", "footer", "main", "aside", "pre" -> {
                    val text = textOf(node)
                    if (text.isNotEmpty()) out += BodyBlock.Paragraph(text = text)
                }

                "h1", "h2", "h3", "h4", "h5", "h6" -> {
                    val text = textOf(node)
                    if (text.isNotEmpty()) out += BodyBlock.Heading(text = text)
                }

                "blockquote" -> {
                    val text = textOf(node)
                    if (text.isNotEmpty()) out += BodyBlock.Quote(text = text)
                }

                "img" -> {
                    val src = node.attr("src").ifBlank { node.attr("data-src") }.trim()
                    if (src.isNotEmpty()) out += BodyBlock.Image(url = src, alt = node.attr("alt").trim())
                }

                "figure" -> {
                    node.children().forEach { child ->
                        when (child.normalName()) {
                            "img" -> {
                                val src = child.attr("src").ifBlank { child.attr("data-src") }.trim()
                                if (src.isNotEmpty()) out += BodyBlock.Image(url = src, alt = child.attr("alt").trim())
                            }

                            "figcaption" -> {
                                val text = textOf(child)
                                if (text.isNotEmpty()) out += BodyBlock.Paragraph(text = text)
                            }
                        }
                    }
                }

                "ul", "ol" -> {
                    node.children().filter { it.normalName() == "li" }.forEach { item ->
                        val text = textOf(item)
                        if (text.isNotEmpty()) out += BodyBlock.Paragraph(text = text)
                    }
                }

                "br", "hr" -> Unit
                else -> appendBlocks(node.childNodes(), out)
            }
        }
    }

    /** 取元素内文本：`<br>` 与块级子元素转成换行，保留用户原始分段。 */
    private fun textOf(element: Element): String {
        val builder = StringBuilder()
        fun walk(node: Node) {
            when (node) {
                is TextNode -> builder.append(node.wholeText)
                is Element -> when (node.normalName()) {
                    "br" -> builder.append('\n')
                    "p", "div", "li", "section" -> {
                        if (builder.isNotEmpty() && !builder.endsWith('\n')) builder.append('\n')
                        node.childNodes().forEach(::walk)
                        if (builder.isNotEmpty() && !builder.endsWith('\n')) builder.append('\n')
                    }

                    else -> node.childNodes().forEach(::walk)
                }
            }
        }
        element.childNodes().forEach(::walk)
        return builder.toString()
            .replace("\r\n", "\n")
            .replace('\u00A0', ' ')
            .split('\n')
            .joinToString("\n") { line -> line.trimEnd() }
            .trim()
            .replace(Regex("\\n{3,}"), "\n\n")
    }
}

/** 解析定时发布输入（本地时区）；非法返回 null。 */
internal fun parseScheduleInput(raw: String): OffsetDateTime? {
    val value = raw.trim()
    if (value.isEmpty()) return null
    return try {
        LocalDateTime.parse(value, SCHEDULE_INPUT_FORMAT)
            .atZone(ZoneId.systemDefault())
            .toOffsetDateTime()
    } catch (_: DateTimeParseException) {
        null
    }
}

/** 服务端 ISO 时间 → 本地 `yyyy-MM-dd HH:mm`（草稿回填用）。 */
internal fun formatScheduleInput(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return ""
    val parsed = try {
        OffsetDateTime.parse(value)
    } catch (_: Exception) {
        null
    } ?: return ""
    return parsed.atZoneSameInstant(ZoneId.systemDefault()).format(SCHEDULE_INPUT_FORMAT)
}

/** 发布幂等 token：字母数字 32 位（≤64），同一编辑器会话保持不变。 */
internal fun generatePublishToken(): String {
    val alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789"
    return buildString(32) {
        repeat(32) { append(alphabet[Random.nextInt(alphabet.length)]) }
    }
}

/** 把相册/文件选择器返回的 Uri 复制到 cacheDir，返回可直接上传的临时文件。 */
internal fun copyImageToCache(context: Context, uri: Uri, mimeType: String): File {
    val dir = File(context.cacheDir, "post_images").apply { mkdirs() }
    val file = File.createTempFile("post_", imageExtension(mimeType), dir)
    val input = context.contentResolver.openInputStream(uri)
        ?: throw ApiException(message = "无法读取所选图片，请换一张试试")
    input.use { source ->
        file.outputStream().use { target -> source.copyTo(target) }
    }
    return file
}

private fun imageExtension(mimeType: String): String = when (mimeType.lowercase()) {
    "image/png" -> ".png"
    "image/webp" -> ".webp"
    "image/gif" -> ".gif"
    "image/heic", "image/heif" -> ".heic"
    else -> ".jpg"
}
