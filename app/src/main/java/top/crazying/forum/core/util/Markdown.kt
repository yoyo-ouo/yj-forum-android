package top.crazying.forum.core.util

/**
 * 轻量 Markdown → HTML：支持标题、粗体/斜体/删除线/行内代码、链接、图片、
 * 无序/有序列表、引用、代码块与段落。用于历史 markdown 文章/指南。
 */
fun markdownToHtml(markdown: String): String {
    val lines = markdown.replace("\r\n", "\n").replace('\r', '\n').split('\n')
    val out = StringBuilder()
    val paragraph = mutableListOf<String>()
    var list: String? = null
    var quote = false
    var codeBlock = false
    val code = StringBuilder()

    fun closeList() {
        val current = list ?: return
        out.append("</").append(current).append(">")
        list = null
    }

    fun closeQuote() {
        if (quote) {
            out.append("</blockquote>")
            quote = false
        }
    }

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) {
            out.append("<p>").append(inlineMarkdown(paragraph.joinToString("<br>"))).append("</p>")
            paragraph.clear()
        }
    }

    fun closeBlocks() {
        flushParagraph()
        closeList()
        closeQuote()
    }

    for (rawLine in lines) {
        val line = rawLine.trimEnd()
        if (line.trimStart().startsWith("```")) {
            if (codeBlock) {
                out.append("<pre><code>").append(escapeHtml(code.toString().trimEnd('\n'))).append("</code></pre>")
                code.clear()
                codeBlock = false
            } else {
                closeBlocks()
                codeBlock = true
            }
            continue
        }
        if (codeBlock) {
            code.append(line).append('\n')
            continue
        }
        val trimmed = line.trim()
        if (trimmed.isEmpty()) {
            closeBlocks()
            continue
        }
        val heading = Regex("^(#{1,6})\\s+(.*)$").find(trimmed)
        if (heading != null) {
            closeBlocks()
            val level = heading.groupValues[1].length
            out.append("<h").append(level).append(">")
                .append(inlineMarkdown(heading.groupValues[2]))
                .append("</h").append(level).append(">")
            continue
        }
        if (trimmed.startsWith("> ") || trimmed == ">") {
            flushParagraph()
            closeList()
            if (!quote) {
                out.append("<blockquote>")
                quote = true
            }
            val text = trimmed.removePrefix(">").trim()
            if (text.isNotEmpty()) out.append("<p>").append(inlineMarkdown(text)).append("</p>")
            continue
        }
        val bullet = Regex("^[-*+]\\s+(.*)$").find(trimmed)
        if (bullet != null) {
            flushParagraph()
            closeQuote()
            if (list != "ul") {
                closeList()
                out.append("<ul>")
                list = "ul"
            }
            out.append("<li>").append(inlineMarkdown(bullet.groupValues[1])).append("</li>")
            continue
        }
        val ordered = Regex("^\\d+\\.\\s+(.*)$").find(trimmed)
        if (ordered != null) {
            flushParagraph()
            closeQuote()
            if (list != "ol") {
                closeList()
                out.append("<ol>")
                list = "ol"
            }
            out.append("<li>").append(inlineMarkdown(ordered.groupValues[1])).append("</li>")
            continue
        }
        closeList()
        closeQuote()
        paragraph += trimmed
    }
    if (codeBlock) {
        out.append("<pre><code>").append(escapeHtml(code.toString().trimEnd('\n'))).append("</code></pre>")
    }
    closeBlocks()
    return out.toString()
}

private fun inlineMarkdown(raw: String): String {
    var text = escapeHtml(raw)
    text = Regex("`([^`]+)`").replace(text) { "<code>${it.groupValues[1]}</code>" }
    text = Regex("!\\[([^]]*)]\\(([^)]+)\\)").replace(text) { "<img src=\"${it.groupValues[2]}\" alt=\"${it.groupValues[1]}\" />" }
    text = Regex("\\[([^]]+)]\\(([^)]+)\\)").replace(text) { "<a href=\"${it.groupValues[2]}\">${it.groupValues[1]}</a>" }
    text = Regex("\\*\\*([^*]+)\\*\\*").replace(text) { "<strong>${it.groupValues[1]}</strong>" }
    text = Regex("__([^_]+)__").replace(text) { "<strong>${it.groupValues[1]}</strong>" }
    text = Regex("~~([^~]+)~~").replace(text) { "<s>${it.groupValues[1]}</s>" }
    text = Regex("(?<!\\*)\\*([^*\\n]+)\\*(?!\\*)").replace(text) { "<em>${it.groupValues[1]}</em>" }
    text = Regex("(?<!_)_([^_\\n]+)_(?!_)").replace(text) { "<em>${it.groupValues[1]}</em>" }
    return text
}

private fun escapeHtml(raw: String): String = buildString(raw.length + 16) {
    raw.forEach { ch ->
        when (ch) {
            '&' -> append("&amp;")
            '<' -> append("&lt;")
            '>' -> append("&gt;")
            '"' -> append("&quot;")
            else -> append(ch)
        }
    }
}
