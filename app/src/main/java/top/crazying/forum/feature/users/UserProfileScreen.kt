package top.crazying.forum.feature.users

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjDivider
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSkeleton
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.CharacterSheetDto
import top.crazying.forum.data.remote.dto.PostItemDto
import top.crazying.forum.data.remote.dto.ReplyItemDto
import top.crazying.forum.di.AppContainer

/**
 * 用户主页：头部档案/统计/关注 + 帖子/评论/收藏/角色/关于五个页签。
 * onOpenArticle 为路由签名保留（本页没有文章页签）。
 */
@Suppress("UNUSED_PARAMETER")
@Composable
fun UserProfileScreen(
    container: AppContainer,
    userId: String,
    onBack: () -> Unit,
    onOpenPost: (String) -> Unit,
    onOpenArticle: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onOpenRelations: (String, String) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenMessages: () -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    val state = remember(container, userId) { UserProfileState(container, scope) }
    var tab by rememberSaveable(userId) { mutableStateOf(UserTab.Posts) }
    val listState = rememberLazyListState()

    LaunchedEffect(userId) {
        state.load(userId)
    }
    LaunchedEffect(tab, state.user?.id) {
        state.ensureTab(tab, userId)
    }
    LaunchedEffect(tab) {
        listState.scrollToItem(0)
    }
    LaunchedEffect(listState, tab, state.user?.id) {
        snapshotFlow { listState.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: -1 }
            .collect { lastVisible ->
                val total = listState.layoutInfo.totalItemsCount
                if (total > 0 && lastVisible >= total - 3) {
                    state.loadMore(tab, userId)
                }
            }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = state.user?.name?.takeIf { it.isNotBlank() } ?: "用户主页",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
            actions = {
                if (state.isSelf) {
                    YjIconButton(YjIconType.Mail, onOpenMessages, contentDescription = "消息")
                }
            },
        )
        when {
            state.profile == null && state.loading -> Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                YjSpinner(contentDescription = "加载中")
            }

            state.profile == null -> UserErrorBlock(
                message = state.error ?: "用户不存在",
                onRetry = { state.load(userId) },
                modifier = Modifier.fillMaxSize(),
            )

            else -> UserProfileContent(
                state = state,
                userId = userId,
                tab = tab,
                onSelectTab = { tab = it },
                listState = listState,
                onOpenPost = onOpenPost,
                onOpenCharacter = onOpenCharacter,
                onOpenRelations = onOpenRelations,
                onOpenSettings = onOpenSettings,
            )
        }
    }
}

@Composable
private fun UserProfileContent(
    state: UserProfileState,
    userId: String,
    tab: UserTab,
    onSelectTab: (UserTab) -> Unit,
    listState: LazyListState,
    onOpenPost: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
    onOpenRelations: (String, String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    LazyColumn(
        state = listState,
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = YjSpacing.xxl),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        item(key = "user-header") {
            UserHeader(
                state = state,
                userId = userId,
                onOpenRelations = onOpenRelations,
                onOpenSettings = onOpenSettings,
            )
        }
        item(key = "user-tabs") {
            UserTabBar(selected = tab, onSelect = onSelectTab)
        }
        when (tab) {
            UserTab.Posts -> userPagedSection(
                result = state.posts,
                keyPrefix = "user-posts",
                emptyText = "还没有发布帖子",
                keySelector = { it.id },
                onRetry = { state.retryTab(UserTab.Posts, userId) },
            ) { post ->
                UserPostRow(post = post, onClick = { onOpenPost(post.id) })
            }

            UserTab.Comments -> userPagedSection(
                result = state.comments,
                keyPrefix = "user-comments",
                emptyText = "还没有发表评论",
                keySelector = { it.id },
                onRetry = { state.retryTab(UserTab.Comments, userId) },
            ) { comment ->
                UserCommentRow(comment = comment, onClick = { onOpenPost(comment.postId) })
            }

            UserTab.Favorites -> userPagedSection(
                result = state.favorites,
                keyPrefix = "user-favorites",
                emptyText = "还没有收藏帖子",
                keySelector = { it.id },
                onRetry = { state.retryTab(UserTab.Favorites, userId) },
            ) { post ->
                UserPostRow(post = post, favorite = true, onClick = { onOpenPost(post.id) })
            }

            UserTab.Characters -> charactersSection(
                state = state,
                userId = userId,
                onOpenCharacter = onOpenCharacter,
            )

            UserTab.About -> item(key = "user-about") { UserAboutCard(state = state) }
        }
    }
}

// ---------- 头部 ----------

@Composable
private fun UserHeader(
    state: UserProfileState,
    userId: String,
    onOpenRelations: (String, String) -> Unit,
    onOpenSettings: () -> Unit,
) {
    val colors = YjDesign.colors
    val profile = state.profile ?: return
    val user = profile.user ?: return
    YjCard(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YjAvatar(url = resolveMediaUrl(user.avatar), name = user.name, size = 64.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    YjText(
                        text = user.name.ifBlank { "未命名" },
                        modifier = Modifier.weight(1f, fill = false),
                        style = YjDesign.typography.subtitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    if (user.prefix.isNotBlank()) UserPrefixChip(user.prefix)
                    if (state.mutual) {
                        YjChip(
                            text = "互关",
                            background = colors.success.copy(alpha = 0.12f),
                            contentColor = colors.success,
                        )
                    }
                }
                YjText(
                    text = user.intro.ifBlank { "这个人很懒，什么都没留下~" },
                    style = YjDesign.typography.body,
                    color = colors.textSecondary,
                    maxLines = 3,
                )
            }
        }
        Row(
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserMeta("性别", genderLabel(user.gender))
            UserMeta("年龄", userAgeText(user.age))
            if (user.region.isNotBlank()) UserMeta("地区", user.region)
        }
        val guild = profile.guild
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            YjText(
                text = "会馆",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
            if (guild != null) {
                YjChip(
                    text = guild.name,
                    background = parseHexColor(guild.themeColor),
                    contentColor = Color.White,
                )
                if (profile.isLeader) {
                    YjChip(
                        text = "馆长",
                        background = colors.warning.copy(alpha = 0.14f),
                        contentColor = colors.warning,
                    )
                }
            } else {
                YjText(
                    text = "未加入会馆",
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
        }
        YjText(
            text = "注册于 ${userJoinedText(user.createdAt)}",
            style = YjDesign.typography.label,
            color = colors.textTertiary,
            maxLines = 1,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            UserStatCell(formatCount(profile.stats?.postCount ?: 0), "帖子", Modifier.weight(1f))
            UserStatCell(formatCount(profile.stats?.totalLikes ?: 0), "获赞", Modifier.weight(1f))
            UserStatCell(formatCount(profile.stats?.totalViews ?: 0), "浏览", Modifier.weight(1f))
            UserStatCell(user.spirit.toString(), "灵力", Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.xxxl, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            UserStatCell(
                value = formatCount(profile.followStats?.followingCount ?: 0),
                label = "关注",
                onClick = { onOpenRelations(userId, "following") },
            )
            UserStatCell(
                value = formatCount(profile.followStats?.followerCount ?: 0),
                label = "粉丝",
                onClick = { onOpenRelations(userId, "followers") },
            )
        }
        if (state.isSelf) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjButton(
                    text = "编辑资料",
                    onClick = onOpenSettings,
                    modifier = Modifier.weight(1f),
                    variant = YjButtonVariant.Secondary,
                )
                YjButton(
                    text = if (state.signedToday) "今日已签到" else "签到 +10",
                    onClick = { state.signIn() },
                    modifier = Modifier.weight(1f),
                    enabled = !state.signedToday && !state.signingIn,
                    loading = state.signingIn,
                )
            }
        } else {
            YjButton(
                text = if (state.following) "已关注" else "+ 关注",
                onClick = { state.toggleFollow(userId) },
                modifier = Modifier.fillMaxWidth(),
                loading = state.followBusy,
                variant = if (state.following) YjButtonVariant.Secondary else YjButtonVariant.Primary,
            )
        }
    }
}

@Composable
private fun UserPrefixChip(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(YjDesign.colors.success)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        YjText(text = text, style = YjDesign.typography.label, color = YjDesign.colors.onPrimary, maxLines = 1)
    }
}

@Composable
private fun UserMeta(label: String, value: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        YjText(text = "$label：", style = YjDesign.typography.label, color = YjDesign.colors.textTertiary, maxLines = 1)
        YjText(text = value, style = YjDesign.typography.label, color = YjDesign.colors.textSecondary, maxLines = 1)
    }
}

@Composable
private fun UserStatCell(
    value: String,
    label: String,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    val clickModifier = if (onClick != null) {
        Modifier
            .clip(YjDesign.shapes.cardSmall)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(vertical = YjSpacing.xs)
    } else {
        Modifier.padding(vertical = YjSpacing.xs)
    }
    Column(
        modifier = modifier.then(clickModifier),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        YjText(
            text = value,
            style = YjDesign.typography.subtitle,
            color = if (onClick != null) colors.primary else colors.textPrimary,
            maxLines = 1,
        )
        YjText(
            text = label,
            style = YjDesign.typography.label,
            color = colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun UserTabBar(selected: UserTab, onSelect: (UserTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg, vertical = 2.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        UserTab.entries.forEach { tab ->
            val active = tab == selected
            val interaction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(YjDesign.shapes.pill)
                    .background(if (active) YjDesign.colors.primarySoft else Color.Transparent)
                    .clickable(
                        interactionSource = interaction,
                        indication = null,
                        role = Role.Tab,
                        onClick = { onSelect(tab) },
                    )
                    .semantics { this.selected = active },
                contentAlignment = Alignment.Center,
            ) {
                YjText(
                    text = tab.label,
                    style = if (active) YjDesign.typography.bodyStrong else YjDesign.typography.body,
                    color = if (active) YjDesign.colors.primary else YjDesign.colors.textTertiary,
                    maxLines = 1,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

// ---------- 列表 ----------

private fun <T> LazyListScope.userPagedSection(
    result: UserPaged<T>,
    keyPrefix: String,
    emptyText: String,
    keySelector: (T) -> String,
    onRetry: () -> Unit,
    itemContent: @Composable (T) -> Unit,
) {
    val error = result.error
    when {
        result.items.isEmpty() && result.loading -> item(key = "$keyPrefix-loading") { UserLoadingBlock() }
        result.items.isEmpty() && error != null -> item(key = "$keyPrefix-error") {
            UserErrorBlock(message = error, onRetry = onRetry)
        }

        result.items.isEmpty() -> item(key = "$keyPrefix-empty") {
            YjEmpty(text = emptyText, modifier = Modifier.fillMaxWidth())
        }

        else -> {
            items(result.items, key = { item -> "$keyPrefix-${keySelector(item)}" }) { item ->
                itemContent(item)
            }
            if (result.loadingMore) {
                item(key = "$keyPrefix-more") { UserMoreLoadingRow() }
            } else if (!result.hasMore) {
                item(key = "$keyPrefix-end") { UserEndRow() }
            }
        }
    }
}

private fun LazyListScope.charactersSection(
    state: UserProfileState,
    userId: String,
    onOpenCharacter: (String) -> Unit,
) {
    val sheets = state.characters
    val error = state.charactersError
    when {
        sheets.isEmpty() && state.charactersLoading -> item(key = "user-characters-loading") { UserLoadingBlock() }
        sheets.isEmpty() && error != null -> item(key = "user-characters-error") {
            UserErrorBlock(message = error, onRetry = { state.loadCharacters(userId) })
        }

        sheets.isEmpty() -> item(key = "user-characters-empty") {
            YjEmpty(text = "还没有角色设定", modifier = Modifier.fillMaxWidth())
        }

        else -> items(sheets, key = { "user-character-${it.id}" }) { sheet ->
            UserCharacterRow(sheet = sheet, onClick = { onOpenCharacter(sheet.id) })
        }
    }
}

@Composable
private fun UserPostRow(post: PostItemDto, favorite: Boolean = false, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开帖子",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (favorite) YjChip(text = "收藏")
            YjChip(text = userCategoryLabel(post.category))
            val guildName = post.guildName?.takeIf { it.isNotBlank() }
            if (guildName != null) {
                YjChip(
                    text = guildName,
                    background = parseHexColor(post.guildThemeColor),
                    contentColor = Color.White,
                )
            }
        }
        if (post.title.isNotBlank()) {
            YjText(
                text = post.title,
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 2,
            )
        }
        if (post.summary.isNotBlank()) {
            YjText(
                text = post.summary,
                style = YjDesign.typography.body,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            YjText(
                text = timeAgo(post.createdAt ?: post.publishedAt),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            UserMiniStat(YjIconType.Eye, post.views)
            UserMiniStat(YjIconType.Like, post.likes)
            UserMiniStat(YjIconType.Comment, post.commentCount)
        }
    }
}

@Composable
private fun UserCommentRow(comment: ReplyItemDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开帖子",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            YjText(
                text = "评论于「${comment.postTitle.ifBlank { "帖子" }}」",
                modifier = Modifier.weight(1f),
                style = YjDesign.typography.label,
                color = colors.primary,
                maxLines = 1,
            )
            YjText(
                text = timeAgo(comment.createdAt),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
        val text = stripHtmlText(comment.content)
        if (text.isNotBlank()) {
            YjText(
                text = text.take(160),
                style = YjDesign.typography.body,
                color = colors.textSecondary,
                maxLines = 3,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            YjIcon(type = YjIconType.Like, size = 14.dp, color = colors.textTertiary)
            YjText(
                text = formatCount(comment.likes),
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
            Spacer(Modifier.weight(1f))
            YjText(
                text = "点击查看帖子",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun UserCharacterRow(sheet: CharacterSheetDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.lg)
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClickLabel = "打开角色卡",
                onClick = onClick,
            )
            .padding(YjSpacing.md),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjAvatar(url = resolveMediaUrl(sheet.avatar), name = sheet.name, size = 46.dp)
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                YjText(
                    text = sheet.name.ifBlank { "未命名角色" },
                    modifier = Modifier.weight(1f, fill = false),
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (sheet.title.isNotBlank()) YjChip(text = sheet.title)
                YjText(
                    text = "♥ ${formatCount(sheet.likeCount)}",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
            if (sheet.alias.isNotBlank()) {
                YjText(
                    text = "别称 · ${sheet.alias}",
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            if (sheet.abilities.isNotEmpty()) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    sheet.abilities.take(2).forEach { ability ->
                        val label = if (ability.detail.isBlank()) ability.category else "${ability.category} · ${ability.detail}"
                        YjChip(text = label, modifier = Modifier.weight(1f, fill = false))
                    }
                }
            }
        }
    }
}

@Composable
private fun UserMiniStat(icon: YjIconType, value: Int) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
    ) {
        YjIcon(type = icon, size = 14.dp, color = YjDesign.colors.textTertiary)
        YjText(
            text = formatCount(value),
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

/** 服务端分类是 key；兼容直接返回中文的旧数据（与帖子卡口径一致）。 */
private fun userCategoryLabel(raw: String): String = when (raw) {
    "general", "综合" -> "综合"
    "talk", "闲聊" -> "闲聊"
    "question", "求助" -> "求助"
    "share", "分享" -> "分享"
    "creative", "创意", "创作" -> "创作"
    else -> raw.ifBlank { "综合" }
}

// ---------- 关于 ----------

@Composable
private fun UserAboutCard(state: UserProfileState) {
    val profile = state.profile ?: return
    val user = profile.user ?: return
    YjCard(modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg)) {
        YjText(text = "关于", style = YjDesign.typography.subtitle, color = YjDesign.colors.textPrimary)
        UserInfoRow("会馆", profile.guild?.name ?: "未加入会馆")
        if (profile.isLeader) UserInfoRow("身份", "馆长")
        UserInfoRow("性别", genderLabel(user.gender))
        UserInfoRow("年龄", userAgeText(user.age))
        UserInfoRow("地区", user.region.ifBlank { "保密" })
        UserInfoRow("灵力值", user.spirit.toString())
        UserInfoRow("注册时间", userJoinedText(user.createdAt))
        if (user.intro.isNotBlank()) {
            YjDivider()
            YjText(text = "简介", style = YjDesign.typography.label, color = YjDesign.colors.textTertiary)
            YjText(text = user.intro, style = YjDesign.typography.body, color = YjDesign.colors.textSecondary)
        }
    }
}

@Composable
private fun UserInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjText(
            text = label,
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
        Spacer(Modifier.weight(1f))
        YjText(
            text = value,
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textSecondary,
            maxLines = 2,
            textAlign = TextAlign.End,
        )
    }
}

// ---------- 通用占位 ----------

@Composable
private fun UserLoadingBlock() {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = YjSpacing.lg, vertical = YjSpacing.sm),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        repeat(3) {
            YjSkeleton(height = 72.dp)
        }
    }
}

@Composable
private fun UserErrorBlock(message: String, onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier.fillMaxWidth().padding(YjSpacing.xxl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        YjText(
            text = message,
            style = YjDesign.typography.body,
            color = YjDesign.colors.danger,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(YjSpacing.md))
        YjButton(text = "重试", onClick = onRetry, variant = YjButtonVariant.Secondary)
    }
}

@Composable
private fun UserMoreLoadingRow() {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.md),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        YjSpinner(size = 18.dp, strokeWidth = 2.dp, contentDescription = "加载更多")
        Spacer(Modifier.width(YjSpacing.sm))
        YjText(
            text = "加载中…",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}

@Composable
private fun UserEndRow() {
    Box(
        modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.md),
        contentAlignment = Alignment.Center,
    ) {
        YjText(
            text = "没有更多了",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
    }
}
