package top.crazying.forum.feature.posts

import top.crazying.forum.data.remote.dto.GuildItemDto
import top.crazying.forum.data.remote.dto.PostItemDto

/** 帖子一级页的四个子页签；切换只换同一 LazyColumn 里的 items。 */
internal enum class PostsTab(val label: String) {
    Recommended("推荐"),
    Guilds("会馆"),
    Journals("期刊"),
    Articles("文章"),
}

/** 会馆子页里每个会馆独占一个区块，各自维护加载与分页状态。 */
internal data class GuildSectionUi(
    val guild: GuildItemDto,
    val posts: List<PostItemDto> = emptyList(),
    val loading: Boolean = true,
    val loadingMore: Boolean = false,
    val hasMore: Boolean = true,
    val error: String? = null,
)

/** 举报原因：code 与服务端一致。 */
internal enum class ReportReason(val code: String, val label: String) {
    Spam("spam", "垃圾广告"),
    Abuse("abuse", "辱骂攻击"),
    Porn("porn", "色情低俗"),
    Illegal("illegal", "违法违规"),
    Infringement("infringement", "侵权抄袭"),
    Other("other", "其他"),
}

/** 仓库抛出的是 ApiException（message 已是服务端文案），这里兜一层空消息。 */
internal fun Throwable.userMessage(): String =
    message?.takeIf { it.isNotBlank() } ?: "请求失败，请稍后重试"
