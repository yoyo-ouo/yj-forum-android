package top.crazying.forum.feature.update

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.data.remote.dto.CheckResponse
import top.crazying.forum.data.remote.dto.ReleaseDto

/** 一次更新提示：待安装版本 + 是否强制。 */
data class UpdatePrompt(
    val release: ReleaseDto,
    val mandatory: Boolean,
)

/** 本次进程内已提示过的版本（内存记录，不落盘）：同一版本只主动弹一次。 */
internal object UpdatePromptMemory {
    @Volatile
    var promptedVersion: String? = null
}

/** 把检查结果归一为提示；不可用或无版本信息时返回 null。 */
internal fun CheckResponse.toUpdatePrompt(): UpdatePrompt? {
    if (!available) return null
    val base = release
    val version = base?.version?.takeIf { it.isNotBlank() } ?: latest
    if (base == null && version.isBlank() && downloadUrl.isBlank()) return null
    val resolved = base ?: ReleaseDto(
        version = version,
        url = downloadUrl,
        filename = downloadUrl.substringBefore('?').substringAfterLast('/'),
        mandatory = mandatory,
    )
    return UpdatePrompt(release = resolved, mandatory = mandatory || resolved.mandatory)
}

/** 更新说明纯文本：优先 notes 行列表，为空时回退 notes_markdown 原文。 */
internal fun ReleaseDto.notesText(): String = notes
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .joinToString("\n")
    .ifBlank { notesMarkdown.trim() }

/** 更新说明前几行：用于历史卡片预览。 */
internal fun ReleaseDto.notesPreview(maxLines: Int = 3): String = notesText()
    .lineSequence()
    .map { it.trim() }
    .filter { it.isNotBlank() }
    .take(maxLines)
    .joinToString("\n")

/** 渠道展示文案。 */
internal fun channelLabel(channel: String): String = when (channel.trim().lowercase()) {
    "stable" -> "稳定版"
    "beta" -> "测试版"
    "" -> "未标注"
    else -> channel.trim()
}

private val DATE_ONLY = Regex("^\\d{4}-\\d{2}-\\d{2}$")

/** 发布日期：服务端是 YYYY-MM-DD，直接展示；其它格式交给统一格式化。 */
internal fun releaseDateLabel(raw: String?): String {
    val value = raw?.trim().orEmpty()
    if (value.isBlank()) return "—"
    if (DATE_ONLY.matches(value)) return value
    return formatDate(value)
}

/** 从 Context 链上找宿主 Activity（Dialog 内也可用）。 */
internal tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
