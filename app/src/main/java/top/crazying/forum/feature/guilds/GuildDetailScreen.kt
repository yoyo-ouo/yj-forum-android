package top.crazying.forum.feature.guilds

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjGuildLogo
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.core.util.guildLogoUrl
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.GuildDetailDto
import top.crazying.forum.data.remote.dto.GuildDetailResponse
import top.crazying.forum.data.remote.dto.GuildMyStateDto
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer

private class GuildDetailState {
    var category by mutableStateOf("")
    var detail by mutableStateOf<GuildDetailResponse?>(null)
    var detailLoading by mutableStateOf(true)
    var detailError by mutableStateOf<String?>(null)
    var posts by mutableStateOf<List<PostItemDto>>(emptyList())
    var postsLoading by mutableStateOf(true)
    var postsError by mutableStateOf<String?>(null)
    var page by mutableStateOf(1)
    var hasMore by mutableStateOf(false)
    var loadingMore by mutableStateOf(false)
    var cancelling by mutableStateOf(false)
}

private suspend fun GuildDetailState.loadDetail(repository: ContentRepository, slug: String) {
    detailLoading = true
    detailError = null
    try {
        detail = repository.guildDetail(slug)
    } catch (error: Exception) {
        detailError = guildErrorMessage(error)
    } finally {
        detailLoading = false
    }
}

private suspend fun GuildDetailState.loadPosts(
    repository: ContentRepository,
    slug: String,
    page: Int,
    append: Boolean,
) {
    if (append) loadingMore = true else postsLoading = true
    postsError = null
    try {
        val response = repository.guildPosts(slug, page, 20, category.takeIf { it.isNotBlank() })
        posts = if (append) posts + response.posts else response.posts
        hasMore = response.hasMore
        this.page = page
    } catch (error: Exception) {
        postsError = guildErrorMessage(error)
        if (!append) posts = emptyList()
    } finally {
        if (append) loadingMore = false else postsLoading = false
    }
}

/** 会馆二级：hero + 加入区 + 馆长条 + 帖子流；顶栏随滚动折叠。 */
@Composable
fun GuildDetailScreen(
    container: AppContainer,
    slug: String,
    onBack: () -> Unit,
    onOpenJoin: (String) -> Unit,
    onOpenProgress: (String) -> Unit,
    onOpenReport: (String) -> Unit,
    onOpenPost: (String) -> Unit = {},
    onOpenIntro: (String) -> Unit = {},
    onOpenLeader: (String) -> Unit = {},
    onOpenMembers: (String) -> Unit = {},
    onOpenUser: (String) -> Unit = {},
    onOpenCompose: (String) -> Unit = {},
) {
    val colors = YjDesign.colors
    val repository = container.contentRepository
    val scope = rememberCoroutineScope()
    val state = remember(slug) { GuildDetailState() }
    val listState = rememberLazyListState()
    var pendingDialog by remember(slug) { mutableStateOf(false) }

    LaunchedEffect(slug) {
        pendingDialog = false
        launch { state.loadDetail(repository, slug) }
        launch { state.loadPosts(repository, slug, 1, append = false) }
    }

    val collapsed by remember(slug) { derivedStateOf { listState.firstVisibleItemIndex > 0 } }
    val barAlpha by animateFloatAsState(
        targetValue = if (collapsed) 1f else 0f,
        label = "guild-detail-topbar-alpha",
    )

    LaunchedEffect(listState, slug) {
        snapshotFlow {
            val info = listState.layoutInfo
            val last = info.visibleItemsInfo.lastOrNull()?.index ?: -1
            last to info.totalItemsCount
        }.collect { (last, total) ->
            if (total > 0 && last >= total - 3 &&
                state.hasMore && !state.loadingMore && !state.postsLoading && state.postsError == null
            ) {
                state.loadPosts(repository, slug, state.page + 1, append = true)
            }
        }
    }

    val retryDetail: () -> Unit = {
        scope.launch { state.loadDetail(repository, slug) }
    }

    val cancelPending: () -> Unit = {
        if (!state.cancelling) {
            state.cancelling = true
            scope.launch {
                try {
                    repository.cancelJoinGuild(slug)
                    container.toast.success("申请已撤回")
                    pendingDialog = false
                    state.loadDetail(repository, slug)
                } catch (error: Exception) {
                    container.toast.error(guildErrorMessage(error))
                } finally {
                    state.cancelling = false
                }
            }
        }
    }

    val detail = state.detail
    val guild = detail?.guild

    Box(modifier = Modifier.fillMaxSize().background(colors.background)) {
        if (guild == null) {
            Column(modifier = Modifier.fillMaxSize()) {
                YjTopBar(title = "会馆", leading = { GuildBackButton(onBack) })
                when {
                    state.detailError != null -> GuildError(
                        message = state.detailError ?: "加载失败",
                        onRetry = retryDetail,
                        modifier = Modifier.weight(1f),
                    )
                    state.detailLoading -> GuildLoading(modifier = Modifier.weight(1f))
                    detail != null -> GuildError(
                        message = "会馆不存在或已关闭",
                        onRetry = retryDetail,
                        modifier = Modifier.weight(1f),
                    )
                    else -> GuildLoading(modifier = Modifier.weight(1f))
                }
            }
        } else {
            GuildDetailList(
                guild = guild,
                myState = detail.myState,
                state = state,
                listState = listState,
                onOpenJoin = { onOpenJoin(slug) },
                onOpenProgress = { onOpenProgress(slug) },
                onShowPending = { pendingDialog = true },
                onOpenReport = onOpenReport,
                onOpenPost = onOpenPost,
                onOpenIntro = onOpenIntro,
                onOpenLeader = onOpenLeader,
                onOpenMembers = onOpenMembers,
                onOpenUser = onOpenUser,
                onOpenCompose = onOpenCompose,
                onSelectCategory = { next ->
                    if (state.category != next) {
                        state.category = next
                        state.posts = emptyList()
                        state.postsLoading = true
                        scope.launch { state.loadPosts(repository, slug, 1, append = false) }
                    }
                },
                onRetryPosts = { scope.launch { state.loadPosts(repository, slug, 1, append = false) } },
                onRetryMore = { scope.launch { state.loadPosts(repository, slug, state.page + 1, append = true) } },
            )
            GuildDetailTopBar(barAlpha = barAlpha, guild = guild, onBack = onBack)
        }
    }

    if (pendingDialog && guild != null) {
        GuildPendingDialog(
            guildName = guild.name,
            busy = state.cancelling,
            onDismiss = { pendingDialog = false },
            onCancel = cancelPending,
            onOpenProgress = {
                pendingDialog = false
                onOpenProgress(slug)
            },
        )
    }
}

@Composable
private fun GuildDetailList(
    guild: GuildDetailDto,
    myState: GuildMyStateDto?,
    state: GuildDetailState,
    listState: LazyListState,
    onOpenJoin: () -> Unit,
    onOpenProgress: () -> Unit,
    onShowPending: () -> Unit,
    onOpenReport: (String) -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenIntro: (String) -> Unit,
    onOpenLeader: (String) -> Unit,
    onOpenMembers: (String) -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenCompose: (String) -> Unit,
    onSelectCategory: (String) -> Unit,
    onRetryPosts: () -> Unit,
    onRetryMore: () -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize().navigationBarsPadding(),
        contentPadding = PaddingValues(bottom = YjSpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        item(key = "hero") { GuildHero(guild = guild) }
        item(key = "announcements") {
            val announcements = guild.announcements
            if (announcements.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = YjSpacing.lg)
                        .clip(YjDesign.shapes.card)
                        .background(YjDesign.colors.surface)
                        .padding(YjSpacing.lg),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    YjText(
                        text = "会馆公告",
                        style = YjDesign.typography.label,
                        color = YjDesign.colors.primary,
                        maxLines = 1,
                    )
                    announcements.take(3).forEach { announcement ->
                        YjText(
                            text = announcement.content,
                            style = YjDesign.typography.body,
                            color = YjDesign.colors.textSecondary,
                            maxLines = 3,
                        )
                    }
                }
            }
        }
        item(key = "join") {
            Box(modifier = Modifier.padding(horizontal = YjSpacing.lg)) {
                GuildJoinArea(
                    guild = guild,
                    myState = myState,
                    onOpenJoin = onOpenJoin,
                    onOpenProgress = onOpenProgress,
                    onShowPending = onShowPending,
                )
            }
        }
        item(key = "leader") {
            Box(modifier = Modifier.padding(horizontal = YjSpacing.lg)) {
                GuildLeaderBar(guild = guild, onOpenLeader = { onOpenLeader(guild.slug) })
            }
        }
        item(key = "guild-links") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                YjTextButton(text = "会馆简介", onClick = { onOpenIntro(guild.slug) })
                YjTextButton(text = "会馆长", onClick = { onOpenLeader(guild.slug) })
                YjTextButton(text = "成员", onClick = { onOpenMembers(guild.slug) })
            }
        }
        item(key = "posts-header") {
            Column(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
                YjSectionTitle(
                    text = "帖子",
                    trailing = {
                        if (myState?.isMember == true) {
                            YjTextButton(text = "发帖", onClick = { onOpenCompose(guild.slug) })
                        } else {
                            YjText(
                                text = formatCount(guild.postCount),
                                style = YjDesign.typography.caption,
                                color = YjDesign.colors.textTertiary,
                                maxLines = 1,
                            )
                        }
                    },
                )
                if (myState?.isMember != true) {
                    YjText(
                        text = "加入会馆后才能在这里发帖",
                        style = YjDesign.typography.label,
                        color = YjDesign.colors.textTertiary,
                        maxLines = 1,
                    )
                }
                val categories = guild.categories
                if (categories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        GuildCategoryChip(
                            label = "全部",
                            active = state.category.isBlank(),
                            onClick = { onSelectCategory("") },
                        )
                        categories.forEach { category ->
                            GuildCategoryChip(
                                label = category.name,
                                active = state.category == category.name,
                                onClick = { onSelectCategory(category.name) },
                            )
                        }
                    }
                }
            }
        }
        items(items = state.posts) { post ->
            Box(modifier = Modifier.padding(horizontal = YjSpacing.lg)) {
                GuildPostCard(
                    post = post,
                    onReport = { onOpenReport(post.id) },
                    onClick = { onOpenPost(post.id) },
                )
            }
        }
        item(key = "posts-footer") {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                when {
                    state.postsLoading && state.posts.isEmpty() ->
                        YjSpinner(size = 22.dp, contentDescription = "加载帖子")
                    state.postsError != null && state.posts.isEmpty() -> {
                        YjText(
                            text = state.postsError ?: "加载失败",
                            style = YjDesign.typography.caption,
                            color = YjDesign.colors.danger,
                            textAlign = TextAlign.Center,
                        )
                        YjTextButton(text = "重试", onClick = onRetryPosts)
                    }
                    state.posts.isEmpty() -> YjText(
                        text = "还没有帖子",
                        style = YjDesign.typography.caption,
                        color = YjDesign.colors.textTertiary,
                    )
                    state.loadingMore -> YjSpinner(size = 20.dp, contentDescription = "加载更多")
                    state.postsError != null ->
                        YjTextButton(text = "加载失败，点击重试", onClick = onRetryMore)
                    !state.hasMore -> YjText(
                        text = "没有更多了",
                        style = YjDesign.typography.caption,
                        color = YjDesign.colors.textTertiary,
                    )
                    else -> Spacer(Modifier.height(1.dp))
                }
            }
        }
    }
}

/** 折叠顶栏：透明 → surface；返回按钮始终存在，标题 alpha 随 firstVisibleItemIndex 动画。 */
@Composable
private fun GuildDetailTopBar(barAlpha: Float, guild: GuildDetailDto, onBack: () -> Unit) {
    val colors = YjDesign.colors
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(colors.surface.copy(alpha = barAlpha))
            .statusBarsPadding()
            .height(YjSizes.topBarHeight)
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjIconButton(
            type = YjIconType.Back,
            onClick = onBack,
            contentDescription = "返回",
            tint = colors.textPrimary,
            background = colors.surface.copy(alpha = 0.85f * (1f - barAlpha)),
        )
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(start = 4.dp)
                .graphicsLayer { this.alpha = barAlpha },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            YjGuildLogo(
                url = guildLogoUrl(guild.logoFileId, guild.hasLogo),
                name = guild.name,
                colorHex = guild.themeColor,
                size = 26.dp,
            )
            YjText(
                text = guild.name,
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 1,
            )
        }
    }
}

/** hero：主题色扁平块（无渐变/高光）。 */
@Composable
private fun GuildHero(guild: GuildDetailDto) {
    val background = parseHexColor(guild.themeColor)
    val onHero = if (background.luminance() > 0.5f) Color(0xFF16211F) else Color.White
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(background)
            .statusBarsPadding()
            .padding(horizontal = YjSpacing.xl, vertical = YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        Spacer(Modifier.height(YjSizes.topBarHeight))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.lg),
        ) {
            YjGuildLogo(
                url = guildLogoUrl(guild.logoFileId, guild.hasLogo),
                name = guild.name,
                colorHex = guild.themeColor,
                size = 64.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                YjText(
                    text = guild.name,
                    style = YjDesign.typography.headline,
                    color = onHero,
                    maxLines = 2,
                )
                YjText(
                    text = "#${guild.id}",
                    style = YjDesign.typography.label,
                    color = onHero.copy(alpha = 0.72f),
                    maxLines = 1,
                )
            }
        }
        if (guild.intro.isNotBlank()) {
            YjText(
                text = guild.intro,
                style = YjDesign.typography.body,
                color = onHero.copy(alpha = 0.88f),
                maxLines = 4,
            )
        }
        YjText(
            text = "${formatCount(guild.memberCount)} 人 · ${formatCount(guild.postCount)} 帖 · 创建于 ${formatDate(guild.createdAt)}",
            style = YjDesign.typography.caption,
            color = onHero.copy(alpha = 0.85f),
            maxLines = 2,
        )
    }
}

/** 加入区状态矩阵（按优先级：已加入 > 本馆待审 > 他馆待审 > 历史申请 > 已在其他会馆 > 可申请）。 */
@Composable
private fun GuildJoinArea(
    guild: GuildDetailDto,
    myState: GuildMyStateDto?,
    onOpenJoin: () -> Unit,
    onOpenProgress: () -> Unit,
    onShowPending: () -> Unit,
) {
    val colors = YjDesign.colors
    val isMember = myState?.isMember == true
    val isLeader = myState?.isLeader == true
    val hasPending = myState?.hasPendingRequest == true
    val pendingElsewhere = myState?.pendingElsewhere
    val latestRequest = myState?.latestRequest
    val currentGuild = myState?.currentGuild

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .padding(YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        when {
            isMember -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    YjChip(text = "已加入")
                    if (isLeader) {
                        YjText(
                            text = "你是本馆馆长",
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                }
            }

            hasPending -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        YjText(
                            text = "审核中",
                            style = YjDesign.typography.bodyStrong,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        YjText(
                            text = "申请已提交，等待馆长审核",
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                            maxLines = 2,
                        )
                    }
                    YjButton(
                        text = "查看申请进度",
                        onClick = onShowPending,
                        variant = YjButtonVariant.Secondary,
                    )
                }
            }

            pendingElsewhere != null -> {
                val pendingName = pendingElsewhere.guild?.name?.takeIf { it.isNotBlank() } ?: "其他会馆"
                YjButton(
                    text = "审核中：「$pendingName」",
                    onClick = {},
                    modifier = Modifier.fillMaxWidth(),
                    enabled = false,
                )
                YjText(
                    text = "需等待对方会馆审核或先撤回申请",
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                )
            }

            latestRequest != null && (latestRequest.status == 2 || latestRequest.status == 3) -> {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        YjText(
                            text = joinStatusLabel(latestRequest.status),
                            style = YjDesign.typography.bodyStrong,
                            color = if (latestRequest.status == 2) colors.danger else colors.textTertiary,
                            maxLines = 1,
                        )
                        YjText(
                            text = "可查看申请详情",
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    YjButton(
                        text = "查看申请进度",
                        onClick = onOpenProgress,
                        variant = YjButtonVariant.Secondary,
                    )
                }
            }

            currentGuild != null && currentGuild.id != guild.id -> {
                YjText(
                    text = "你已加入「${currentGuild.name}」会馆，退出后才能申请其他会馆",
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                )
            }

            else -> {
                YjButton(
                    text = "申请加入",
                    onClick = onOpenJoin,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

/** 馆长条：头像、姓名、称号、馆长 chip、简介；无馆长显示占位。 */
@Composable
private fun GuildLeaderBar(guild: GuildDetailDto, onOpenLeader: () -> Unit = {}) {
    val colors = YjDesign.colors
    val leader = guild.leader
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(onClick = onOpenLeader)
            .padding(YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        YjText(
            text = "馆长",
            style = YjDesign.typography.label,
            color = colors.textTertiary,
            maxLines = 1,
        )
        if (leader == null || leader.name.isBlank()) {
            YjText(
                text = "馆长虚位以待",
                style = YjDesign.typography.body,
                color = colors.textTertiary,
                maxLines = 1,
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                YjAvatar(url = resolveMediaUrl(leader.avatar), name = leader.name, size = 44.dp)
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    ) {
                        YjText(
                            text = leader.name,
                            style = YjDesign.typography.bodyStrong,
                            color = colors.textPrimary,
                            maxLines = 1,
                        )
                        YjChip(text = "馆长")
                    }
                    val title = leader.title
                    if (title.isNotBlank()) {
                        YjText(
                            text = title,
                            style = YjDesign.typography.caption,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                }
            }
            val intro = leader.intro.ifBlank { leader.bio.ifBlank { guild.leaderBio } }
            if (intro.isNotBlank()) {
                YjText(
                    text = intro,
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                    maxLines = 3,
                )
            }
        }
    }
}

@Composable
private fun GuildCategoryChip(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .height(32.dp)
            .clip(YjDesign.shapes.pill)
            .background(if (active) YjDesign.colors.primarySoft else YjDesign.colors.surface)
            .clickable(role = androidx.compose.ui.semantics.Role.Tab, onClick = onClick)
            .padding(horizontal = 12.dp),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = label,
            style = if (active) YjDesign.typography.bodyStrong else YjDesign.typography.body,
            color = if (active) YjDesign.colors.primary else YjDesign.colors.textSecondary,
            maxLines = 1,
        )
    }
}

/** 会馆帖子卡：标题在头像右侧、摘要全宽靠左、统计靠右、最右三点举报；不显示会馆 tag。 */
@Composable
private fun GuildPostCard(post: PostItemDto, onReport: () -> Unit, onClick: () -> Unit = {}) {
    val colors = YjDesign.colors
    val summary = remember(post.summary) { post.summary.replace(Regex("<[^>]+>"), "").trim() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(onClick = onClick)
            .padding(YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            YjAvatar(url = resolveMediaUrl(post.userAvatar), name = post.userName, size = YjSizes.avatarMd)
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                YjText(
                    text = post.title.trim().ifBlank { "无标题" },
                    style = YjDesign.typography.subtitle,
                    color = colors.textPrimary,
                    maxLines = 2,
                )
                YjText(
                    text = listOf(post.userName, timeAgo(post.createdAt))
                        .filter { it.isNotBlank() }
                        .joinToString(" · "),
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
        if (summary.isNotBlank()) {
            YjText(
                text = summary,
                style = YjDesign.typography.body,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            Spacer(Modifier.weight(1f))
            PostStat(type = YjIconType.Eye, text = formatCount(post.views))
            PostStat(type = YjIconType.Like, text = formatCount(post.likes))
            PostStat(type = YjIconType.Comment, text = formatCount(post.commentCount))
            YjIconButton(
                type = YjIconType.Dots,
                onClick = onReport,
                contentDescription = "举报帖子",
                tint = colors.textTertiary,
            )
        }
    }
}

@Composable
private fun PostStat(type: YjIconType, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        YjIcon(type = type, size = 15.dp, color = YjDesign.colors.textTertiary)
        YjText(
            text = text,
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

/** 待审模态框：自建 Dialog（YjConfirmDialog 的取消会映射到 onDismiss，会误撤销）。 */
@Composable
private fun GuildPendingDialog(
    guildName: String,
    busy: Boolean,
    onDismiss: () -> Unit,
    onCancel: () -> Unit,
    onOpenProgress: () -> Unit,
) {
    val colors = YjDesign.colors
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnClickOutside = true,
            dismissOnBackPress = true,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.overlay)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .clip(YjDesign.shapes.card)
                    .background(colors.surface)
                    .padding(20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjText(
                    text = "申请正在审核",
                    style = YjDesign.typography.subtitle,
                    color = colors.textPrimary,
                )
                YjText(
                    text = "你已提交加入「$guildName」的申请，请等待馆长审核",
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                )
                Spacer(Modifier.height(YjSpacing.xs))
                Row(horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm)) {
                    YjButton(
                        text = "撤销申请",
                        onClick = onCancel,
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                        loading = busy,
                        variant = YjButtonVariant.Secondary,
                    )
                    YjButton(
                        text = "查看进度",
                        onClick = onOpenProgress,
                        modifier = Modifier.weight(1f),
                        enabled = !busy,
                    )
                }
            }
        }
    }
}
