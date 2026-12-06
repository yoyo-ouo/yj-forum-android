package top.crazying.forum.feature.users

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.util.formatDate
import java.time.LocalDate
import java.time.Period

/** 用户主页页签：帖子 / 评论 / 收藏 / 角色 / 关于。 */
internal enum class UserTab(val label: String) {
    Posts("帖子"),
    Comments("评论"),
    Favorites("收藏"),
    Characters("角色"),
    About("关于"),
}

/** 关注列表页签：key 与路由参数一致。 */
internal enum class FollowTab(val key: String, val label: String) {
    Following("following", "关注"),
    Followers("followers", "粉丝"),
    Mutual("mutual", "共同关注");

    companion object {
        fun fromKey(raw: String): FollowTab = entries.firstOrNull { it.key == raw } ?: Following
    }
}

/** 一页数据：列表 + 是否还有下一页。 */
internal data class UserPage<T>(val items: List<T>, val hasMore: Boolean)

/** 仓库异常自带服务端文案，这里兜一层空消息。 */
internal fun userErrorMessage(error: Throwable): String =
    error.message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试"

/**
 * 用户内容分页容器：与搜索页的分页器同款代次守卫，
 * 用户切换（页面重建）时由调用方 reset。
 */
internal class UserPaged<T>(
    private val scope: CoroutineScope,
    private val onError: (String) -> Unit = {},
) {
    var items by mutableStateOf<List<T>>(emptyList())
        private set
    var page by mutableStateOf(0)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var generation = 0

    fun reset() {
        generation += 1
        items = emptyList()
        page = 0
        hasMore = false
        loading = false
        loadingMore = false
        error = null
    }

    fun loadFirst(fetch: suspend (Int) -> UserPage<T>) {
        if (loading || loadingMore) return
        val gen = generation
        loading = true
        error = null
        scope.launch {
            try {
                val result = fetch(1)
                if (gen != generation) return@launch
                items = result.items
                page = 1
                hasMore = result.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (gen != generation) return@launch
                val message = userErrorMessage(failure)
                error = message
                onError(message)
            } finally {
                if (gen == generation) loading = false
            }
        }
    }

    fun loadMore(fetch: suspend (Int) -> UserPage<T>) {
        if (loading || loadingMore || !hasMore || page == 0) return
        val gen = generation
        val next = page + 1
        loadingMore = true
        scope.launch {
            try {
                val result = fetch(next)
                if (gen != generation) return@launch
                val seen = items.toHashSet()
                items = items + result.items.filter { seen.add(it) }
                page = next
                hasMore = result.hasMore
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                if (gen == generation) onError(userErrorMessage(failure))
            } finally {
                if (gen == generation) loadingMore = false
            }
        }
    }
}

/** 性别：1 男 / 2 女 / 其他保密。 */
internal fun genderLabel(gender: Int): String = when (gender) {
    1 -> "男"
    2 -> "女"
    else -> "保密"
}

/** 服务端 age 存生日（YYYY-MM-DD）；换算成岁数，无法解析时原样展示。 */
internal fun userAgeText(raw: String): String {
    val value = raw.trim()
    if (value.isBlank()) return "保密"
    val birthday = runCatching { LocalDate.parse(value.take(10)) }.getOrNull() ?: return value
    val years = Period.between(birthday, LocalDate.now()).years
    return if (years in 0..150) "$years 岁" else value
}

/** 注册时间：日期级展示，兼容缺失。 */
internal fun userJoinedText(raw: String?): String {
    if (raw.isNullOrBlank()) return "未知"
    val formatted = formatDate(raw)
    return if (formatted == "—") "未知" else formatted
}

/** 签到初始态：last_sign_in 只比前 10 位（服务端存 YYYY-MM-DD）。 */
internal fun isSignedToday(lastSignIn: String): Boolean {
    val value = lastSignIn.trim()
    if (value.length < 10) return false
    return value.take(10) == LocalDate.now().toString()
}

/** 评论正文是 HTML：列表里只展示纯文本摘要，避免富文本把卡片撑开。 */
internal fun stripHtmlText(raw: String): String = raw
    .replace(Regex("<[^>]*>"), " ")
    .replace("&nbsp;", " ")
    .replace("&amp;", "&")
    .replace("&lt;", "<")
    .replace("&gt;", ">")
    .replace("&quot;", "\"")
    .replace("&#39;", "'")
    .replace(Regex("\\s+"), " ")
    .trim()
