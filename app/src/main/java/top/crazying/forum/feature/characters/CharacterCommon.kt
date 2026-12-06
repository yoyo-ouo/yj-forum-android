package top.crazying.forum.feature.characters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import org.jsoup.Jsoup
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.CharacterAbilityDto
import top.crazying.forum.data.remote.dto.CharacterGuildRefDto
import top.crazying.forum.data.remote.dto.CharacterPayloadDto
import top.crazying.forum.data.remote.dto.CharacterQuoteDto
import top.crazying.forum.data.remote.dto.CharacterQuoteInputDto
import top.crazying.forum.data.remote.dto.CharacterSheetDto
import java.time.Instant
import java.time.OffsetDateTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 六大能力系：与后端白名单（characterCategories）一致。 */
internal val CHARACTER_CATEGORIES = listOf("御灵系", "生灵系", "锁御系", "造物系", "心灵系", "空间系")

/** 性别展示顺序：男 / 女 / 无（值仍是 0 无 / 1 男 / 2 女）。 */
internal val CHARACTER_GENDER_LABELS = listOf("男", "女", "无")

/** 体态常用词（快速填入）。 */
internal val CHARACTER_BUILD_PRESETS = listOf("幼小", "纤细", "修长", "匀称", "健硕", "高挑", "魁梧", "轻盈")

/** 编辑器/批量限制：与后端校验口径一致，仅作输入提示，以服务端为准。 */
internal object CharacterLimits {
    const val NAME = 24
    const val SHORT = 32
    const val GUILD = 64
    const val ABILITIES = 10
    const val ABILITY_DETAIL = 60
    const val IMAGES = 3
    const val QUOTES = 20
    const val QUOTE = 120
    const val IMAGE_BYTES = 10L * 1024 * 1024
    const val BATCH_CHARACTERS = 20
}

private val ABILITY_COLORS = listOf(
    Color(0xFF5F8C86),
    Color(0xFF4E8F63),
    Color(0xFF8069A8),
    Color(0xFFB07A22),
    Color(0xFFB3566A),
    Color(0xFF4B7FA8),
)

/** 能力分类对应的强调色：六系各一色，未知回退中性灰。 */
internal fun abilityAccent(category: String): Color {
    val index = CHARACTER_CATEGORIES.indexOf(category)
    return if (index >= 0) ABILITY_COLORS[index] else Color(0xFF6F8583)
}

internal fun genderIndex(gender: Int): Int = when (gender) {
    1 -> 0
    2 -> 1
    else -> 2
}

internal fun genderFromIndex(index: Int): Int = when (index) {
    0 -> 1
    1 -> 2
    else -> 0
}

internal fun genderLabel(gender: Int): String = when (gender) {
    1 -> "男"
    2 -> "女"
    else -> "无"
}

internal fun characterStatusLabel(status: Int): String = when (status) {
    0 -> "草稿"
    1 -> "公开"
    2 -> "下架"
    else -> "未知"
}

internal fun abilityLabel(ability: CharacterAbilityDto): String =
    if (ability.detail.isBlank()) ability.category else "${ability.category} · ${ability.detail}"

/** 角色媒体：既接受 media id（MD…），也接受服务端已拼好的 /ov2/api/media/… 路径。 */
internal fun characterMediaUrl(raw: String?): String? = resolveMediaUrl(raw)

/** 仓库抛出的 ApiException.message 已是服务端中文文案；兜底成通用提示。 */
internal fun characterErrorMessage(error: Throwable): String =
    error.message?.takeIf { it.isNotBlank() } ?: "操作失败，请稍后重试"

/** 批量接口错误码 → 中文提示（服务端文案作为次选兜底）。 */
internal fun characterBatchMessage(code: String?, fallback: String? = null): String = when (code) {
    "QUOTA_EXCEEDED" -> "本次创建会超出角色数量上限，没有创建任何角色"
    "PREVIEW_INVALID" -> "预览已失效（内容被修改或凭证不属于当前账号），请重新解析预览"
    "PREVIEW_EXPIRED" -> "预览已超过 10 分钟，请重新解析预览"
    "PREVIEW_NOT_READY" -> "请至少等待 3 秒后再确认创建"
    "PARSE_FAILED" -> "批量文本存在解析错误，请修正后重新解析"
    else -> fallback?.takeIf { it.isNotBlank() } ?: "操作失败，请稍后重试"
}

/**
 * 列表/详情的展示视图：从未发布过的角色（status=0）优先展示草稿内容。
 * 批量创建只写草稿 JSONB，展示列仍为空；不合并会显示成「未命名角色」。
 * 已发布角色的草稿只在编辑器里可见（保持「发布后才更新主页」的行为）。
 */
internal fun CharacterSheetDto.forDisplay(): CharacterSheetDto {
    val draft = draft
    if (draft == null || status != 0) return this
    return copy(
        name = draft.name.ifBlank { name },
        alias = draft.alias,
        title = draft.title,
        gender = draft.gender,
        age = draft.age,
        build = draft.build,
        species = draft.species,
        identity = draft.identity,
        descriptionHtml = draft.descriptionHtml,
        avatarMediaId = draft.avatarMediaId,
        avatar = characterMediaUrl(draft.avatarMediaId).orEmpty(),
        guildCustomName = if (draft.guild.mode == "custom") draft.guild.customName else guildCustomName,
        quotesVisible = draft.quotesVisible,
        abilities = draft.abilities,
        images = draft.imageMediaIds,
        quotes = draft.quotes.mapIndexed { index, quote ->
            CharacterQuoteDto(id = -(index + 1).toLong(), content = quote.content)
        },
    )
}

/** 编辑器初始值：有草稿用草稿，否则从已发布内容反推。 */
internal fun payloadFromSheet(sheet: CharacterSheetDto): CharacterPayloadDto {
    sheet.draft?.let { return it }
    val guildId = sheet.guildId ?: 0L
    return CharacterPayloadDto(
        name = sheet.name,
        alias = sheet.alias,
        title = sheet.title,
        gender = sheet.gender,
        age = sheet.age,
        build = sheet.build,
        species = sheet.species,
        identity = sheet.identity,
        descriptionHtml = sheet.descriptionHtml,
        avatarMediaId = sheet.avatarMediaId,
        imageMediaIds = sheet.images,
        guild = when {
            guildId > 0 -> CharacterGuildRefDto(mode = "existing", guildId = guildId)
            sheet.guildCustomName.isNotBlank() -> CharacterGuildRefDto(mode = "custom", customName = sheet.guildCustomName)
            else -> CharacterGuildRefDto()
        },
        abilities = sheet.abilities,
        quotes = sheet.quotes.map { CharacterQuoteInputDto(content = it.content) },
        quotesVisible = sheet.quotesVisible,
    )
}

private val CLOCK_FORMAT: DateTimeFormatter =
    DateTimeFormatter.ofPattern("HH:mm").withZone(ZoneId.systemDefault())

private fun parseIsoInstant(raw: String?): Instant? {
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

/** 保存时间：只显示时分（服务端 RFC3339）。 */
internal fun characterClock(raw: String?): String {
    val instant = parseIsoInstant(raw) ?: return ""
    return CLOCK_FORMAT.format(instant)
}

/** not_before / expires_at 等时间戳转毫秒；解析失败返回 null。 */
internal fun isoMillis(raw: String?): Long? = parseIsoInstant(raw)?.toEpochMilli()

/** 描述编辑：把 HTML 抽成纯文本，避免手机上直接编辑 HTML。 */
internal fun htmlToPlainText(html: String): String {
    val value = html.trim()
    if (value.isEmpty()) return ""
    return try {
        Jsoup.parseBodyFragment(value).body().wholeText().trim()
    } catch (_: Exception) {
        value.replace(Regex("<[^>]+>"), " ").trim()
    }
}

private fun escapeHtml(raw: String): String = raw
    .replace("&", "&amp;")
    .replace("<", "&lt;")
    .replace(">", "&gt;")

/** 纯文本 → 简单 HTML（段落 + 换行）；服务端仍会做 sanitize。 */
internal fun plainTextToHtml(text: String): String {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return ""
    return trimmed.split(Regex("\\n{2,}"))
        .map { block -> "<p>" + escapeHtml(block.trim()).replace("\n", "<br>") + "</p>" }
        .joinToString("")
}

@Composable
internal fun CharacterAvatar(
    url: String?,
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 64.dp,
) {
    Box(
        modifier = modifier
            .size(size)
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surfaceAlt),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
                contentDescription = name.ifBlank { "角色头像" },
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            YjText(
                text = name.trim().take(1).ifBlank { "?" },
                style = YjDesign.typography.title,
                color = YjDesign.colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun CharacterImage(
    url: String?,
    contentDescription: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surfaceAlt),
        contentAlignment = Alignment.Center,
    ) {
        if (!url.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(LocalContext.current).data(url).crossfade(true).build(),
                contentDescription = contentDescription,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        } else {
            YjText(
                text = "图片不可用",
                style = YjDesign.typography.label,
                color = YjDesign.colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
internal fun CharacterStatusBadge(status: Int, modifier: Modifier = Modifier) {
    val colors = YjDesign.colors
    val (background, foreground) = when (status) {
        0 -> colors.warning.copy(alpha = 0.14f) to colors.warning
        2 -> colors.danger.copy(alpha = 0.12f) to colors.danger
        else -> colors.success.copy(alpha = 0.14f) to colors.success
    }
    YjChip(
        text = characterStatusLabel(status),
        modifier = modifier,
        background = background,
        contentColor = foreground,
    )
}

@Composable
internal fun CharacterAbilityChip(ability: CharacterAbilityDto, modifier: Modifier = Modifier) {
    val accent = abilityAccent(ability.category)
    YjChip(
        text = abilityLabel(ability),
        modifier = modifier,
        background = accent.copy(alpha = 0.14f),
        contentColor = accent,
    )
}

/** 自定义分段选择器：无 material，等宽选项 + 选中底色。 */
@Composable
internal fun CharacterSegmented(
    options: List<String>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = YjDesign.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.input)
            .background(colors.surfaceInput)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        options.forEachIndexed { index, label ->
            val selected = index == selectedIndex
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 40.dp)
                    .clip(YjDesign.shapes.cardSmall)
                    .background(if (selected) colors.surface else Color.Transparent)
                    .clickable(role = Role.Button) { onSelect(index) },
                contentAlignment = Alignment.Center,
            ) {
                YjText(
                    text = label,
                    style = YjDesign.typography.caption,
                    color = if (selected) colors.primary else colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
    }
}

/** 自定义开关：无 material Switch，用轨道 + 滑块表达。 */
@Composable
internal fun CharacterSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    description: String? = null,
) {
    val colors = YjDesign.colors
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .toggleable(value = checked, role = Role.Switch, onValueChange = onCheckedChange)
            .padding(vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            YjText(text = label, style = YjDesign.typography.body, color = colors.textPrimary)
            if (!description.isNullOrBlank()) {
                YjText(
                    text = description,
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                )
            }
        }
        Box(
            modifier = Modifier
                .width(44.dp)
                .height(26.dp)
                .clip(YjDesign.shapes.pill)
                .background(if (checked) colors.primary else colors.surfaceAlt),
        ) {
            Box(
                modifier = Modifier
                    .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                    .padding(3.dp)
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) colors.onPrimary else colors.textTertiary),
            )
        }
    }
}

@Composable
internal fun CharacterLoading(modifier: Modifier = Modifier) {
    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        YjSpinner(size = 28.dp, contentDescription = "加载中")
    }
}

@Composable
internal fun CharacterErrorState(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.fillMaxSize().padding(YjSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        YjText(
            text = message,
            style = YjDesign.typography.body,
            color = YjDesign.colors.danger,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(YjSpacing.lg))
        YjButton(text = "重试", onClick = onRetry)
    }
}

/** 批量/说明页的等宽代码块。 */
@Composable
internal fun CharacterCodeBlock(text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(YjDesign.colors.surfaceInput)
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
    ) {
        YjText(
            text = text,
            style = YjDesign.typography.caption.copy(fontFamily = FontFamily.Monospace),
            color = YjDesign.colors.textSecondary,
        )
    }
}
