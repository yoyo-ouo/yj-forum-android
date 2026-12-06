package top.crazying.forum.feature.messages

import org.jsoup.Jsoup
import top.crazying.forum.data.remote.dto.CommentMessageDto
import top.crazying.forum.data.remote.dto.LikeMessageDto
import top.crazying.forum.data.remote.dto.MentionMessageDto
import top.crazying.forum.data.remote.dto.SystemMessageDto
import java.time.Instant
import java.time.OffsetDateTime

/** 消息中心顶部页签；「私信」只有入口卡片，不参与通知分页。 */
internal enum class MessageTab(val label: String, val categories: List<String>) {
    All("全部", listOf("likes", "comments", "mentions", "system")),
    Likes("点赞", listOf("likes")),
    Comments("评论", listOf("comments")),
    Mentions("提及", listOf("mentions")),
    System("系统", listOf("system")),
    Chat("私信", emptyList()),
}

/** 四类通知统一后的列表条目（全部页签按时间倒序混排）。 */
internal sealed interface MessageFeedItem {
    val key: String
    val category: String
    val createdAt: String?

    data class Like(val dto: LikeMessageDto) : MessageFeedItem {
        override val key: String
            get() = dto.id.takeIf { it.isNotBlank() }?.let { "like:$it" }
                ?: "like:${dto.targetType}:${dto.targetId}:${dto.actor?.id.orEmpty()}:${dto.createdAt.orEmpty()}"
        override val category: String get() = "likes"
        override val createdAt: String? get() = dto.createdAt
    }

    data class Comment(val dto: CommentMessageDto) : MessageFeedItem {
        override val key: String get() = "comment:${dto.commentId.ifBlank { dto.id }}"
        override val category: String get() = "comments"
        override val createdAt: String? get() = dto.createdAt
    }

    data class Mention(val dto: MentionMessageDto) : MessageFeedItem {
        override val key: String get() = "mention:${dto.id}"
        override val category: String get() = "mentions"
        override val createdAt: String? get() = dto.createdAt
    }

    data class System(val dto: SystemMessageDto) : MessageFeedItem {
        override val key: String get() = "system:${dto.id}:${dto.type}:${dto.createdAt.orEmpty()}"
        override val category: String get() = "system"
        override val createdAt: String? get() = dto.createdAt
    }
}

internal val MessageFeedItem.kindLabel: String
    get() = when (this) {
        is MessageFeedItem.Like -> "赞"
        is MessageFeedItem.Comment -> "评论"
        is MessageFeedItem.Mention -> "提及"
        is MessageFeedItem.System -> "系统"
    }

internal val MessageFeedItem.actorId: String
    get() = when (this) {
        is MessageFeedItem.Like -> dto.actor?.id.orEmpty()
        is MessageFeedItem.Comment -> dto.actor?.id.orEmpty()
        is MessageFeedItem.Mention -> dto.actorId
        is MessageFeedItem.System -> ""
    }

internal val MessageFeedItem.actorName: String
    get() = when (this) {
        is MessageFeedItem.Like -> dto.actor?.name.orEmpty()
        is MessageFeedItem.Comment -> dto.actor?.name.orEmpty()
        is MessageFeedItem.Mention -> dto.actorName
        is MessageFeedItem.System -> ""
    }

internal val MessageFeedItem.actorAvatar: String
    get() = when (this) {
        is MessageFeedItem.Like -> dto.actor?.avatar.orEmpty()
        is MessageFeedItem.Comment -> dto.actor?.avatar.orEmpty()
        is MessageFeedItem.Mention -> dto.actorAvatar
        is MessageFeedItem.System -> ""
    }

/** 列表主文案：「谁 + 做了什么」。 */
internal val MessageFeedItem.actionText: String
    get() = when (this) {
        is MessageFeedItem.Like -> when (dto.targetType) {
            "post" -> "赞了你的帖子"
            "character" -> "赞了你的角色"
            else -> "赞了你的评论"
        }
        is MessageFeedItem.Comment -> if (dto.parentId.isNotBlank()) "回复了你的评论" else "评论了你的帖子"
        is MessageFeedItem.Mention -> if (dto.kind == "world") "在世界频道提到了你" else "在评论中提到了你"
        is MessageFeedItem.System -> ""
    }

internal val MessageFeedItem.titleText: String
    get() = when (this) {
        is MessageFeedItem.Like -> dto.postTitle.ifBlank { dto.targetTitle }
        is MessageFeedItem.Comment -> dto.postTitle
        is MessageFeedItem.Mention -> dto.postTitle
        is MessageFeedItem.System -> ""
    }

internal val MessageFeedItem.excerptText: String
    get() = when (this) {
        is MessageFeedItem.Like -> dto.commentExcerpt
        is MessageFeedItem.Comment -> dto.excerpt
        is MessageFeedItem.Mention -> dto.excerpt
        is MessageFeedItem.System -> ""
    }

internal val MessageFeedItem.timeValue: Long get() = feedTime(createdAt)

internal fun feedTime(raw: String?): Long {
    val value = raw?.trim().orEmpty()
    if (value.isEmpty()) return 0L
    return try {
        Instant.parse(value).toEpochMilli()
    } catch (_: Exception) {
        try {
            OffsetDateTime.parse(value).toInstant().toEpochMilli()
        } catch (_: Exception) {
            0L
        }
    }
}

/** 合并去重（时间倒序；同 key 保留先出现的版本，保证已加载的更早分页不被覆盖）。 */
internal fun mergeFeedItems(
    existing: List<MessageFeedItem>,
    incoming: List<MessageFeedItem>,
): List<MessageFeedItem> {
    if (incoming.isEmpty()) return existing
    val map = LinkedHashMap<String, MessageFeedItem>(existing.size + incoming.size)
    existing.forEach { map[it.key] = it }
    incoming.forEach { item -> if (!map.containsKey(item.key)) map[item.key] = item }
    return map.values.sortedWith(compareByDescending<MessageFeedItem> { it.timeValue }.thenBy { it.key })
}

internal fun Throwable.messageErrorText(): String =
    message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试"

/** 纯文本 → 服务端可净化的简单富文本（保留换行，转义 HTML 特殊字符）。 */
internal fun plainToHtml(raw: String): String {
    val escaped = raw.trim()
        .replace("&", "&amp;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
        .replace("\"", "&quot;")
    return "<p>" + escaped.replace("\r\n", "\n").replace("\n", "<br>") + "</p>"
}

/** 按码点计数（Emoji 不会算成 2 个字）。 */
internal fun codePointLength(text: String): Int = text.codePointCount(0, text.length)

/** 聊天气泡用的轻量 HTML → 纯文本（只保留文字与换行，不做完整富文本渲染）。 */
internal fun htmlToPlainText(raw: String?): String {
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
