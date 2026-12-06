package top.crazying.forum.feature.newspaper

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.background
import androidx.core.net.toUri
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.jsoup.Jsoup
import org.jsoup.nodes.Element
import org.jsoup.nodes.Node
import org.jsoup.nodes.TextNode
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjColors
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.EmbedArticleDto
import top.crazying.forum.data.remote.dto.EmbedCharacterDto
import top.crazying.forum.data.remote.dto.EmbedPostDto
import top.crazying.forum.data.remote.dto.EmbedUserDto
import top.crazying.forum.data.repository.ContentRepository

/**
 * 原生富文本：把后端 content_html（管理端/编译器产出）解析成 Compose 块，不用 WebView。
 *
 * 支持标签：p / br / hr / h1-h4 / strong / b / em / i / u / s / strike / ul / ol / li /
 * blockquote / figure / figcaption / pre / code / a / img / div；
 * div[data-embed] 渲染为静态引用卡（user / post / article / character），不响应点击。
 */

private const val LINK_TAG = "yj-rich-link"
private val EMBED_TYPES = setOf("user", "post", "article", "character")
private val WHITESPACE_RE = Regex("\\s+")

internal sealed interface RichBlock {
    data class Paragraph(val text: AnnotatedString) : RichBlock
    data class Heading(val level: Int, val text: AnnotatedString) : RichBlock
    data class ListItem(val ordered: Boolean, val index: Int, val depth: Int, val text: AnnotatedString) : RichBlock
    data class Quote(val blocks: List<RichBlock>) : RichBlock
    data class Code(val text: String, val language: String?) : RichBlock
    data class Image(val url: String, val alt: String?, val caption: AnnotatedString?) : RichBlock
    data class Caption(val text: AnnotatedString) : RichBlock
    data class EmbedNode(val type: String, val id: String) : RichBlock
    data class Placeholder(val text: String) : RichBlock
    data object Divider : RichBlock
}

private data class InlineStyle(
    val bold: Boolean = false,
    val italic: Boolean = false,
    val underline: Boolean = false,
    val strike: Boolean = false,
    val code: Boolean = false,
)

private val CONTAINER_TAGS = setOf("p", "div", "section", "article", "header", "footer", "main", "aside", "center", "address", "details", "summary")
private val INLINE_TAGS = setOf(
    "strong", "b", "em", "i", "u", "ins", "s", "strike", "del", "code", "kbd", "samp",
    "mark", "small", "sup", "sub", "span", "a", "label", "font", "big", "tt", "abbr", "time",
)

private const val MAX_DEPTH = 64

internal object RichHtmlParser {

    fun parse(html: String?, palette: YjColors): List<RichBlock> {
        if (html.isNullOrBlank()) return emptyList()
        return try {
            val body = Jsoup.parse(html).body()
            val blocks = mutableListOf<RichBlock>()
            appendMixedNodes(body.childNodes(), blocks, palette, InlineStyle(), depth = 0)
            blocks
        } catch (_: Exception) {
            val fallback = runCatching { Jsoup.parse(html).body().text() }.getOrNull()?.trim().orEmpty()
            val plain = fallback.ifBlank { html.trim() }
            if (plain.isBlank()) emptyList() else listOf(RichBlock.Paragraph(AnnotatedString(plain)))
        }
    }

    private fun appendMixedNodes(
        nodes: List<Node>,
        out: MutableList<RichBlock>,
        palette: YjColors,
        style: InlineStyle,
        depth: Int,
    ) {
        if (depth > MAX_DEPTH) {
            val text = nodes.joinToString(" ") { node ->
                when (node) {
                    is Element -> node.text()
                    is TextNode -> node.text()
                    else -> ""
                }
            }.trim()
            if (text.isNotEmpty()) out += RichBlock.Paragraph(AnnotatedString(text))
            return
        }
        val inlineRun = mutableListOf<Node>()

        fun flushInline() {
            if (inlineRun.isEmpty()) return
            val text = buildInline(inlineRun.toList(), palette, style).trimmed()
            if (text.length > 0) out += RichBlock.Paragraph(text)
            inlineRun.clear()
        }

        for (node in nodes) {
            if (node is TextNode) {
                inlineRun.add(node)
                continue
            }
            if (node !is Element) continue
            val tag = node.normalName()
            when {
                tag == "br" || tag in INLINE_TAGS -> inlineRun.add(node)

                tag in CONTAINER_TAGS -> {
                    val embedType = node.attr("data-embed").trim().lowercase()
                    val embedId = node.attr("data-id").trim()
                    flushInline()
                    if (embedType.isNotEmpty()) {
                        if (embedType in EMBED_TYPES && embedId.isNotEmpty()) {
                            out += RichBlock.EmbedNode(embedType, embedId)
                        } else {
                            out += RichBlock.Placeholder("引用内容不可用")
                        }
                    } else {
                        appendMixedNodes(node.childNodes(), out, palette, style, depth + 1)
                    }
                }

                tag.length == 2 && tag[0] == 'h' && tag[1] in '1'..'6' -> {
                    flushInline()
                    val text = buildInline(node.childNodes(), palette, style).trimmed()
                    if (text.length > 0) out += RichBlock.Heading(tag[1].digitToInt(), text)
                }

                tag == "ul" || tag == "ol" -> {
                    flushInline()
                    appendListItems(node, ordered = tag == "ol", depth = 0, out = out, palette = palette)
                }

                tag == "blockquote" -> {
                    flushInline()
                    val inner = mutableListOf<RichBlock>()
                    appendMixedNodes(node.childNodes(), inner, palette, style, depth + 1)
                    if (inner.isNotEmpty()) out += RichBlock.Quote(inner)
                }

                tag == "figure" -> {
                    flushInline()
                    appendFigure(node, out, palette, style)
                }

                tag == "figcaption" -> {
                    flushInline()
                    val text = buildInline(node.childNodes(), palette, style).trimmed()
                    if (text.length > 0) out += RichBlock.Caption(text)
                }

                tag == "pre" -> {
                    flushInline()
                    out += parsePre(node)
                }

                tag == "hr" -> {
                    flushInline()
                    out += RichBlock.Divider
                }

                tag == "img" -> {
                    flushInline()
                    appendImage(node, caption = null, out = out)
                }

                tag == "table" || tag == "thead" || tag == "tbody" || tag == "tfoot" ||
                    tag == "tr" || tag == "td" || tag == "th" || tag == "dl" || tag == "dt" || tag == "dd" -> {
                    flushInline()
                    val text = node.text().trim()
                    if (text.isNotEmpty()) out += RichBlock.Paragraph(AnnotatedString(text))
                }

                // 其余未知标签按行内内容处理，避免吞字
                else -> inlineRun.add(node)
            }
        }
        flushInline()
    }

    private fun appendListItems(
        list: Element,
        ordered: Boolean,
        depth: Int,
        out: MutableList<RichBlock>,
        palette: YjColors,
    ) {
        var index = 1
        for (child in list.children()) {
            if (child.normalName() != "li") continue
            val nested = child.children().filter { it.normalName() == "ul" || it.normalName() == "ol" }
            val inlineNodes = child.childNodes().filter { node -> nested.none { it === node } }
            val text = buildInline(inlineNodes, palette, InlineStyle()).trimmed()
            if (text.length > 0) {
                out += RichBlock.ListItem(ordered = ordered, index = index, depth = depth, text = text)
            }
            index += 1
            nested.forEach { sub ->
                appendListItems(sub, ordered = sub.normalName() == "ol", depth = depth + 1, out = out, palette = palette)
            }
        }
    }

    private fun appendFigure(figure: Element, out: MutableList<RichBlock>, palette: YjColors, style: InlineStyle) {
        val images = figure.select("img")
        val captionEl = figure.selectFirst("figcaption")
        val caption = captionEl?.let {
            buildInline(it.childNodes(), palette, style).trimmed().takeIf { text -> text.length > 0 }
        }
        if (images.isEmpty()) {
            if (caption != null) out += RichBlock.Caption(caption)
            return
        }
        images.forEachIndexed { index, img ->
            appendImage(img, caption = if (index == images.size - 1) caption else null, out = out)
        }
    }

    private fun appendImage(img: Element, caption: AnnotatedString?, out: MutableList<RichBlock>) {
        val src = img.attr("src").ifBlank { img.attr("data-src") }.trim()
        val alt = img.attr("alt").trim().takeIf { it.isNotEmpty() }
        if (src.isEmpty()) {
            if (caption != null) out += RichBlock.Caption(caption)
            return
        }
        out += RichBlock.Image(url = src, alt = alt, caption = caption)
    }

    private fun parsePre(pre: Element): RichBlock {
        val codeEl = pre.children().firstOrNull { it.normalName() == "code" }
        val source = (codeEl ?: pre).wholeText()
        val text = source.trim('\n').trimEnd()
        val language = languageOf(codeEl ?: pre) ?: languageOf(pre)
        return RichBlock.Code(text = text, language = language)
    }

    private fun languageOf(element: Element): String? {
        val classes = element.className().trim()
        if (classes.isEmpty()) return null
        val tokens = classes.split(WHITESPACE_RE)
        val language = tokens.firstOrNull { it.startsWith("language-") }?.removePrefix("language-")
            ?: tokens.firstOrNull { it.startsWith("brush:") }?.removePrefix("brush:")
        return language?.trim()?.takeIf { it.isNotEmpty() }
    }

    private fun buildInline(nodes: List<Node>, palette: YjColors, style: InlineStyle): AnnotatedString {
        val builder = AnnotatedString.Builder()
        appendInline(builder, nodes, palette, style)
        return builder.toAnnotatedString()
    }

    private fun appendInline(
        builder: AnnotatedString.Builder,
        nodes: List<Node>,
        palette: YjColors,
        style: InlineStyle,
    ) {
        for (node in nodes) {
            if (node is TextNode) {
                val text = normalizeWhitespace(node.getWholeText())
                if (text.isNotEmpty()) {
                    builder.withStyle(style.toSpanStyle(palette)) { builder.append(text) }
                }
                continue
            }
            if (node !is Element) continue
            when (node.normalName()) {
                "br" -> builder.append("\n")
                "strong", "b" -> withStyle(builder, node, palette, style.copy(bold = true))
                "em", "i" -> withStyle(builder, node, palette, style.copy(italic = true))
                "u", "ins" -> withStyle(builder, node, palette, style.copy(underline = true))
                "s", "strike", "del" -> withStyle(builder, node, palette, style.copy(strike = true))
                "code", "kbd", "samp", "tt" -> withStyle(builder, node, palette, style.copy(code = true))
                "a" -> appendLink(builder, node, palette, style)
                "img" -> {
                    val alt = node.attr("alt").trim()
                    if (alt.isNotEmpty()) builder.withStyle(style.toSpanStyle(palette)) { builder.append(alt) }
                }
                else -> appendInline(builder, node.childNodes(), palette, style)
            }
        }
    }

    private fun withStyle(
        builder: AnnotatedString.Builder,
        element: Element,
        palette: YjColors,
        style: InlineStyle,
    ) {
        appendInline(builder, element.childNodes(), palette, style)
    }

    private fun appendLink(
        builder: AnnotatedString.Builder,
        element: Element,
        palette: YjColors,
        style: InlineStyle,
    ) {
        val href = element.attr("href").trim()
        val start = builder.length
        builder.withStyle(SpanStyle(color = palette.primary, textDecoration = TextDecoration.Underline)) {
            appendInline(builder, element.childNodes(), palette, style)
        }
        val end = builder.length
        if (href.isNotEmpty() && end > start) {
            builder.addStringAnnotation(LINK_TAG, href, start, end)
        }
    }

    private fun InlineStyle.toSpanStyle(palette: YjColors): SpanStyle {
        val decorations = buildList {
            if (underline) add(TextDecoration.Underline)
            if (strike) add(TextDecoration.LineThrough)
        }
        var span = SpanStyle(
            fontWeight = if (bold) FontWeight.Bold else null,
            fontStyle = if (italic) androidx.compose.ui.text.font.FontStyle.Italic else null,
            textDecoration = if (decorations.isEmpty()) null else TextDecoration.combine(decorations),
        )
        if (code) {
            span = span.copy(fontFamily = FontFamily.Monospace, background = palette.surfaceAlt, fontSize = 13.sp)
        }
        return span
    }

    private fun normalizeWhitespace(raw: String): String =
        raw.replace('\u00A0', ' ').replace(WHITESPACE_RE, " ")

    private fun AnnotatedString.trimmed(): AnnotatedString {
        if (length == 0) return this
        var start = 0
        var end = length
        while (start < end && this[start].isWhitespace()) start++
        while (end > start && this[end - 1].isWhitespace()) end--
        if (start == 0 && end == length) return this
        return subSequence(start, end)
    }
}

private sealed interface EmbedData {
    data class User(val dto: EmbedUserDto) : EmbedData
    data class Post(val dto: EmbedPostDto) : EmbedData
    data class Article(val dto: EmbedArticleDto) : EmbedData
    data class Character(val dto: EmbedCharacterDto) : EmbedData
}

private fun embedKey(type: String, id: String): String = "$type:$id"

private const val EMBED_BATCH_LIMIT = 30

private suspend fun loadEmbedData(
    repository: ContentRepository,
    nodes: List<RichBlock.EmbedNode>,
): Map<String, EmbedData> {
    val result = mutableMapOf<String, EmbedData>()
    val userChunks = nodes.filter { it.type == "user" }.map { it.id }.distinct().chunked(EMBED_BATCH_LIMIT)
    val postChunks = nodes.filter { it.type == "post" }.map { it.id }.distinct().chunked(EMBED_BATCH_LIMIT)
    val articleChunks = nodes.filter { it.type == "article" }.map { it.id }.distinct().chunked(EMBED_BATCH_LIMIT)
    val characterChunks = nodes.filter { it.type == "character" }.map { it.id }.distinct().chunked(EMBED_BATCH_LIMIT)
    val rounds = maxOf(userChunks.size, postChunks.size, articleChunks.size, characterChunks.size)
    for (round in 0 until rounds) {
        val users = userChunks.getOrNull(round).orEmpty()
        val posts = postChunks.getOrNull(round).orEmpty()
        val articles = articleChunks.getOrNull(round).orEmpty()
        val characters = characterChunks.getOrNull(round).orEmpty()
        if (users.isEmpty() && posts.isEmpty() && articles.isEmpty() && characters.isEmpty()) continue
        val response = try {
            repository.embeds(users = users, posts = posts, articles = articles, characters = characters)
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            continue
        }
        response.users.forEach { result[embedKey("user", it.id)] = EmbedData.User(it) }
        response.posts.forEach { result[embedKey("post", it.id)] = EmbedData.Post(it) }
        response.articles.forEach { result[embedKey("article", it.id)] = EmbedData.Article(it) }
        response.characters.forEach { result[embedKey("character", it.id)] = EmbedData.Character(it) }
    }
    return result
}

private fun collectEmbeds(blocks: List<RichBlock>): List<RichBlock.EmbedNode> {
    val out = LinkedHashMap<String, RichBlock.EmbedNode>()
    fun walk(list: List<RichBlock>) {
        for (block in list) {
            when (block) {
                is RichBlock.EmbedNode -> out.putIfAbsent(embedKey(block.type, block.id), block)
                is RichBlock.Quote -> walk(block.blocks)
                else -> Unit
            }
        }
    }
    walk(blocks)
    return out.values.toList()
}

@Composable
fun RichText(
    html: String?,
    contentRepository: ContentRepository,
    modifier: Modifier = Modifier,
) {
    val palette = YjDesign.colors
    val parsed by produceState<List<RichBlock>?>(initialValue = null, html, palette) {
        value = withContext(Dispatchers.Default) { RichHtmlParser.parse(html, palette) }
    }
    val blocks = parsed ?: return
    if (blocks.isEmpty()) return

    val embedNodes = remember(blocks) { collectEmbeds(blocks) }
    var embedData by remember(blocks) { mutableStateOf<Map<String, EmbedData>>(emptyMap()) }
    LaunchedEffect(embedNodes) {
        if (embedNodes.isNotEmpty()) {
            embedData = loadEmbedData(contentRepository, embedNodes)
        }
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        blocks.forEach { block -> RichBlockView(block = block, embedData = embedData) }
    }
}

@Composable
private fun RichBlockView(block: RichBlock, embedData: Map<String, EmbedData>) {
    val palette = YjDesign.colors
    when (block) {
        is RichBlock.Paragraph -> RichAnnotatedText(text = block.text, style = bodyStyle(palette))
        is RichBlock.Heading -> RichAnnotatedText(text = block.text, style = headingStyle(block.level, palette))
        is RichBlock.ListItem -> Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = (block.depth * 16).dp),
        ) {
            YjText(
                text = if (block.ordered) "${block.index}." else "·",
                style = bodyStyle(palette),
                color = palette.textTertiary,
                modifier = Modifier.width(block.depth.let { if (block.ordered) 26.dp else 18.dp }),
                maxLines = 1,
            )
            RichAnnotatedText(
                text = block.text,
                style = bodyStyle(palette),
                modifier = Modifier.weight(1f),
            )
        }

        is RichBlock.Quote -> QuoteBlock(blocks = block.blocks, embedData = embedData)
        is RichBlock.Code -> CodeBlock(code = block.text)
        is RichBlock.Image -> RichImageBlock(block = block)
        is RichBlock.Caption -> RichAnnotatedText(
            text = block.text,
            style = captionStyle(palette),
            modifier = Modifier.fillMaxWidth(),
            textAlign = TextAlign.Center,
        )

        is RichBlock.EmbedNode -> EmbedBlockView(node = block, data = embedData)
        is RichBlock.Placeholder -> EmbedPlaceholder(block.text)
        RichBlock.Divider -> YjDivider()
    }
}

@Composable
private fun RichAnnotatedText(
    text: AnnotatedString,
    style: TextStyle,
    modifier: Modifier = Modifier,
    textAlign: TextAlign? = null,
) {
    if (text.length == 0) return
    val context = LocalContext.current
    var layout by remember(text) { mutableStateOf<TextLayoutResult?>(null) }
    BasicText(
        text = text,
        modifier = modifier.pointerInput(text) {
            detectTapGestures { position ->
                val result = layout ?: return@detectTapGestures
                val offset = result.getOffsetForPosition(position).coerceIn(0, text.length - 1)
                val link = text.getStringAnnotations(LINK_TAG, offset, offset + 1).firstOrNull()?.item
                if (link != null) openExternalLink(context, link)
            }
        },
        style = style.copy(textAlign = textAlign ?: TextAlign.Unspecified),
        onTextLayout = { layout = it },
    )
}

private fun openExternalLink(context: Context, rawUrl: String) {
    val url = rawUrl.trim()
    val external = url.startsWith("http://", ignoreCase = true) || url.startsWith("https://", ignoreCase = true)
    if (!external) return // /users/... 等站内提及只保留样式，本期不跳转
    try {
        context.startActivity(
            Intent(Intent.ACTION_VIEW, url.toUri()).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
    } catch (_: Exception) {
        // 未安装浏览器或 URI 非法：静默忽略，不影响正文阅读
    }
}

@Composable
private fun QuoteBlock(blocks: List<RichBlock>, embedData: Map<String, EmbedData>) {
    val palette = YjDesign.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(palette.surfaceAlt)
            .drawBehind {
                drawRect(
                    color = palette.primary.copy(alpha = 0.5f),
                    topLeft = Offset.Zero,
                    size = Size(3.dp.toPx(), size.height),
                )
            }
            .padding(start = 14.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        blocks.forEach { child -> RichBlockView(block = child, embedData = embedData) }
    }
}

@Composable
private fun CodeBlock(code: String) {
    val palette = YjDesign.colors
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(palette.surfaceAlt)
            .padding(12.dp),
    ) {
        BasicText(
            text = code,
            style = TextStyle(
                color = palette.textPrimary,
                fontFamily = FontFamily.Monospace,
                fontSize = 13.sp,
                lineHeight = 19.sp,
            ),
        )
    }
}

@Composable
private fun RichImageBlock(block: RichBlock.Image) {
    val palette = YjDesign.colors
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        val url = resolveMediaUrl(block.url)
        if (url == null) {
            RichPlaceholderBox(block.alt ?: "图片不可用")
        } else {
            var ratio by remember(url) { mutableFloatStateOf(1.6f) }
            var failed by remember(url) { mutableStateOf(false) }
            if (failed) {
                RichPlaceholderBox(block.alt ?: "图片加载失败")
            } else {
                AsyncImage(
                    model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
                    contentDescription = block.alt,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(ratio)
                        .clip(YjDesign.shapes.cardSmall),
                    contentScale = ContentScale.FillWidth,
                    onSuccess = { state ->
                        val size = state.painter.intrinsicSize
                        if (size.width.isFinite() && size.height.isFinite() && size.width > 0f && size.height > 0f) {
                            ratio = (size.width / size.height).coerceIn(0.3f, 3.2f)
                        }
                    },
                    onError = { failed = true },
                )
            }
        }
        block.caption?.let { caption ->
            RichAnnotatedText(
                text = caption,
                style = captionStyle(palette),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
private fun RichPlaceholderBox(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(72.dp)
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surfaceAlt),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = text,
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 2,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 16.dp),
        )
    }
}

@Composable
private fun EmbedPlaceholder(text: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surfaceAlt)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .clip(YjDesign.shapes.cardSmall)
                .background(YjDesign.colors.primarySoft),
            contentAlignment = Alignment.Center,
        ) {
            YjIcon(type = YjIconType.Journal, size = 15.dp, color = YjDesign.colors.primary)
        }
        YjText(
            text = text,
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun EmbedBlockView(node: RichBlock.EmbedNode, data: Map<String, EmbedData>) {
    when (val resolved = data[embedKey(node.type, node.id)]) {
        is EmbedData.User -> UserEmbedCard(resolved.dto)
        is EmbedData.Post -> PostEmbedCard(resolved.dto)
        is EmbedData.Article -> ArticleEmbedCard(resolved.dto)
        is EmbedData.Character -> CharacterEmbedCard(resolved.dto)
        null -> EmbedPlaceholder("引用卡片")
    }
}

@Composable
private fun EmbedShell(content: @Composable RowScope.() -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surfaceAlt)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        content = content,
    )
}

@Composable
private fun EmbedIcon(type: YjIconType) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.primarySoft),
        contentAlignment = Alignment.Center,
    ) {
        YjIcon(type = type, size = 17.dp, color = YjDesign.colors.primary)
    }
}

@Composable
private fun UserEmbedCard(user: EmbedUserDto) {
    val palette = YjDesign.colors
    EmbedShell {
        YjAvatar(
            url = resolveMediaUrl(user.avatar),
            name = user.name,
            size = YjSizes.avatarMd,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjText(
                    text = user.name.ifBlank { "匿名用户" },
                    style = YjDesign.typography.bodyStrong,
                    color = palette.textPrimary,
                    maxLines = 1,
                )
                user.guild?.name?.takeIf { it.isNotBlank() }?.let { guildName ->
                    YjChip(text = guildName)
                }
            }
            if (user.prefix.isNotBlank()) {
                YjText(text = user.prefix, style = YjDesign.typography.label, color = palette.textTertiary, maxLines = 1)
            }
            if (user.intro.isNotBlank()) {
                YjText(
                    text = user.intro,
                    style = YjDesign.typography.caption,
                    color = palette.textSecondary,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
private fun PostEmbedCard(post: EmbedPostDto) {
    val palette = YjDesign.colors
    EmbedShell {
        EmbedIcon(YjIconType.Post)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            YjText(
                text = post.title.ifBlank { "无标题帖子" },
                style = YjDesign.typography.bodyStrong,
                color = palette.textPrimary,
                maxLines = 2,
            )
            YjText(
                text = embedMeta(listOf(post.userName, post.category, formatDate(post.createdAt))),
                style = YjDesign.typography.caption,
                color = palette.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ArticleEmbedCard(article: EmbedArticleDto) {
    val palette = YjDesign.colors
    EmbedShell {
        EmbedIcon(YjIconType.Journal)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            YjText(
                text = article.title.ifBlank { "无标题文章" },
                style = YjDesign.typography.bodyStrong,
                color = palette.textPrimary,
                maxLines = 2,
            )
            YjText(
                text = embedMeta(listOf(article.authorName, article.guildName, formatDate(article.createdAt))),
                style = YjDesign.typography.caption,
                color = palette.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun CharacterEmbedCard(character: EmbedCharacterDto) {
    val palette = YjDesign.colors
    EmbedShell {
        YjAvatar(
            url = resolveMediaUrl(character.avatar),
            name = character.name,
            size = YjSizes.avatarMd,
        )
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjText(
                    text = character.name.ifBlank { "未命名角色" },
                    style = YjDesign.typography.bodyStrong,
                    color = palette.textPrimary,
                    maxLines = 1,
                )
                if (character.title.isNotBlank()) {
                    YjChip(text = character.title)
                }
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                YjIcon(type = YjIconType.Like, size = 12.dp, color = palette.textTertiary)
                YjText(
                    text = formatCount(character.likeCount),
                    style = YjDesign.typography.label,
                    color = palette.textTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

private fun embedMeta(parts: List<String>): String =
    parts.map { it.trim() }.filter { it.isNotEmpty() && it != "—" }.joinToString(" · ")

private fun bodyStyle(palette: YjColors): TextStyle = TextStyle(
    color = palette.textPrimary,
    fontSize = 15.sp,
    lineHeight = 28.5.sp,
)

private fun captionStyle(palette: YjColors): TextStyle = TextStyle(
    color = palette.textTertiary,
    fontSize = 12.sp,
    lineHeight = 18.sp,
)

private fun headingStyle(level: Int, palette: YjColors): TextStyle {
    val size = when (level) {
        1 -> 24.sp
        2 -> 21.sp
        3 -> 18.sp
        else -> 16.sp
    }
    val lineHeight = when (level) {
        1 -> 34.sp
        2 -> 30.sp
        3 -> 26.sp
        else -> 24.sp
    }
    return TextStyle(
        color = palette.textPrimary,
        fontSize = size,
        fontWeight = FontWeight.SemiBold,
        lineHeight = lineHeight,
    )
}
