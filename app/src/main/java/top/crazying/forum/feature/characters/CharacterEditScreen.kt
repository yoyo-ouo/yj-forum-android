package top.crazying.forum.feature.characters

import android.content.Context
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import top.crazying.forum.core.ui.components.YjBottomSheet
import top.crazying.forum.core.net.NetworkJson
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjConfirmDialog
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjSheetAction
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.data.remote.dto.CharacterAbilityDto
import top.crazying.forum.data.remote.dto.CharacterGuildRefDto
import top.crazying.forum.data.remote.dto.CharacterPayloadDto
import top.crazying.forum.data.remote.dto.CharacterQuoteInputDto
import top.crazying.forum.data.remote.dto.CharacterSheetDto
import top.crazying.forum.data.remote.dto.GuildItemDto
import top.crazying.forum.di.AppContainer
import java.io.File
import java.io.FileOutputStream
import java.time.Instant

/** 编辑器表单值：整份 copy 更新，避免十几个零散状态。 */
@kotlinx.serialization.Serializable
private data class CharacterForm(
    val name: String = "",
    val alias: String = "",
    val title: String = "",
    val gender: Int = 0,
    val age: String = "",
    val build: String = "",
    val species: String = "",
    val identity: String = "",
    val descriptionText: String = "",
    val descriptionEdited: Boolean = false,
    val originalDescriptionHtml: String = "",
    val avatarMediaId: String = "",
    val avatarPreview: String? = null,
    val imageMediaIds: List<String> = emptyList(),
    val guildMode: String = "none",
    val guildId: Long = 0L,
    val guildCustomName: String = "",
    val abilities: List<CharacterAbilityDto> = emptyList(),
    val quotes: List<String> = emptyList(),
    val quotesVisible: Boolean = false,
)

private val CharacterFormSaver = Saver<CharacterForm, String>(
    save = { NetworkJson.encodeToString(CharacterForm.serializer(), it) },
    restore = { runCatching { NetworkJson.decodeFromString(CharacterForm.serializer(), it) }.getOrNull() },
)

private fun characterFormOf(payload: CharacterPayloadDto): CharacterForm = CharacterForm(
    name = payload.name,
    alias = payload.alias,
    title = payload.title,
    gender = payload.gender,
    age = payload.age,
    build = payload.build,
    species = payload.species,
    identity = payload.identity,
    descriptionText = htmlToPlainText(payload.descriptionHtml),
    descriptionEdited = false,
    originalDescriptionHtml = payload.descriptionHtml,
    avatarMediaId = payload.avatarMediaId,
    avatarPreview = characterMediaUrl(payload.avatarMediaId),
    imageMediaIds = payload.imageMediaIds,
    guildMode = when (payload.guild.mode) {
        "existing" -> "existing"
        "custom" -> "custom"
        else -> "none"
    },
    guildId = payload.guild.guildId,
    guildCustomName = payload.guild.customName,
    abilities = payload.abilities,
    quotes = payload.quotes.map { it.content },
    quotesVisible = payload.quotesVisible,
)

private fun CharacterForm.toPayload(): CharacterPayloadDto = CharacterPayloadDto(
    name = name.trim(),
    alias = alias.trim(),
    title = title.trim(),
    gender = gender,
    age = age.trim(),
    build = build.trim(),
    species = species.trim(),
    identity = identity.trim(),
    descriptionHtml = if (descriptionEdited) plainTextToHtml(descriptionText) else originalDescriptionHtml,
    avatarMediaId = avatarMediaId,
    imageMediaIds = imageMediaIds,
    guild = CharacterGuildRefDto(
        mode = guildMode,
        guildId = if (guildMode == "existing") guildId else 0L,
        customName = if (guildMode == "custom") guildCustomName.trim() else "",
    ),
    abilities = abilities.map { CharacterAbilityDto(category = it.category, detail = it.detail.trim()) },
    quotes = quotes.map { CharacterQuoteInputDto(content = it.trim()) }.filter { it.content.isNotEmpty() },
    quotesVisible = quotesVisible,
)

/** 角色编辑器：手动保存草稿 + 发布；头像与图片走媒体上传换 id。 */
@Composable
fun CharacterEditScreen(
    container: AppContainer,
    characterId: String,
    onBack: () -> Unit,
    onSaved: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var sheet by remember(characterId) { mutableStateOf<CharacterSheetDto?>(null) }
    var form by rememberSaveable(characterId, stateSaver = CharacterFormSaver) {
        mutableStateOf(CharacterForm())
    }
    var loading by remember(characterId) { mutableStateOf(true) }
    var loadError by remember(characterId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(characterId) { mutableIntStateOf(0) }

    var dirty by rememberSaveable(characterId) { mutableStateOf(false) }
    var saving by remember(characterId) { mutableStateOf(false) }
    var publishing by remember(characterId) { mutableStateOf(false) }
    var discarding by remember(characterId) { mutableStateOf(false) }
    var saveError by remember(characterId) { mutableStateOf<String?>(null) }
    var savedAt by remember(characterId) { mutableStateOf<String?>(null) }
    var nameError by remember(characterId) { mutableStateOf<String?>(null) }
    var uploading by remember(characterId) { mutableStateOf<String?>(null) }
    var pickTarget by remember(characterId) { mutableStateOf("avatar") }

    var abilitySheetIndex by remember(characterId) { mutableStateOf<Int?>(null) }
    var guildSheetVisible by remember(characterId) { mutableStateOf(false) }
    var guilds by remember(characterId) { mutableStateOf<List<GuildItemDto>?>(null) }
    var guildsLoading by remember(characterId) { mutableStateOf(false) }
    var guildsError by remember(characterId) { mutableStateOf<String?>(null) }

    var confirmDiscard by remember(characterId) { mutableStateOf(false) }
    var confirmLeave by remember(characterId) { mutableStateOf(false) }

    fun edit(transform: (CharacterForm) -> CharacterForm) {
        form = transform(form)
        dirty = true
        saveError = null
    }

    BackHandler {
        if (dirty) confirmLeave = true else onBack()
    }

    LaunchedEffect(characterId, reloadKey) {
        loading = true
        loadError = null
        try {
            val item = container.characterRepository.detail(characterId).item
            if (item == null) {
                loadError = "角色不存在或已删除"
            } else {
                sheet = item
                form = characterFormOf(payloadFromSheet(item))
                savedAt = item.draftUpdatedAt
                dirty = false
                saveError = null
                nameError = null
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            loadError = characterErrorMessage(failure)
        } finally {
            loading = false
        }
    }

    fun ensureGuilds() {
        if (guilds != null || guildsLoading) return
        guildsLoading = true
        guildsError = null
        scope.launch {
            try {
                guilds = container.contentRepository.guilds()
            } catch (failure: CancellationException) {
                throw failure
            } catch (failure: Exception) {
                guildsError = characterErrorMessage(failure)
            } finally {
                guildsLoading = false
            }
        }
    }

    val saveDraft: () -> Unit = {
        if (!saving && !publishing && uploading == null) {
            val snapshot = form
            val payload = snapshot.toPayload()
            saving = true
            saveError = null
            scope.launch {
                try {
                    val response = container.characterRepository.saveDraft(characterId, payload)
                    savedAt = response.savedAt ?: Instant.now().toString()
                    dirty = form != snapshot
                    container.toast.success("草稿已保存")
                } catch (failure: CancellationException) {
                    throw failure
                } catch (failure: Exception) {
                    saveError = characterErrorMessage(failure)
                    container.toast.error(saveError ?: "保存失败，请稍后重试")
                } finally {
                    saving = false
                }
            }
        }
    }

    val publish: () -> Unit = {
        if (!publishing && !saving && uploading == null) {
            val missing = when {
                form.name.trim().isEmpty() -> "请填写名字"
                form.age.trim().isEmpty() -> "请填写年龄"
                form.build.trim().isEmpty() -> "请填写体态"
                form.descriptionText.trim().isEmpty() -> "请填写描述"
                form.abilities.isEmpty() -> "至少添加一项能力"
                else -> null
            }
            if (missing != null) {
                nameError = missing
                container.toast.error(missing)
            } else {
                nameError = null
                val snapshot = form
                val payload = snapshot.toPayload()
                publishing = true
                scope.launch {
                    try {
                        val response = container.characterRepository.publish(characterId, payload)
                        val changedMeanwhile = form != snapshot
                        dirty = changedMeanwhile
                        if (response.item?.status == 2) {
                            container.toast.warning("已保存（当前被管理员下架，不会公开展示）")
                        } else {
                            container.toast.success(if (changedMeanwhile) "已发布，但保存期间的新修改未提交" else "已发布")
                        }
                        if (!changedMeanwhile) onSaved(characterId)
                    } catch (failure: CancellationException) {
                        throw failure
                    } catch (failure: Exception) {
                        container.toast.error(characterErrorMessage(failure))
                    } finally {
                        publishing = false
                    }
                }
            }
        }
    }

    val discardDraft: () -> Unit = {
        if (!discarding) {
            discarding = true
            confirmDiscard = false
            scope.launch {
                try {
                    container.characterRepository.discardDraft(characterId)
                    dirty = false
                    container.toast.success("已放弃草稿")
                    onBack()
                } catch (failure: CancellationException) {
                    throw failure
                } catch (failure: Exception) {
                    container.toast.error(characterErrorMessage(failure))
                } finally {
                    discarding = false
                }
            }
        }
    }

    val picker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null && uploading == null && !saving && !publishing) {
            val kind = pickTarget
            uploading = kind
            scope.launch {
                var file: File? = null
                try {
                    val prepared = prepareCharacterUpload(context, uri)
                    file = prepared.first
                    val uploaded = container.siteRepository.uploadMedia(
                        file = prepared.first,
                        mimeType = prepared.second,
                        scene = if (kind == "avatar") "character_avatar" else "character_image",
                    )
                    val mediaId = uploaded.id.trim()
                    if (mediaId.isEmpty()) {
                        container.toast.error("上传失败，请稍后再试")
                    } else if (kind == "avatar") {
                        val preview = characterMediaUrl(uploaded.url) ?: characterMediaUrl(mediaId)
                        edit { it.copy(avatarMediaId = mediaId, avatarPreview = preview) }
                        container.toast.success("头像已更新")
                    } else {
                        edit { current ->
                            if (current.imageMediaIds.size >= CharacterLimits.IMAGES) {
                                current
                            } else {
                                current.copy(imageMediaIds = current.imageMediaIds + mediaId)
                            }
                        }
                        container.toast.success("图片已添加")
                    }
                } catch (failure: CancellationException) {
                    throw failure
                } catch (failure: Exception) {
                    container.toast.error(characterErrorMessage(failure))
                } finally {
                    file?.delete()
                    uploading = null
                }
            }
        }
    }

    fun pickAvatar() {
        if (uploading != null || saving || publishing) return
        pickTarget = "avatar"
        picker.launch("image/*")
    }

    fun pickImage() {
        if (uploading != null || saving || publishing) return
        if (form.imageMediaIds.size >= CharacterLimits.IMAGES) {
            container.toast.warning("图片最多 ${CharacterLimits.IMAGES} 张")
            return
        }
        pickTarget = "image"
        picker.launch("image/*")
    }

    val saveStatusText = when {
        saving -> "保存中…"
        saveError != null -> "保存失败：$saveError"
        dirty -> "有未保存的修改"
        savedAt != null -> characterClock(savedAt).let { clock ->
            if (clock.isBlank()) "草稿已保存" else "草稿已保存 $clock"
        }
        else -> "尚未保存草稿"
    }
    val saveStatusColor = when {
        saveError != null -> colors.danger
        dirty -> colors.warning
        else -> colors.textTertiary
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background).imePadding()) {
        YjTopBar(
            title = "编辑角色",
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = { if (dirty) confirmLeave = true else onBack() },
                    contentDescription = "返回",
                )
            },
            actions = {
                YjTextButton(
                    text = "存草稿",
                    onClick = saveDraft,
                    enabled = !saving && !publishing && !discarding,
                )
            },
            showDivider = true,
        )

        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            val sheetStatus = sheet?.status
            if (sheetStatus != null) {
                CharacterStatusBadge(status = sheetStatus)
            }
            YjText(
                text = saveStatusText,
                modifier = Modifier.weight(1f),
                style = YjDesign.typography.label,
                color = saveStatusColor,
                maxLines = 1,
            )
            if (saving) {
                YjSpinner(size = 14.dp, strokeWidth = 2.dp, contentDescription = "保存中")
            }
            if (saveError != null) {
                YjTextButton(
                    text = "重试",
                    onClick = saveDraft,
                    enabled = !saving && !publishing && !discarding,
                )
            }
        }

        when {
            loading -> CharacterLoading(modifier = Modifier.weight(1f))
            loadError != null -> CharacterErrorState(
                message = loadError ?: "加载失败",
                onRetry = { reloadKey += 1 },
                modifier = Modifier.weight(1f),
            )
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                // ---- 基本档案 ----
                YjCard {
                    YjText(
                        text = "基本档案",
                        style = YjDesign.typography.subtitle,
                        color = colors.textPrimary,
                    )
                    YjTextField(
                        value = form.name,
                        onValueChange = { value ->
                            if (value.codePointCount(0, value.length) <= CharacterLimits.NAME) {
                                if (nameError != null && value.isNotBlank()) nameError = null
                                edit { it.copy(name = value) }
                            }
                        },
                        label = "名字（必填）",
                        placeholder = "角色的名字",
                        error = nameError,
                        counter = "${form.name.codePointCount(0, form.name.length)}/${CharacterLimits.NAME}",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    ) {
                        YjTextField(
                            value = form.alias,
                            onValueChange = { value ->
                                if (value.codePointCount(0, value.length) <= CharacterLimits.NAME) {
                                    edit { it.copy(alias = value) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = "别称",
                            placeholder = "可选",
                        )
                        YjTextField(
                            value = form.title,
                            onValueChange = { value ->
                                if (value.codePointCount(0, value.length) <= CharacterLimits.NAME) {
                                    edit { it.copy(title = value) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = "称号",
                            placeholder = "可选",
                        )
                    }
                }

                // ---- 基础属性 ----
                YjCard {
                    YjText(
                        text = "基础属性",
                        style = YjDesign.typography.subtitle,
                        color = colors.textPrimary,
                    )
                    YjText(
                        text = "性别",
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                    )
                    CharacterSegmented(
                        options = CHARACTER_GENDER_LABELS,
                        selectedIndex = genderIndex(form.gender),
                        onSelect = { index -> edit { it.copy(gender = genderFromIndex(index)) } },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    ) {
                        YjTextField(
                            value = form.age,
                            onValueChange = { value ->
                                if (value.codePointCount(0, value.length) <= CharacterLimits.SHORT) {
                                    edit { it.copy(age = value) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = "年龄（必填）",
                            placeholder = "如：三百余岁",
                            counter = "${form.age.codePointCount(0, form.age.length)}/${CharacterLimits.SHORT}",
                        )
                        YjTextField(
                            value = form.build,
                            onValueChange = { value ->
                                if (value.codePointCount(0, value.length) <= CharacterLimits.SHORT) {
                                    edit { it.copy(build = value) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = "体态（必填）",
                            placeholder = "如：修长",
                            counter = "${form.build.codePointCount(0, form.build.length)}/${CharacterLimits.SHORT}",
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CHARACTER_BUILD_PRESETS.forEach { preset ->
                            val selected = form.build == preset
                            Box(
                                modifier = Modifier
                                    .clip(YjDesign.shapes.pill)
                                    .background(if (selected) colors.primarySoft else colors.surfaceInput)
                                    .clickable(role = Role.Button) { edit { it.copy(build = preset) } }
                                    .padding(horizontal = 10.dp, vertical = 5.dp),
                            ) {
                                YjText(
                                    text = preset,
                                    style = YjDesign.typography.label,
                                    color = if (selected) colors.primary else colors.textSecondary,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    ) {
                        YjTextField(
                            value = form.species,
                            onValueChange = { value ->
                                if (value.codePointCount(0, value.length) <= CharacterLimits.SHORT) {
                                    edit { it.copy(species = value) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = "物种",
                            placeholder = "可选",
                        )
                        YjTextField(
                            value = form.identity,
                            onValueChange = { value ->
                                if (value.codePointCount(0, value.length) <= CharacterLimits.SHORT) {
                                    edit { it.copy(identity = value) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            label = "身份",
                            placeholder = "可选",
                        )
                    }
                }

                // ---- 能力 ----
                YjCard {
                    YjSectionTitle(
                        text = "能力",
                        trailing = {
                            YjText(
                                text = "${form.abilities.size}/${CharacterLimits.ABILITIES}",
                                style = YjDesign.typography.label,
                                color = colors.textTertiary,
                                maxLines = 1,
                            )
                        },
                    )
                    if (form.abilities.isEmpty()) {
                        YjText(
                            text = "还没有能力。发布时至少需要一项能力。",
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                        )
                    }
                    form.abilities.forEachIndexed { index, ability ->
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(YjDesign.shapes.cardSmall)
                                .background(colors.surfaceAlt)
                                .padding(YjSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                            ) {
                                val accent = abilityAccent(ability.category)
                                Row(
                                    modifier = Modifier
                                        .clip(YjDesign.shapes.pill)
                                        .background(accent.copy(alpha = 0.14f))
                                        .clickable(role = Role.Button) { abilitySheetIndex = index }
                                        .padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    YjText(
                                        text = ability.category,
                                        style = YjDesign.typography.label,
                                        color = accent,
                                        maxLines = 1,
                                    )
                                    YjIcon(type = YjIconType.ChevronDown, size = 12.dp, color = accent)
                                }
                                Spacer(Modifier.weight(1f))
                                CharacterRemoveButton(
                                    contentDescription = "删除这项能力",
                                    onClick = {
                                        edit { current ->
                                            current.copy(
                                                abilities = current.abilities.filterIndexed { i, _ -> i != index },
                                            )
                                        }
                                    },
                                )
                            }
                            YjTextField(
                                value = ability.detail,
                                onValueChange = { value ->
                                    if (value.codePointCount(0, value.length) <= CharacterLimits.ABILITY_DETAIL) {
                                        edit { current ->
                                            current.copy(
                                                abilities = current.abilities.mapIndexed { i, item ->
                                                    if (i == index) item.copy(detail = value) else item
                                                },
                                            )
                                        }
                                    }
                                },
                                placeholder = "具体能力（可留空）",
                                counter = "${ability.detail.codePointCount(0, ability.detail.length)}/${CharacterLimits.ABILITY_DETAIL}",
                            )
                        }
                    }
                    YjButton(
                        text = "添加能力",
                        onClick = {
                            if (form.abilities.size < CharacterLimits.ABILITIES) {
                                edit {
                                    it.copy(
                                        abilities = it.abilities + CharacterAbilityDto(
                                            category = CHARACTER_CATEGORIES.first(),
                                            detail = "",
                                        ),
                                    )
                                }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = form.abilities.size < CharacterLimits.ABILITIES,
                        variant = YjButtonVariant.Secondary,
                    )
                }

                // ---- 角色描述 ----
                YjCard {
                    YjSectionTitle(text = "角色描述")
                    YjTextField(
                        value = form.descriptionText,
                        onValueChange = { value ->
                            edit { it.copy(descriptionText = value, descriptionEdited = true) }
                        },
                        placeholder = "详细描写这个角色：来历、性格、与谁有关…",
                        singleLine = false,
                        minLines = 6,
                        maxLines = 10,
                        counter = "支持换行；发布时至少需要一段描述",
                    )
                }

                // ---- 头像与图片 ----
                YjCard {
                    YjSectionTitle(
                        text = "头像与图片",
                        trailing = {
                            YjText(
                                text = "${form.imageMediaIds.size}/${CharacterLimits.IMAGES}",
                                style = YjDesign.typography.label,
                                color = colors.textTertiary,
                                maxLines = 1,
                            )
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
                    ) {
                        CharacterAvatar(url = form.avatarPreview, name = form.name, size = 84.dp)
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            YjButton(
                                text = if (form.avatarMediaId.isBlank()) "上传头像" else "更换头像",
                                onClick = { pickAvatar() },
                                modifier = Modifier.fillMaxWidth(),
                                enabled = uploading == null,
                                loading = uploading == "avatar",
                                variant = YjButtonVariant.Secondary,
                            )
                            YjText(
                                text = "支持 PNG/JPG/WebP/GIF，单张不超过 10MB",
                                style = YjDesign.typography.label,
                                color = colors.textTertiary,
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm)) {
                        form.imageMediaIds.forEachIndexed { index, mediaId ->
                            Box(modifier = Modifier.size(84.dp)) {
                                CharacterImage(
                                    url = characterMediaUrl(mediaId),
                                    contentDescription = "角色图片 ${index + 1}",
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(3.dp)
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(colors.overlay)
                                        .semantics { contentDescription = "移除图片" }
                                        .clickable(role = Role.Button) {
                                            edit { current ->
                                                current.copy(
                                                    imageMediaIds = current.imageMediaIds.filterIndexed { i, _ -> i != index },
                                                )
                                            }
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    YjIcon(type = YjIconType.Close, size = 14.dp, color = Color.White)
                                }
                            }
                        }
                        if (form.imageMediaIds.size < CharacterLimits.IMAGES) {
                            Box(
                                modifier = Modifier
                                    .size(84.dp)
                                    .clip(YjDesign.shapes.cardSmall)
                                    .background(colors.surfaceInput)
                                    .semantics { contentDescription = "添加角色图片" }
                                    .clickable(enabled = uploading == null, role = Role.Button) { pickImage() },
                                contentAlignment = Alignment.Center,
                            ) {
                                if (uploading == "image") {
                                    YjSpinner(size = 20.dp, strokeWidth = 2.dp, contentDescription = "上传中")
                                } else {
                                    YjIcon(type = YjIconType.Plus, size = 22.dp, color = colors.primary)
                                }
                            }
                        }
                    }
                }

                // ---- 归属与语录 ----
                YjCard {
                    YjSectionTitle(text = "归属与语录")
                    YjText(
                        text = "所属会馆",
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                    )
                    CharacterSegmented(
                        options = listOf("不填写", "选择会馆", "自填名称"),
                        selectedIndex = when (form.guildMode) {
                            "existing" -> 1
                            "custom" -> 2
                            else -> 0
                        },
                        onSelect = { index ->
                            val mode = when (index) {
                                1 -> "existing"
                                2 -> "custom"
                                else -> "none"
                            }
                            edit { it.copy(guildMode = mode) }
                            if (mode == "existing") ensureGuilds()
                        },
                    )
                    when (form.guildMode) {
                        "existing" -> {
                            val selectedName = guilds?.firstOrNull { it.id == form.guildId }?.name
                                ?: sheet?.takeIf { it.guildId == form.guildId }?.guildName
                            YjButton(
                                text = selectedName?.takeIf { it.isNotBlank() } ?: "选择会馆",
                                onClick = {
                                    ensureGuilds()
                                    guildSheetVisible = true
                                },
                                modifier = Modifier.fillMaxWidth(),
                                variant = YjButtonVariant.Secondary,
                            )
                            if (guildsError != null) {
                                YjText(
                                    text = guildsError ?: "会馆加载失败",
                                    style = YjDesign.typography.label,
                                    color = colors.danger,
                                )
                            }
                            YjText(
                                text = "绑定后，这个角色会以「设定角色」的身份出现在该会馆的成员列表里。",
                                style = YjDesign.typography.label,
                                color = colors.textTertiary,
                            )
                        }
                        "custom" -> YjTextField(
                            value = form.guildCustomName,
                            onValueChange = { value ->
                                if (value.codePointCount(0, value.length) <= CharacterLimits.GUILD) {
                                    edit { it.copy(guildCustomName = value) }
                                }
                            },
                            label = "会馆名称",
                            placeholder = "自填一个会馆名称（不绑定现有会馆）",
                            counter = "${form.guildCustomName.codePointCount(0, form.guildCustomName.length)}/${CharacterLimits.GUILD}",
                        )
                    }

                    YjDivider()

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        YjText(
                            text = "语录",
                            modifier = Modifier.weight(1f),
                            style = YjDesign.typography.bodyStrong,
                            color = colors.textPrimary,
                        )
                        YjText(
                            text = "${form.quotes.size}/${CharacterLimits.QUOTES}",
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    if (form.quotes.isEmpty()) {
                        YjText(
                            text = "还没有语录。",
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                        )
                    }
                    form.quotes.forEachIndexed { index, quote ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        ) {
                            YjTextField(
                                value = quote,
                                onValueChange = { value ->
                                    if (value.codePointCount(0, value.length) <= CharacterLimits.QUOTE) {
                                        edit { current ->
                                            current.copy(
                                                quotes = current.quotes.mapIndexed { i, item ->
                                                    if (i == index) value else item
                                                },
                                            )
                                        }
                                    }
                                },
                                modifier = Modifier.weight(1f),
                                placeholder = "一句能代表角色的话",
                                counter = "${quote.codePointCount(0, quote.length)}/${CharacterLimits.QUOTE}",
                            )
                            CharacterRemoveButton(
                                contentDescription = "删除这条语录",
                                onClick = {
                                    edit { current ->
                                        current.copy(
                                            quotes = current.quotes.filterIndexed { i, _ -> i != index },
                                        )
                                    }
                                },
                            )
                        }
                    }
                    YjButton(
                        text = "添加语录",
                        onClick = {
                            if (form.quotes.size < CharacterLimits.QUOTES) {
                                edit { it.copy(quotes = it.quotes + "") }
                            }
                        },
                        modifier = Modifier.fillMaxWidth(),
                        enabled = form.quotes.size < CharacterLimits.QUOTES,
                        variant = YjButtonVariant.Secondary,
                    )
                    CharacterSwitch(
                        checked = form.quotesVisible,
                        onCheckedChange = { checked -> edit { it.copy(quotesVisible = checked) } },
                        label = "参与彩蛋展示",
                        description = "开启后语录有机会出现在站点「彩蛋」里，所有访客可见；随时可关闭。",
                    )
                }

                Spacer(Modifier.height(YjSpacing.sm))
            }
        }

        if (!loading && loadError == null) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.surface)
                    .navigationBarsPadding()
                    .padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjTextButton(
                    text = "放弃草稿",
                    onClick = { confirmDiscard = true },
                    color = colors.danger,
                    enabled = !saving && !publishing && !discarding,
                )
                Spacer(Modifier.weight(1f))
                YjButton(
                    text = if ((sheet?.status ?: 0) == 1) "发布新版本" else "完成并公开",
                    onClick = publish,
                    enabled = !saving && !publishing && !discarding,
                    loading = publishing,
                )
            }
        }
    }

    if (confirmDiscard) {
        YjConfirmDialog(
            visible = true,
            title = "放弃草稿？",
            message = "放弃后，未发布的修改会被清除；从未发布过的角色会被删除。此操作不可撤销。",
            confirmText = "放弃",
            cancelText = "再想想",
            onConfirm = discardDraft,
            onDismiss = { confirmDiscard = false },
            confirmDanger = true,
            dismissible = !discarding,
        )
    }

    if (confirmLeave) {
        YjConfirmDialog(
            visible = true,
            title = "离开编辑器？",
            message = "还有未保存的修改，离开后这些修改会丢失。",
            confirmText = "离开",
            cancelText = "继续编辑",
            onConfirm = {
                confirmLeave = false
                onBack()
            },
            onDismiss = { confirmLeave = false },
        )
    }

    val abilityIndex = abilitySheetIndex
    YjBottomSheet(visible = abilityIndex != null, onDismiss = { abilitySheetIndex = null }) {
        YjText(
            text = "选择能力分类",
            modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.sm),
            style = YjDesign.typography.subtitle,
            color = colors.textPrimary,
        )
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 380.dp)
                .verticalScroll(rememberScrollState()),
        ) {
            CHARACTER_CATEGORIES.forEach { category ->
                YjSheetAction(
                    title = category,
                    onClick = {
                        val index = abilitySheetIndex
                        abilitySheetIndex = null
                        if (index != null) {
                            edit { current ->
                                current.copy(
                                    abilities = current.abilities.mapIndexed { i, item ->
                                        if (i == index) item.copy(category = category) else item
                                    },
                                )
                            }
                        }
                    },
                )
            }
        }
    }

    YjBottomSheet(visible = guildSheetVisible, onDismiss = { guildSheetVisible = false }) {
        YjText(
            text = "选择会馆",
            modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.sm),
            style = YjDesign.typography.subtitle,
            color = colors.textPrimary,
        )
        when {
            guildsLoading -> Box(
                modifier = Modifier.fillMaxWidth().height(120.dp),
                contentAlignment = Alignment.Center,
            ) {
                YjSpinner(size = 24.dp, contentDescription = "加载会馆")
            }
            guildsError != null -> Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.sm),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjText(
                    text = guildsError ?: "会馆加载失败",
                    style = YjDesign.typography.body,
                    color = colors.danger,
                )
                YjTextButton(text = "重试", onClick = { ensureGuilds() })
            }
            else -> Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 380.dp)
                    .verticalScroll(rememberScrollState()),
            ) {
                val list = guilds.orEmpty()
                if (list.isEmpty()) {
                    YjText(
                        text = "暂无可选会馆",
                        modifier = Modifier.padding(horizontal = YjSpacing.sm, vertical = YjSpacing.sm),
                        style = YjDesign.typography.caption,
                        color = colors.textTertiary,
                    )
                }
                list.forEach { guild ->
                    YjSheetAction(
                        title = guild.name,
                        subtitle = guild.slug,
                        onClick = {
                            edit { it.copy(guildMode = "existing", guildId = guild.id) }
                            guildSheetVisible = false
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterRemoveButton(contentDescription: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(32.dp)
            .clip(CircleShape)
            .background(YjDesign.colors.surface)
            .semantics { this.contentDescription = contentDescription }
            .clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        YjIcon(type = YjIconType.Close, size = 16.dp, color = YjDesign.colors.textSecondary)
    }
}

/** 相册选中 → 复制到 cacheDir 临时文件，返回（文件, MIME）；调用方负责删除。 */
private suspend fun prepareCharacterUpload(context: Context, uri: Uri): Pair<File, String> =
    withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawMime = resolver.getType(uri)
        val mime = when {
            rawMime == null -> "image/jpeg"
            rawMime.startsWith("image/") -> rawMime.lowercase()
            else -> throw IllegalStateException("仅支持图片文件")
        }
        val extension = when (mime) {
            "image/png" -> "png"
            "image/webp" -> "webp"
            "image/gif" -> "gif"
            else -> "jpg"
        }
        resolver.openAssetFileDescriptor(uri, "r")?.use { descriptor ->
            if (descriptor.length > CharacterLimits.IMAGE_BYTES) {
                throw IllegalStateException("图片不能超过 10MB")
            }
        }
        val file = File(context.cacheDir, "character_upload_${System.currentTimeMillis()}.$extension")
        try {
            val input = resolver.openInputStream(uri)
                ?: throw IllegalStateException("无法读取所选图片")
            input.use { source ->
                FileOutputStream(file).use { target -> source.copyTo(target) }
            }
            if (file.length() <= 0L) throw IllegalStateException("所选图片为空")
            if (file.length() > CharacterLimits.IMAGE_BYTES) {
                throw IllegalStateException("图片不能超过 10MB")
            }
            file to mime
        } catch (failure: Exception) {
            file.delete()
            throw failure
        }
    }
