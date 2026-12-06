package top.crazying.forum.feature.compose

import android.content.Context
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.net.NetworkJson
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTextField
import top.crazying.forum.core.ui.components.YjToastController
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.GuildDetailResponse
import top.crazying.forum.data.remote.dto.GuildMembershipDto
import top.crazying.forum.data.remote.dto.PostDraftDto
import top.crazying.forum.data.remote.dto.SaveDraftRequest
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.data.repository.PostRepository
import top.crazying.forum.data.repository.SessionState
import top.crazying.forum.data.repository.SiteRepository
import top.crazying.forum.data.repository.UserRepository
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText
import top.crazying.forum.feature.posts.userMessage
import java.io.File
import java.time.Instant
import java.time.LocalDateTime

/** 草稿自动保存状态（顶部状态条展示）。 */
private sealed interface ComposeSaveStatus {
    data object Idle : ComposeSaveStatus
    data object Saving : ComposeSaveStatus
    data object Saved : ComposeSaveStatus
    data class Failed(val message: String) : ComposeSaveStatus
}

/**
 * 发帖编辑器：标题 + 正文块编辑（段落 / 小标题 / 引用 / 图片）+ 分类 + 目标空间 + 定时发布。
 * 所有编辑 1.5s 防抖自动存草稿（首次修改时创建草稿），发布成功后回调帖子 id。
 */
private const val MAX_IMAGE_BYTES = 10L * 1024 * 1024
private val ComposeSnapshotSaver = Saver<ComposeSnapshot?, String>(
    save = { value -> value?.let { NetworkJson.encodeToString(ComposeSnapshot.serializer(), it) } },
    restore = { runCatching { NetworkJson.decodeFromString(ComposeSnapshot.serializer(), it) }.getOrNull() },
)



@Composable
fun PostComposeScreen(
    container: AppContainer,
    draftId: String?,
    guildSlug: String?,
    onBack: () -> Unit,
    onPublished: (String) -> Unit,
    onOpenDrafts: () -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val state = remember(draftId, guildSlug) {
        ComposeState(
            repository = container.postRepository,
            contentRepository = container.contentRepository,
            userRepository = container.userRepository,
            siteRepository = container.siteRepository,
            toast = container.toast,
            scope = scope,
        )
    }
    val session by container.authRepository.state.collectAsState()
    val user = (session as? SessionState.LoggedIn)?.user
    val context = LocalContext.current
    var previewVisible by remember { mutableStateOf(false) }
    var localSnapshot by rememberSaveable(stateSaver = ComposeSnapshotSaver) {
        mutableStateOf<ComposeSnapshot?>(null)
    }
    var savedDraftId by rememberSaveable(draftId, guildSlug) { mutableStateOf(draftId) }

    LaunchedEffect(draftId, guildSlug, user?.id) {
        val current = user ?: return@LaunchedEffect
        state.load(current.id, savedDraftId, guildSlug)
    }
    LaunchedEffect(session) {
        if (session is SessionState.LoggedOut) state.onLoggedOut()
    }
    LaunchedEffect(state.ready) {
        if (state.ready) {
            localSnapshot?.let { snapshot ->
                state.restore(snapshot)
                localSnapshot = null
            }
        }
    }
    LaunchedEffect(state.draftId) {
        val created = state.draftId
        if (created != null && created != savedDraftId) savedDraftId = created
    }

    val reload: () -> Unit = {
        val current = user
        if (current != null) scope.launch { state.load(current.id, savedDraftId, guildSlug) }
    }

    // 1.5s 防抖自动保存：只在内容变化时序列化正文，避免每次按键都整篇转 HTML。
    LaunchedEffect(
        state.title,
        state.blocks,
        state.publicCategory,
        state.guildCategory,
        state.target,
        state.guildUuid,
        state.scheduleEnabled,
        state.scheduleInput,
        state.ready,
        state.autoSaveEnabled,
    ) {
        if (!state.ready || !state.autoSaveEnabled) return@LaunchedEffect
        localSnapshot = state.snapshot()
        delay(AUTO_SAVE_DELAY_MS)
        val saveRequest = state.currentRequest()
        if (saveRequest.title.isBlank() && saveRequest.content.isBlank() && state.draftId == null) {
            return@LaunchedEffect
        }
        state.saveDraft(saveRequest)
    }

    val imagePicker = rememberLauncherForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) state.uploadImage(context, uri)
    }

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        Column(modifier = Modifier.fillMaxSize()) {
            YjTopBar(
                title = if (state.draftId != null) "编辑草稿" else "发布帖子",
                leading = {
                    YjIconButton(type = YjIconType.Back, onClick = onBack, contentDescription = "返回")
                },
                actions = {
                    YjTextButton(
                        text = "草稿箱",
                        onClick = onOpenDrafts,
                        modifier = Modifier.semantics { contentDescription = "打开草稿箱" },
                    )
                },
            )
            if (state.ready) {
                SaveStatusBar(status = state.saveStatus, onRetry = { state.retrySave() })
            }
            when {
                state.loading -> Box(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    YjSpinner(contentDescription = "正在准备编辑器")
                }

                state.loadError != null -> YjEmpty(
                    text = state.loadError.orEmpty(),
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    action = {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            YjButton(
                                text = "重试",
                                onClick = reload,
                                variant = YjButtonVariant.Secondary,
                            )
                            YjTextButton(text = "草稿箱", onClick = onOpenDrafts)
                        }
                    },
                )

                else -> {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        if (state.guildAvailable) {
                            FormLabel(text = "发布到")
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                SelectChip(
                                    label = "公共空间",
                                    selected = state.target == ComposeTarget.Public,
                                    contentDescription = "发布到公共空间",
                                    icon = YjIconType.World,
                                    modifier = Modifier.weight(1f),
                                    onClick = { state.chooseTarget(ComposeTarget.Public) },
                                )
                                SelectChip(
                                    label = if (state.guildName.isNotBlank()) "会馆（${state.guildName}）" else "我的会馆",
                                    selected = state.target == ComposeTarget.Guild,
                                    contentDescription = if (state.guildName.isNotBlank()) {
                                        "发布到会馆 ${state.guildName}"
                                    } else {
                                        "发布到我的会馆"
                                    },
                                    icon = YjIconType.Guild,
                                    modifier = Modifier.weight(1f),
                                    onClick = { state.chooseTarget(ComposeTarget.Guild) },
                                )
                            }
                            if (state.guildFallbackHint) {
                                HintText(text = "草稿原来的会馆已不可用，当前将发布到公共空间")
                            }
                        }

                        FormLabel(text = "分类")
                        CategoryPicker(
                            options = state.categoryOptions,
                            selected = state.currentCategory,
                            onSelect = { state.selectCategory(it) },
                        )

                        YjTextField(
                            value = state.title,
                            onValueChange = { state.updateTitle(it) },
                            label = "标题",
                            placeholder = "请输入标题…",
                            singleLine = true,
                            maxLines = 1,
                            imeAction = ImeAction.Next,
                            counter = "${codePointLength(state.title)}/$TITLE_MAX_LENGTH",
                        )

                        FormLabel(text = "正文")
                        BodyEditorCard(
                            blocks = state.blocks,
                            enabled = !state.publishing,
                            uploading = state.uploading,
                            pendingFocusId = state.pendingFocusId,
                            onTextChange = { id, text -> state.updateBlockText(id, text) },
                            onFocus = { id -> state.focusBlock(id) },
                            onAutoFocusDone = { id -> state.consumePendingFocus(id) },
                            onRemoveImage = { id -> state.removeBlock(id) },
                            onAddParagraph = { state.addParagraph() },
                            onInsertHeading = { state.insertHeading() },
                            onInsertQuote = { state.insertQuote() },
                            onPickImage = { if (!state.uploading) imagePicker.launch("image/*") },
                            onPreview = { previewVisible = true },
                        )

                        ScheduleSection(
                            enabled = state.scheduleEnabled,
                            value = state.scheduleInput,
                            error = state.scheduleError,
                            onToggle = { state.toggleSchedule(it) },
                            onValueChange = { state.updateScheduleInput(it) },
                        )

                        state.formError?.let { message -> ErrorText(text = message) }
                    }
                    PublishBar(
                        publishing = state.publishing,
                        uploading = state.uploading,
                        scheduled = state.scheduleEnabled,
                        charCount = state.bodyLength,
                        onPublish = { state.publish(onPublished) },
                    )
                }
            }
        }
        if (previewVisible) {
            PreviewDialog(
                html = state.bodyHtml,
                contentRepository = container.contentRepository,
                onDismiss = { previewVisible = false },
            )
        }
    }
}

/** 编辑器状态：加载草稿 / 会馆归属、自动保存、图片上传与发布。 */
private class ComposeState(
    private val repository: PostRepository,
    private val contentRepository: ContentRepository,
    private val userRepository: UserRepository,
    private val siteRepository: SiteRepository,
    private val toast: YjToastController,
    private val scope: CoroutineScope,
) {
    var loading by mutableStateOf(true)
        private set
    var loadError by mutableStateOf<String?>(null)
        private set
    var ready by mutableStateOf(false)
        private set

    var title by mutableStateOf("")
        private set
    var blocks by mutableStateOf<List<BodyBlock>>(listOf(BodyBlock.Paragraph()))
        private set
    var target by mutableStateOf(ComposeTarget.Public)
        private set
    var publicCategory by mutableStateOf(PUBLIC_CATEGORIES.first().key)
        private set
    var guildCategory by mutableStateOf("")
        private set
    var guildAvailable by mutableStateOf(false)
        private set
    var guildName by mutableStateOf("")
        private set
    var guildUuid by mutableStateOf("")
        private set
    var guildCategories by mutableStateOf<List<ComposeCategory>>(emptyList())
        private set
    var guildFallbackHint by mutableStateOf(false)
        private set
    var guildInfoFailed by mutableStateOf(false)
        private set
    private var originalContentHtml by mutableStateOf("")
    private var loadedContentHtml by mutableStateOf("")

    var scheduleEnabled by mutableStateOf(false)
        private set
    var scheduleInput by mutableStateOf("")
        private set
    var scheduleError by mutableStateOf<String?>(null)
        private set

    var draftId by mutableStateOf<String?>(null)
        private set
    var saveStatus by mutableStateOf<ComposeSaveStatus>(ComposeSaveStatus.Idle)
        private set
    var publishing by mutableStateOf(false)
        private set
    var uploading by mutableStateOf(false)
        private set
    var formError by mutableStateOf<String?>(null)
        private set
    var autoSaveEnabled by mutableStateOf(true)
        private set
    var activeBlockId by mutableStateOf("")
        private set
    var pendingFocusId by mutableStateOf<String?>(null)
        private set

    private var publishToken: String = ""
    private var draftCreation: CompletableDeferred<String?>? = null
    private val saveMutex = Mutex()

    val categoryOptions: List<ComposeCategory>
        get() = if (target == ComposeTarget.Guild) guildCategories.ifEmpty { PUBLIC_CATEGORIES } else PUBLIC_CATEGORIES

    val currentCategory: String
        get() = if (target == ComposeTarget.Guild) guildCategory else publicCategory

    val bodyHtml: String
        get() = ComposeHtml.toHtml(blocks)

    val bodyLength: Int
        get() = ComposeHtml.textLength(blocks)

    fun onLoggedOut() {
        if (ready) return
        loading = false
        loadError = "请先登录后再发帖"
    }

    suspend fun load(userId: String, draftIdArg: String?, guildSlugArg: String?) {
        if (ready) return
        loading = true
        loadError = null
        try {
            val memberGuild = loadMembership(userId)
            val requestedSlug = guildSlugArg?.takeIf { it.isNotBlank() }
            val lookupSlug = requestedSlug ?: memberGuild?.slug?.takeIf { it.isNotBlank() }
            var detail: GuildDetailResponse? = null
            if (lookupSlug != null) {
                detail = try {
                    contentRepository.guildDetail(lookupSlug)
                } catch (error: CancellationException) {
                    throw error
                } catch (_: Exception) {
                    null
                }
            }
            val detailGuild = detail?.guild
            if (detailGuild != null) {
                guildUuid = detailGuild.uuid
                guildName = detailGuild.name
                guildCategories = detailGuild.categories.mapNotNull { category ->
                    category.name.trim().takeIf { it.isNotEmpty() }?.let { ComposeCategory(it, it) }
                }
            } else if (memberGuild != null && (requestedSlug == null || requestedSlug == memberGuild.slug)) {
                guildUuid = memberGuild.uuid
                guildName = memberGuild.name
                guildCategories = emptyList()
            }
            guildAvailable = guildUuid.isNotBlank()

            if (requestedSlug != null && detailGuild == null) {
                guildInfoFailed = true
                guildUuid = ""
                guildName = ""
                guildCategories = emptyList()
                guildAvailable = false
                target = ComposeTarget.Public
            }

            if (draftIdArg != null) {
                val response = repository.draft(draftIdArg)
                val draft = response.draft
                    ?: throw ApiException(message = response.message ?: "草稿不存在或已被删除")
                applyDraft(draft)
            } else {
                publishToken = generatePublishToken()
                // 与 Web 一致：默认公共空间；只有显式带会馆入口时才默认发到会馆。
                val useGuild = requestedSlug != null && requestedSlug == memberGuild?.slug
                target = if (useGuild && guildAvailable) ComposeTarget.Guild else ComposeTarget.Public
                ensureCategorySelection()
            }
            if (guildInfoFailed) {
                formError = "会馆信息加载失败，已切换为公共空间；如需发到会馆请返回重试"
            }
            ready = true
            loadError = null
        } catch (error: CancellationException) {
            throw error
        } catch (error: Exception) {
            loadError = error.userMessage()
        } finally {
            loading = false
        }
    }

    private suspend fun loadMembership(userId: String): GuildMembershipDto? = try {
        userRepository.profile(userId).guild
    } catch (error: CancellationException) {
        throw error
    } catch (_: Exception) {
        null
    }

    private fun applyDraft(draft: PostDraftDto) {
        val loadedId = draft.id.takeIf { it.isNotBlank() }
        if (loadedId != null) draftId = loadedId
        title = draft.title.takeCodePoints(TITLE_MAX_LENGTH)
        originalContentHtml = draft.content
        blocks = ComposeHtml.fromHtml(draft.content).ifEmpty { listOf(BodyBlock.Paragraph()) }
        loadedContentHtml = ComposeHtml.toHtml(blocks)
        publishToken = draft.publishToken.trim().take(64).ifBlank { generatePublishToken() }
        if (draft.category.isNotBlank()) {
            if (PUBLIC_CATEGORIES.any { it.key == draft.category }) publicCategory = draft.category
            guildCategory = draft.category
        }
        if (!draft.scheduledAt.isNullOrBlank()) {
            val local = formatScheduleInput(draft.scheduledAt)
            if (local.isNotBlank()) {
                scheduleEnabled = true
                scheduleInput = local
            }
        }
        val belongsToTarget = draft.guildUuid.isNotBlank() && draft.guildUuid == guildUuid
        target = if (belongsToTarget) ComposeTarget.Guild else ComposeTarget.Public
        guildFallbackHint = draft.guildUuid.isNotBlank() && !belongsToTarget
        ensureCategorySelection()
    }

    private fun ensureCategorySelection() {
        if (target == ComposeTarget.Guild) {
            val options = guildCategories.ifEmpty { PUBLIC_CATEGORIES }
            if (options.none { it.key == guildCategory }) guildCategory = options.first().key
        } else if (PUBLIC_CATEGORIES.none { it.key == publicCategory }) {
            publicCategory = PUBLIC_CATEGORIES.first().key
        }
    }

    fun chooseTarget(value: ComposeTarget) {
        if (value == ComposeTarget.Guild && !guildAvailable) return
        target = value
        ensureCategorySelection()
        formError = null
    }

    fun selectCategory(key: String) {
        if (target == ComposeTarget.Guild) guildCategory = key else publicCategory = key
        formError = null
    }

    fun updateTitle(value: String) {
        title = value.takeCodePoints(TITLE_MAX_LENGTH)
        formError = null
        if (saveStatus == ComposeSaveStatus.Saved) saveStatus = ComposeSaveStatus.Idle
    }

    fun updateBlockText(id: String, text: String) {
        formError = null
        if (saveStatus == ComposeSaveStatus.Saved) saveStatus = ComposeSaveStatus.Idle
        blocks = blocks.map { block ->
            if (block.id != id) {
                block
            } else {
                when (block) {
                    is BodyBlock.Paragraph -> block.copy(text = text)
                    is BodyBlock.Heading -> block.copy(text = text)
                    is BodyBlock.Quote -> block.copy(text = text)
                    is BodyBlock.Image -> block
                }
            }
        }
    }

    fun focusBlock(id: String) {
        activeBlockId = id
    }

    fun consumePendingFocus(id: String) {
        if (pendingFocusId == id) pendingFocusId = null
    }

    fun addParagraph() = insertAfterActive(BodyBlock.Paragraph())

    fun insertHeading() = insertAfterActive(BodyBlock.Heading())

    fun insertQuote() = insertAfterActive(BodyBlock.Quote())

    private fun insertAfterActive(block: BodyBlock) {
        val list = blocks.toMutableList()
        val anchor = list.indexOfFirst { it.id == activeBlockId }
        val index = if (anchor >= 0) anchor + 1 else list.size
        list.add(index, block)
        if (block !is BodyBlock.Paragraph && list.getOrNull(index + 1) !is BodyBlock.Paragraph) {
            list.add(index + 1, BodyBlock.Paragraph())
        }
        blocks = list
        activeBlockId = block.id
        pendingFocusId = block.id
    }

    fun removeBlock(id: String) {
        val remaining = blocks.filterNot { it.id == id }
        blocks = remaining.ifEmpty { listOf(BodyBlock.Paragraph()) }
        if (activeBlockId == id) activeBlockId = ""
    }

    fun toggleSchedule(value: Boolean) {
        scheduleEnabled = value
        scheduleError = null
        if (value && scheduleInput.isBlank()) {
            scheduleInput = LocalDateTime.now().plusMinutes(10).format(SCHEDULE_INPUT_FORMAT)
        }
    }

    fun updateScheduleInput(value: String) {
        scheduleInput = value
        scheduleError = null
    }

    /** 只改标题/分类时保留原 HTML，避免 Web 富文本草稿被降级为纯文本。 */
    private fun contentHtml(): String {
        val current = ComposeHtml.toHtml(blocks)
        return if (originalContentHtml.isNotBlank() && current == loadedContentHtml) {
            originalContentHtml
        } else {
            current
        }
    }

    fun snapshot(): ComposeSnapshot = ComposeSnapshot(
        title = title,
        blocks = blocks,
        target = if (target == ComposeTarget.Guild) "guild" else "public",
        publicCategory = publicCategory,
        guildCategory = guildCategory,
        scheduleEnabled = scheduleEnabled,
        scheduleInput = scheduleInput,
        publishToken = publishToken,
    )

    fun restore(snapshot: ComposeSnapshot) {
        if (snapshot.title.isBlank() && snapshot.blocks.isEmpty()) return
        title = snapshot.title.takeCodePoints(TITLE_MAX_LENGTH)
        blocks = snapshot.blocks.ifEmpty { listOf(BodyBlock.Paragraph()) }
        target = if (snapshot.target == "guild" && guildAvailable) ComposeTarget.Guild else ComposeTarget.Public
        publicCategory = snapshot.publicCategory.ifBlank { publicCategory }
        guildCategory = snapshot.guildCategory.ifBlank { guildCategory }
        scheduleEnabled = snapshot.scheduleEnabled
        scheduleInput = snapshot.scheduleInput
        if (snapshot.publishToken.isNotBlank()) publishToken = snapshot.publishToken
        formError = null
        ensureCategorySelection()
    }

    fun currentRequest(): SaveDraftRequest = SaveDraftRequest(
        title = title.trim(),
        content = contentHtml(),
        category = currentCategory,
        guildUuid = if (target == ComposeTarget.Guild) guildUuid else "",
        scheduledAt = if (scheduleEnabled) parseScheduleInput(scheduleInput)?.toString().orEmpty() else "",
        publishToken = publishToken,
    )

    suspend fun saveDraft(request: SaveDraftRequest) {
        if (!ready || !autoSaveEnabled || publishing) return
        if (request.title.isBlank() && request.content.isBlank() && draftId == null) return
        val id = draftId ?: createDraftId() ?: return
        saveMutex.withLock {
            if (!autoSaveEnabled || publishing) return@withLock
            saveStatus = ComposeSaveStatus.Saving
            try {
                repository.saveDraft(id, request)
                saveStatus = ComposeSaveStatus.Saved
            } catch (error: CancellationException) {
                throw error
            } catch (error: ApiException) {
                if (error.httpStatus == 404) {
                    // 草稿在其它设备被删除：自动新建一份，避免每次保存都失败。
                    val recreated = repository.createDraft().takeIf { it.isNotBlank() }
                    if (recreated != null) {
                        draftId = recreated
                        repository.saveDraft(recreated, request)
                        saveStatus = ComposeSaveStatus.Saved
                    } else {
                        saveStatus = ComposeSaveStatus.Failed("草稿已失效，请新建帖子")
                    }
                } else {
                    saveStatus = ComposeSaveStatus.Failed(error.userMessage())
                }
            } catch (error: Exception) {
                saveStatus = ComposeSaveStatus.Failed(error.userMessage())
            }
        }
    }

    fun retrySave() {
        saveStatus = ComposeSaveStatus.Idle
        scope.launch { saveDraft(currentRequest()) }
    }

    private suspend fun createDraftId(): String? {
        draftId?.let { return it }
        val existing = draftCreation
        if (existing != null) return existing.await()
        val deferred = CompletableDeferred<String?>()
        draftCreation = deferred
        scope.launch {
            var created: String? = null
            try {
                created = repository.createDraft().takeIf { it.isNotBlank() }
            } catch (error: CancellationException) {
                deferred.complete(null)
                draftCreation = null
                throw error
            } catch (error: Exception) {
                saveStatus = ComposeSaveStatus.Failed(error.userMessage())
            }
            if (created != null && draftId == null) draftId = created
            deferred.complete(created)
            draftCreation = null
        }
        return deferred.await()
    }

    fun uploadImage(context: Context, uri: Uri) {
        if (uploading) return
        uploading = true
        toast.show("图片上传中…")
        scope.launch {
            var tempFile: File? = null
            try {
                val mime = context.contentResolver.getType(uri)
                    ?.takeIf { it.startsWith("image/") }
                    ?: "image/jpeg"
                val file = withContext(Dispatchers.IO) { copyImageToCache(context, uri, mime) }
                tempFile = file
                if (file.length() > MAX_IMAGE_BYTES) {
                    throw ApiException(message = "图片不能超过 ${MAX_IMAGE_BYTES / (1024 * 1024)}MB")
                }
                val uploaded = siteRepository.uploadMedia(file, mime, scene = "post_image")
                val url = uploaded.url.trim()
                if (url.isEmpty()) {
                    throw ApiException(message = uploaded.message ?: "图片上传失败，请稍后重试")
                }
                insertAfterActive(BodyBlock.Image(url = url))
                toast.success("图片已插入正文")
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                toast.error(error.userMessage())
            } finally {
                tempFile?.delete()
                uploading = false
            }
        }
    }

    fun publish(onPublished: (String) -> Unit) {
        if (publishing) return
        formError = null
        scheduleError = null
        val titleValue = title.trim()
        if (titleValue.isEmpty()) {
            formError = "请输入标题"
            return
        }
        if (codePointLength(titleValue) > TITLE_MAX_LENGTH) {
            formError = "标题最多 $TITLE_MAX_LENGTH 字"
            return
        }
        if (!ComposeHtml.hasContent(blocks)) {
            formError = "请输入正文"
            return
        }
        val categoryValue = currentCategory
        if (categoryValue.isBlank()) {
            formError = "请选择帖子分类"
            return
        }
        if (target == ComposeTarget.Guild && guildUuid.isBlank()) {
            formError = "会馆信息不可用，请切换到公共空间后再发布"
            return
        }
        var publishedAt: String? = null
        if (scheduleEnabled) {
            val parsed = parseScheduleInput(scheduleInput)
            if (parsed == null) {
                scheduleError = "格式错误，请使用 $SCHEDULE_INPUT_HINT"
                return
            }
            val now = Instant.now()
            val instant = parsed.toInstant()
            if (!instant.isAfter(now.plusSeconds(SCHEDULE_MIN_AHEAD_SECONDS))) {
                scheduleError = "定时发布时间需晚于当前时间 1 分钟"
                return
            }
            if (instant.isAfter(now.plusSeconds(SCHEDULE_MAX_AHEAD_SECONDS))) {
                scheduleError = "定时发布时间不能超过 365 天"
                return
            }
            publishedAt = parsed.toString()
        }
        val request = SaveDraftRequest(
            title = titleValue,
            content = contentHtml(),
            category = categoryValue,
            guildUuid = if (target == ComposeTarget.Guild) guildUuid else "",
            scheduledAt = publishedAt.orEmpty(),
            publishToken = publishToken,
        )
        publishing = true
        scope.launch {
            try {
                var publishedId: String? = null
                val currentDraftId = draftId
                if (currentDraftId != null) {
                    publishedId = try {
                        repository.publishDraft(currentDraftId, request)
                    } catch (error: ApiException) {
                        // 草稿已在别处删除：内容还在本地，按新帖兜底发布
                        if (error.httpStatus == 404) null else throw error
                    }
                }
                if (publishedId.isNullOrBlank()) {
                    // 草稿不存在时也走「新建草稿 → 发布」：利用 publish_token 保证重试不重复发帖。
                    val newDraftId = repository.createDraft()
                    publishedId = repository.publishDraft(newDraftId, request)
                }
                val finalId = publishedId.takeIf { !it.isNullOrBlank() }
                    ?: throw ApiException(message = "发布结果为空，请稍后重试")
                autoSaveEnabled = false
                toast.success(if (publishedAt != null) "已设置定时发布" else "发布成功")
                onPublished(finalId)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                formError = error.userMessage()
                toast.error(error.userMessage())
            } finally {
                publishing = false
            }
        }
    }
}

@Composable
private fun SaveStatusBar(status: ComposeSaveStatus, onRetry: () -> Unit) {
    val colors = YjDesign.colors
    val text = when (status) {
        ComposeSaveStatus.Idle -> "编辑内容会自动保存为草稿"
        ComposeSaveStatus.Saving -> "保存中…"
        ComposeSaveStatus.Saved -> "已保存"
        is ComposeSaveStatus.Failed -> "保存失败，点击重试"
    }
    val color = when (status) {
        ComposeSaveStatus.Idle -> colors.textTertiary
        ComposeSaveStatus.Saving -> colors.textSecondary
        ComposeSaveStatus.Saved -> colors.success
        is ComposeSaveStatus.Failed -> colors.danger
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surfaceAlt)
            .padding(horizontal = 16.dp, vertical = 2.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (status is ComposeSaveStatus.Failed) {
            YjTextButton(
                text = text,
                onClick = onRetry,
                color = color,
                modifier = Modifier.semantics { contentDescription = "保存失败，点击重试保存草稿" },
            )
        } else {
            YjText(
                text = text,
                style = YjDesign.typography.label,
                color = color,
                maxLines = 1,
                modifier = Modifier.padding(vertical = 8.dp),
            )
        }
    }
}

@Composable
private fun FormLabel(text: String) {
    YjText(
        text = text,
        style = YjDesign.typography.label,
        color = YjDesign.colors.textTertiary,
        modifier = Modifier.padding(start = 3.dp),
    )
}

@Composable
private fun HintText(text: String) {
    YjText(
        text = text,
        style = YjDesign.typography.label,
        color = YjDesign.colors.textTertiary,
        modifier = Modifier.padding(start = 3.dp),
    )
}

@Composable
private fun ErrorText(text: String) {
    YjText(
        text = text,
        style = YjDesign.typography.label,
        color = YjDesign.colors.danger,
        modifier = Modifier.padding(start = 3.dp),
    )
}

@Composable
private fun SelectChip(
    label: String,
    selected: Boolean,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    icon: YjIconType? = null,
) {
    val colors = YjDesign.colors
    Row(
        modifier = modifier
            .heightIn(min = 42.dp)
            .clip(YjDesign.shapes.pill)
            .background(if (selected) colors.primary else colors.surfaceAlt)
            .clickable(role = Role.RadioButton, onClick = onClick)
            .semantics { this.contentDescription = contentDescription }
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (icon != null) {
            YjIcon(
                type = icon,
                size = 15.dp,
                color = if (selected) colors.onPrimary else colors.textSecondary,
            )
        }
        YjText(
            text = label,
            style = YjDesign.typography.label,
            color = if (selected) colors.onPrimary else colors.textSecondary,
            maxLines = 1,
        )
    }
}

@Composable
private fun CategoryPicker(
    options: List<ComposeCategory>,
    selected: String,
    onSelect: (String) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        options.chunked(3).forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                row.forEach { category ->
                    SelectChip(
                        label = category.label,
                        selected = selected == category.key,
                        contentDescription = "分类 ${category.label}",
                        onClick = { onSelect(category.key) },
                    )
                }
            }
        }
    }
}

@Composable
private fun BodyEditorCard(
    blocks: List<BodyBlock>,
    enabled: Boolean,
    uploading: Boolean,
    pendingFocusId: String?,
    onTextChange: (String, String) -> Unit,
    onFocus: (String) -> Unit,
    onAutoFocusDone: (String) -> Unit,
    onRemoveImage: (String) -> Unit,
    onAddParagraph: () -> Unit,
    onInsertHeading: () -> Unit,
    onInsertQuote: () -> Unit,
    onPickImage: () -> Unit,
    onPreview: () -> Unit,
) {
    val colors = YjDesign.colors
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        blocks.forEachIndexed { index, block ->
            key(block.id) {
                when (block) {
                    is BodyBlock.Paragraph -> ParagraphField(
                        text = block.text,
                        placeholder = if (index == 0) "在此输入正文…" else "继续输入…",
                        enabled = enabled,
                        autoFocus = pendingFocusId == block.id,
                        onTextChange = { onTextChange(block.id, it) },
                        onFocus = { onFocus(block.id) },
                        onAutoFocusDone = { onAutoFocusDone(block.id) },
                    )

                    is BodyBlock.Heading -> HeadingField(
                        text = block.text,
                        enabled = enabled,
                        autoFocus = pendingFocusId == block.id,
                        onTextChange = { onTextChange(block.id, it) },
                        onFocus = { onFocus(block.id) },
                        onAutoFocusDone = { onAutoFocusDone(block.id) },
                    )

                    is BodyBlock.Quote -> QuoteField(
                        text = block.text,
                        enabled = enabled,
                        autoFocus = pendingFocusId == block.id,
                        onTextChange = { onTextChange(block.id, it) },
                        onFocus = { onFocus(block.id) },
                        onAutoFocusDone = { onAutoFocusDone(block.id) },
                    )

                    is BodyBlock.Image -> ImageBlockRow(
                        block = block,
                        onRemove = { onRemoveImage(block.id) },
                    )
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YjIconButton(
                type = YjIconType.Plus,
                onClick = onAddParagraph,
                contentDescription = "添加段落",
                enabled = enabled,
            )
            Spacer(Modifier.weight(1f))
            YjTextButton(
                text = "小标题",
                onClick = onInsertHeading,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = "插入小标题" },
            )
            YjTextButton(
                text = "引用",
                onClick = onInsertQuote,
                enabled = enabled,
                modifier = Modifier.semantics { contentDescription = "插入引用" },
            )
            YjTextButton(
                text = if (uploading) "上传中…" else "图片",
                onClick = onPickImage,
                enabled = enabled && !uploading,
                modifier = Modifier.semantics { contentDescription = "插入图片" },
            )
            YjTextButton(
                text = "预览",
                onClick = onPreview,
                modifier = Modifier.semantics { contentDescription = "预览正文" },
            )
        }
    }
}

@Composable
private fun ParagraphField(
    text: String,
    placeholder: String,
    enabled: Boolean,
    autoFocus: Boolean,
    onTextChange: (String) -> Unit,
    onFocus: () -> Unit,
    onAutoFocusDone: () -> Unit,
) {
    val colors = YjDesign.colors
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            try {
                focusRequester.requestFocus()
            } catch (_: IllegalStateException) {
                // 刚插入的块可能还没完成挂载，忽略即可
            }
            onAutoFocusDone()
        }
    }
    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 96.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { state -> if (state.isFocused) onFocus() },
        textStyle = YjDesign.typography.body.copy(
            color = if (enabled) colors.textPrimary else colors.textTertiary,
            lineHeight = 24.sp,
        ),
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { innerTextField ->
            Box {
                if (text.isEmpty()) {
                    YjText(
                        text = placeholder,
                        style = YjDesign.typography.body,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun HeadingField(
    text: String,
    enabled: Boolean,
    autoFocus: Boolean,
    onTextChange: (String) -> Unit,
    onFocus: () -> Unit,
    onAutoFocusDone: () -> Unit,
) {
    val colors = YjDesign.colors
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            try {
                focusRequester.requestFocus()
            } catch (_: IllegalStateException) {
                // 刚插入的块可能还没完成挂载，忽略即可
            }
            onAutoFocusDone()
        }
    }
    BasicTextField(
        value = text,
        onValueChange = onTextChange,
        enabled = enabled,
        singleLine = true,
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 44.dp)
            .focusRequester(focusRequester)
            .onFocusChanged { state -> if (state.isFocused) onFocus() },
        textStyle = YjDesign.typography.headline.copy(
            color = if (enabled) colors.textPrimary else colors.textTertiary,
        ),
        cursorBrush = SolidColor(colors.primary),
        decorationBox = { innerTextField ->
            Box(contentAlignment = Alignment.CenterStart) {
                if (text.isEmpty()) {
                    YjText(
                        text = "小标题",
                        style = YjDesign.typography.headline,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
                innerTextField()
            }
        },
    )
}

@Composable
private fun QuoteField(
    text: String,
    enabled: Boolean,
    autoFocus: Boolean,
    onTextChange: (String) -> Unit,
    onFocus: () -> Unit,
    onAutoFocusDone: () -> Unit,
) {
    val colors = YjDesign.colors
    val focusRequester = remember { FocusRequester() }
    LaunchedEffect(autoFocus) {
        if (autoFocus) {
            try {
                focusRequester.requestFocus()
            } catch (_: IllegalStateException) {
                // 刚插入的块可能还没完成挂载，忽略即可
            }
            onAutoFocusDone()
        }
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(colors.surfaceAlt)
            .padding(start = 10.dp, end = 12.dp, top = 10.dp, bottom = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .heightIn(min = 44.dp)
                .clip(RoundedCornerShape(2.dp))
                .background(colors.primary.copy(alpha = 0.55f)),
        )
        BasicTextField(
            value = text,
            onValueChange = onTextChange,
            enabled = enabled,
            modifier = Modifier
                .weight(1f)
                .heightIn(min = 60.dp)
                .focusRequester(focusRequester)
                .onFocusChanged { state -> if (state.isFocused) onFocus() },
            textStyle = YjDesign.typography.body.copy(
                color = if (enabled) colors.textSecondary else colors.textTertiary,
                lineHeight = 23.sp,
            ),
            cursorBrush = SolidColor(colors.primary),
            decorationBox = { innerTextField ->
                Box {
                    if (text.isEmpty()) {
                        YjText(
                            text = "引用内容",
                            style = YjDesign.typography.body,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    innerTextField()
                }
            },
        )
    }
}

@Composable
private fun ImageBlockRow(block: BodyBlock.Image, onRemove: () -> Unit) {
    val colors = YjDesign.colors
    val context = LocalContext.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .background(colors.surfaceAlt)
            .padding(10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        val previewUrl = resolveMediaUrl(block.url)
        if (previewUrl != null) {
            AsyncImage(
                model = ImageRequest.Builder(context).data(previewUrl).crossfade(true).build(),
                contentDescription = "已插入正文的图片",
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)),
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(
                modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(colors.surface),
                contentAlignment = Alignment.Center,
            ) {
                YjIcon(type = YjIconType.Image, size = 20.dp, color = colors.textTertiary)
            }
        }
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            YjText(text = "正文图片", style = YjDesign.typography.bodyStrong, color = colors.textPrimary, maxLines = 1)
            YjText(
                text = block.url,
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        YjIconButton(
            type = YjIconType.Close,
            onClick = onRemove,
            contentDescription = "移除这张图片",
        )
    }
}

@Composable
private fun ScheduleSection(
    enabled: Boolean,
    value: String,
    error: String?,
    onToggle: (Boolean) -> Unit,
    onValueChange: (String) -> Unit,
) {
    val colors = YjDesign.colors
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                YjText(
                    text = "定时发布",
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                YjText(
                    text = "到点后自动发布，未到时间前仅自己可见",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 2,
                )
            }
            ComposeSwitch(
                checked = enabled,
                onCheckedChange = onToggle,
                contentDescription = if (enabled) "关闭定时发布" else "开启定时发布",
            )
        }
        if (enabled) {
            YjTextField(
                value = value,
                onValueChange = onValueChange,
                label = "发布时间",
                placeholder = SCHEDULE_INPUT_HINT,
                singleLine = true,
                maxLines = 1,
                error = error,
                counter = "本地时区，格式 $SCHEDULE_INPUT_HINT",
            )
        }
    }
}

@Composable
private fun ComposeSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    contentDescription: String,
) {
    val colors = YjDesign.colors
    val thumbOffset by animateDpAsState(
        targetValue = if (checked) 20.dp else 2.dp,
        label = "compose-switch-thumb",
    )
    Box(
        modifier = Modifier
            .width(48.dp)
            .heightIn(min = 48.dp)
            .toggleable(
                value = checked,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            )
            .semantics { this.contentDescription = contentDescription },
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 26.dp)
                .clip(YjDesign.shapes.pill)
                .background(if (checked) colors.primary else colors.surfaceAlt),
        ) {
            Box(
                modifier = Modifier
                    .offset { IntOffset(thumbOffset.roundToPx(), 3.dp.roundToPx()) }
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(if (checked) colors.onPrimary else colors.textTertiary),
            )
        }
    }
}

@Composable
private fun PublishBar(
    publishing: Boolean,
    uploading: Boolean,
    scheduled: Boolean,
    charCount: Int,
    onPublish: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(YjDesign.colors.surface)
            .navigationBarsPadding()
            .imePadding()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        YjText(
            text = "正文 $charCount 字",
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
            modifier = Modifier.weight(1f),
        )
        YjButton(
            text = when {
                publishing -> "发布中…"
                scheduled -> "定时发布"
                else -> "发布"
            },
            onClick = onPublish,
            loading = publishing,
            enabled = !uploading,
            modifier = Modifier
                .width(132.dp)
                .semantics { contentDescription = if (scheduled) "定时发布帖子" else "发布帖子" },
        )
    }
}

@Composable
private fun PreviewDialog(html: String, contentRepository: ContentRepository, onDismiss: () -> Unit) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(YjDesign.colors.overlay)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 18.dp)
                    .clip(YjDesign.shapes.card)
                    .background(YjDesign.colors.surface)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    YjText(
                        text = "正文预览",
                        style = YjDesign.typography.subtitle,
                        color = YjDesign.colors.textPrimary,
                        modifier = Modifier.weight(1f),
                    )
                    YjIconButton(
                        type = YjIconType.Close,
                        onClick = onDismiss,
                        contentDescription = "关闭预览",
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 480.dp)
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (html.isBlank()) {
                        YjText(
                            text = "正文还是空的",
                            style = YjDesign.typography.body,
                            color = YjDesign.colors.textTertiary,
                        )
                    } else {
                        RichText(html = html, contentRepository = contentRepository)
                    }
                }
            }
        }
    }
}
