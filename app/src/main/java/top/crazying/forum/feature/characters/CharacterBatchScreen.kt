package top.crazying.forum.feature.characters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.data.remote.dto.CharacterBatchCreatedDto
import top.crazying.forum.data.remote.dto.CharacterBatchErrorDto
import top.crazying.forum.data.remote.dto.CharacterBatchItemDto
import top.crazying.forum.data.remote.dto.CharacterBatchPreviewResponse
import top.crazying.forum.data.remote.dto.CharacterQuotaDto
import top.crazying.forum.di.AppContainer

private val CHARACTER_BATCH_SAMPLE = listOf(
    "A：name-白夜|alias-夜|title-守灯人|gender-1|age-20|build-修长|species-人类|identity-旅人|description-总在灯下等到最后一个路人。|ability-御灵系:灯影|quote-灯不必亮，路自会让人看见。|quotes_visible-true",
    "B：name-黑夜|gender-2|age-21|ability-空间系:空间折叠|quote-我一直在这里。",
).joinToString("\n")

private const val BATCH_PLACEHOLDER =
    "例如：\nA：name-白夜|age-20|ability-御灵系:灯影\nB：name-黑夜|age-21|quote-我一直在这里。"

private fun quotaSummary(quota: CharacterQuotaDto?): String =
    if (quota == null) {
        "角色配额加载中…"
    } else {
        "当前角色数量：${quota.used} / ${quota.max}，剩余可创建：${quota.remaining}"
    }

/** 批量创建：粘贴 → 服务端解析预览 → 等待 3 秒 → 确认创建（全部为草稿）。 */
@Composable
fun CharacterBatchScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenRules: () -> Unit,
    onOpenCharacter: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()

    var content by remember { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var preview by remember { mutableStateOf<CharacterBatchPreviewResponse?>(null) }
    var errors by remember { mutableStateOf<List<CharacterBatchErrorDto>>(emptyList()) }
    var errorTitle by remember { mutableStateOf("") }
    var submitError by remember { mutableStateOf<String?>(null) }
    var creating by remember { mutableStateOf(false) }
    var created by remember { mutableStateOf<List<CharacterBatchCreatedDto>?>(null) }
    var remaining by remember { mutableIntStateOf(0) }

    var quota by remember { mutableStateOf<CharacterQuotaDto?>(null) }
    var quotaLoading by remember { mutableStateOf(true) }
    var quotaError by remember { mutableStateOf<String?>(null) }
    var quotaReloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(quotaReloadKey) {
        quotaLoading = true
        quotaError = null
        try {
            quota = container.characterRepository.quota().quota
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            quotaError = characterErrorMessage(failure)
        } finally {
            quotaLoading = false
        }
    }

    LaunchedEffect(preview?.token) {
        val current = preview
        val target = isoMillis(current?.notBefore)
        if (current == null || target == null || current.token.isBlank()) {
            remaining = 0
            return@LaunchedEffect
        }
        // 服务端也会校验凭证生成时间；这里再保底 3 秒，避免设备时钟略快时被拒。
        var first = true
        while (true) {
            var left = ((target - System.currentTimeMillis() + 999L) / 1000L).coerceAtLeast(0L)
            if (first) {
                left = left.coerceAtLeast(3L)
                first = false
            }
            remaining = left.toInt()
            if (left <= 0L) break
            delay(200L)
        }
    }

    val currentPreview = preview
    val canCreate = currentPreview != null &&
        currentPreview.token.isNotBlank() &&
        currentPreview.withinQuota &&
        errors.isEmpty() &&
        remaining <= 0

    fun resetPreviewState() {
        preview = null
        errors = emptyList()
        errorTitle = ""
        submitError = null
        remaining = 0
    }

    fun onContentChange(value: String) {
        content = value
        if (preview != null) resetPreviewState()
        if (submitError != null) submitError = null
        if (created != null) created = null
    }

    fun runPreview() {
        if (busy) return
        val text = content
        if (text.isBlank()) {
            container.toast.warning("请先粘贴批量文本")
            return
        }
        busy = true
        resetPreviewState()
        scope.launch {
            try {
                val response = container.characterRepository.batchPreview(text)
                preview = response
                response.quota?.let { quota = it }
                if (response.errors.isNotEmpty()) {
                    errors = response.errors
                    errorTitle = "解析失败"
                }
                if (!response.withinQuota) {
                    container.toast.error("本次数量超出剩余配额，无法继续")
                } else {
                    container.toast.success("解析成功：${response.count} 个角色")
                }
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: ApiException) {
                val message = characterBatchMessage(failure.code, failure.message)
                errorTitle = message
                errors = listOf(
                    CharacterBatchErrorDto(
                        line = 0,
                        identifier = "",
                        field = "",
                        code = failure.code ?: "PARSE_FAILED",
                        message = failure.message,
                    ),
                )
                container.toast.error(message)
            } catch (failure: Exception) {
                val message = characterErrorMessage(failure)
                errorTitle = message
                container.toast.error(message)
            } finally {
                busy = false
            }
        }
    }

    fun runCreate() {
        val snapshot = preview ?: return
        if (!canCreate || creating) return
        val text = content
        creating = true
        submitError = null
        scope.launch {
            try {
                val response = container.characterRepository.batchCreate(text, snapshot.token)
                created = response.items
                response.quota?.let { quota = it }
                resetPreviewState()
                container.toast.success("已创建 ${response.count} 个角色草稿")
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: ApiException) {
                val message = characterBatchMessage(failure.code, failure.message)
                submitError = message
                container.toast.error(message)
                when (failure.code) {
                    "PREVIEW_INVALID", "PREVIEW_EXPIRED", "QUOTA_EXCEEDED" -> {
                        preview = null
                        errors = emptyList()
                        remaining = 0
                    }
                    "PARSE_FAILED" -> {
                        preview = null
                        errorTitle = message
                        errors = listOf(
                            CharacterBatchErrorDto(
                                line = 0,
                                identifier = "",
                                field = "",
                                code = failure.code ?: "PARSE_FAILED",
                                message = failure.message,
                            ),
                        )
                        remaining = 0
                    }
                }
                if (failure.code == "QUOTA_EXCEEDED") quotaReloadKey += 1
            } catch (failure: Exception) {
                val message = characterErrorMessage(failure)
                submitError = message
                container.toast.error(message)
            } finally {
                creating = false
            }
        }
    }

    fun resetForNext() {
        content = ""
        created = null
        resetPreviewState()
        quotaReloadKey += 1
    }

    val lineCount = content.split("\n").count { it.isNotBlank() }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "批量创建角色",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
            actions = { YjTextButton(text = "格式说明", onClick = onOpenRules) },
            showDivider = true,
        )

        val createdItems = created
        if (createdItems != null) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                YjCard {
                    YjSectionTitle(text = "批量创建完成")
                    YjText(
                        text = "已创建 ${createdItems.size} 个角色草稿；它们不会自动发布，也不会自动加入会馆。",
                        style = YjDesign.typography.body,
                        color = colors.textSecondary,
                    )
                    YjText(
                        text = quotaSummary(quota),
                        style = YjDesign.typography.caption,
                        color = colors.textTertiary,
                    )
                }
                YjCard {
                    YjSectionTitle(text = "本次创建的角色")
                    createdItems.forEach { item ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(YjDesign.shapes.cardSmall)
                                .clickable(role = Role.Button, onClickLabel = "打开角色") {
                                    if (item.id.isNotBlank()) onOpenCharacter(item.id)
                                }
                                .padding(vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        ) {
                            YjChip(
                                text = item.identifier.ifBlank { "?" },
                                background = colors.primarySoft,
                                contentColor = colors.primary,
                            )
                            YjText(
                                text = item.name.ifBlank { "未命名角色" },
                                modifier = Modifier.weight(1f),
                                style = YjDesign.typography.bodyStrong,
                                color = colors.textPrimary,
                                maxLines = 1,
                            )
                            YjText(
                                text = "草稿",
                                style = YjDesign.typography.label,
                                color = colors.warning,
                                maxLines = 1,
                            )
                            YjIcon(type = YjIconType.ChevronRight, size = 16.dp, color = colors.textTertiary)
                        }
                    }
                }
                YjButton(
                    text = "继续批量添加",
                    onClick = { resetForNext() },
                    modifier = Modifier.fillMaxWidth(),
                )
                YjText(
                    text = "草稿只有你自己能看到：到「我的角色」里选中角色继续完善，点「完成并公开」后才会公开。",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                )
            }
        } else {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.md),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                // ---- 配额 ----
                YjCard {
                    YjSectionTitle(text = "角色配额")
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    ) {
                        QuotaCell(
                            label = "当前角色",
                            value = quota?.used?.toString() ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                        QuotaCell(
                            label = "上限",
                            value = quota?.max?.toString() ?: "—",
                            modifier = Modifier.weight(1f),
                        )
                        QuotaCell(
                            label = "剩余可创建",
                            value = quota?.remaining?.toString() ?: "—",
                            highlight = true,
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (quotaLoading) {
                        YjText(
                            text = "配额加载中…",
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                        )
                    }
                    if (quotaError != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        ) {
                            YjText(
                                text = quotaError ?: "配额加载失败",
                                modifier = Modifier.weight(1f),
                                style = YjDesign.typography.label,
                                color = colors.danger,
                            )
                            YjTextButton(text = "重试", onClick = { quotaReloadKey += 1 })
                        }
                    }
                    YjTextButton(text = "查看批量格式说明", onClick = onOpenRules)
                }

                // ---- 批量文本 ----
                YjCard {
                    YjSectionTitle(
                        text = "批量文本",
                        trailing = {
                            YjTextButton(
                                text = "插入示例",
                                onClick = { onContentChange(CHARACTER_BATCH_SAMPLE) },
                            )
                            YjTextButton(
                                text = "清空",
                                onClick = { onContentChange("") },
                                enabled = content.isNotEmpty(),
                            )
                        },
                    )
                    YjText(
                        text = "每行一个角色：角色标识符：属性标识符-属性值|属性标识符-属性值。角色标识符用单个英文字母，空行会被忽略。",
                        style = YjDesign.typography.caption,
                        color = colors.textTertiary,
                    )
                    YjTextField(
                        value = content,
                        onValueChange = { value -> onContentChange(value) },
                        placeholder = BATCH_PLACEHOLDER,
                        singleLine = false,
                        minLines = 10,
                        maxLines = 14,
                        enabled = !busy && !creating,
                    )
                    YjText(
                        text = "$lineCount 行 · ${content.length} 字符（单次最多 ${CharacterLimits.BATCH_CHARACTERS} 个角色）",
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                    YjButton(
                        text = "解析预览",
                        onClick = { runPreview() },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !busy && !creating && content.isNotBlank(),
                        loading = busy,
                    )
                    YjText(
                        text = "预览只在服务端解析，不会创建或修改任何角色。",
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                    )
                }

                // ---- 解析错误 ----
                if (errors.isNotEmpty()) {
                    YjCard(background = colors.danger.copy(alpha = 0.08f)) {
                        YjSectionTitle(text = errorTitle.ifBlank { "解析失败" })
                        YjText(
                            text = "存在以下问题时整批都会被拒绝，请修正后重新解析。",
                            style = YjDesign.typography.caption,
                            color = colors.textSecondary,
                        )
                        errors.forEach { batchError ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                            ) {
                                YjChip(
                                    text = if (batchError.line > 0) "第 ${batchError.line} 行" else "批次",
                                    background = colors.danger.copy(alpha = 0.14f),
                                    contentColor = colors.danger,
                                )
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(2.dp),
                                ) {
                                    val meta = listOfNotNull(
                                        batchError.identifier.takeIf { it.isNotBlank() },
                                        batchError.field.takeIf { it.isNotBlank() },
                                        batchError.code.takeIf { it.isNotBlank() },
                                    ).joinToString(" · ")
                                    if (meta.isNotBlank()) {
                                        YjText(
                                            text = meta,
                                            style = YjDesign.typography.label,
                                            color = colors.textTertiary,
                                        )
                                    }
                                    YjText(
                                        text = batchError.message.ifBlank { "解析失败" },
                                        style = YjDesign.typography.body,
                                        color = colors.textSecondary,
                                    )
                                }
                            }
                        }
                    }
                }

                // ---- 解析结果 ----
                if (currentPreview != null) {
                    val result = currentPreview
                    YjCard {
                        YjSectionTitle(text = "解析结果（${result.count} 个）")
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        ) {
                            QuotaCell(
                                label = "本次准备创建",
                                value = result.count.toString(),
                                modifier = Modifier.weight(1f),
                            )
                            QuotaCell(
                                label = "剩余配额",
                                value = result.quota?.remaining?.toString() ?: "—",
                                modifier = Modifier.weight(1f),
                            )
                            QuotaCell(
                                label = "创建后剩余",
                                value = result.quota?.remaining?.minus(result.count)?.toString() ?: "—",
                                highlight = true,
                                modifier = Modifier.weight(1f),
                            )
                        }
                        if (!result.withinQuota) {
                            val over = result.count - (result.quota?.remaining ?: 0)
                            YjText(
                                text = "超出剩余配额 $over 个，无法继续。请减少数量或先删除已有角色。",
                                style = YjDesign.typography.body,
                                color = colors.danger,
                            )
                        }
                        result.items.forEach { item ->
                            BatchItemRow(item = item)
                        }
                        if (result.token.isBlank() && result.withinQuota) {
                            YjText(
                                text = "预览凭证缺失，请重新解析。",
                                style = YjDesign.typography.label,
                                color = colors.danger,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        ) {
                            YjTextButton(
                                text = "重新解析",
                                onClick = { runPreview() },
                                enabled = !busy && !creating,
                            )
                            Spacer(Modifier.weight(1f))
                            YjButton(
                                text = if (remaining > 0) "确认创建（${remaining}s）" else "确认创建",
                                onClick = { runCreate() },
                                enabled = canCreate && !creating,
                                loading = creating,
                            )
                        }
                        YjText(
                            text = "确认按钮需等待 3 秒；预览凭证 10 分钟内有效，修改原文后需重新解析。",
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                        )
                    }
                }

                if (submitError != null) {
                    YjCard(background = colors.danger.copy(alpha = 0.08f)) {
                        YjText(
                            text = "创建失败",
                            style = YjDesign.typography.subtitle,
                            color = colors.danger,
                        )
                        YjText(
                            text = submitError ?: "批量创建失败",
                            style = YjDesign.typography.body,
                            color = colors.textSecondary,
                        )
                        if (preview == null && content.isNotBlank()) {
                            YjTextButton(text = "重新解析预览", onClick = { runPreview() })
                        }
                    }
                }

                Spacer(Modifier.height(YjSpacing.sm))
            }
        }
    }
}

@Composable
private fun QuotaCell(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
) {
    val colors = YjDesign.colors
    Column(
        modifier = modifier
            .clip(YjDesign.shapes.cardSmall)
            .background(if (highlight) colors.primarySoft else colors.surfaceAlt)
            .padding(horizontal = YjSpacing.sm, vertical = 6.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        YjText(
            text = label,
            style = YjDesign.typography.label,
            color = if (highlight) colors.primary else colors.textTertiary,
            maxLines = 1,
        )
        YjText(
            text = value,
            style = YjDesign.typography.subtitle,
            color = if (highlight) colors.primary else colors.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun BatchItemRow(item: CharacterBatchItemDto) {
    val colors = YjDesign.colors
    val payload = item.payload
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjChip(
            text = item.identifier.ifBlank { "?" },
            background = colors.primarySoft,
            contentColor = colors.primary,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            YjText(
                text = payload.name.ifBlank { "未命名角色" },
                style = YjDesign.typography.bodyStrong,
                color = colors.textPrimary,
                maxLines = 1,
            )
            val aliasLine = listOfNotNull(
                payload.alias.takeIf { it.isNotBlank() }?.let { "别称 $it" },
                payload.title.takeIf { it.isNotBlank() }?.let { "称号 $it" },
            ).joinToString(" · ")
            if (aliasLine.isNotBlank()) {
                YjText(
                    text = aliasLine,
                    style = YjDesign.typography.label,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            val meta = listOfNotNull(
                "性别 ${genderLabel(payload.gender)}",
                payload.age.takeIf { it.isNotBlank() }?.let { "年龄 $it" },
                payload.build.takeIf { it.isNotBlank() }?.let { "体态 $it" },
                payload.abilities.size.takeIf { it > 0 }?.let { "$it 项能力" },
                payload.quotes.count { it.content.isNotBlank() }.takeIf { it > 0 }?.let { "$it 条语录" },
            ).joinToString(" · ")
            YjText(
                text = meta,
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 2,
            )
        }
    }
}
