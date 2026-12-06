package top.crazying.forum.feature.guilds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjPullRefresh
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.GuildMemberDto
import top.crazying.forum.data.repository.FeedRepository
import top.crazying.forum.di.AppContainer

private fun memberKey(member: GuildMemberDto): String =
    if (member.kind == "character" && member.characterId.isNotBlank()) {
        "character:${member.characterId}"
    } else {
        "member:${member.id}"
    }

/** 会馆成员：分页 + 下拉刷新；馆长徽标；设定角色跳角色卡，普通成员跳用户主页。 */
private class GuildMembersState(
    private val repository: FeedRepository,
    private val scope: CoroutineScope,
    private val slug: String,
) {
    var members by mutableStateOf<List<GuildMemberDto>>(emptyList())
        private set
    var page by mutableStateOf(1)
        private set
    var hasMore by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var refreshing by mutableStateOf(false)
        private set
    var loadingMore by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set
    var errorFromRefresh by mutableStateOf(false)
        private set

    fun refresh() {
        if (loading || refreshing) return
        val initial = members.isEmpty()
        if (initial) loading = true else refreshing = true
        error = null
        scope.launch {
            try {
                val response = repository.guildMembers(slug, 1)
                members = response.members
                page = response.page.coerceAtLeast(1)
                hasMore = response.hasMore
                errorFromRefresh = false
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = guildErrorMessage(e)
                errorFromRefresh = true
            } finally {
                loading = false
                refreshing = false
            }
        }
    }

    fun loadMore() {
        if (loading || refreshing || loadingMore || !hasMore) return
        loadingMore = true
        scope.launch {
            val next = page + 1
            try {
                val response = repository.guildMembers(slug, next)
                val known = members.mapTo(HashSet()) { memberKey(it) }
                members = members + response.members.filter { memberKey(it) !in known }
                page = response.page.coerceAtLeast(next)
                hasMore = response.hasMore
                error = null
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = guildErrorMessage(e)
                errorFromRefresh = false
            } finally {
                loadingMore = false
            }
        }
    }
}

@Composable
fun GuildMembersScreen(
    container: AppContainer,
    slug: String,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    onOpenCharacter: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.feedRepository
    val scope = rememberCoroutineScope()
    val state = remember(slug) { GuildMembersState(repository, scope, slug) }
    val listState = rememberLazyListState()

    LaunchedEffect(slug) { state.refresh() }
    LaunchedEffect(listState, state) {
        snapshotFlow {
            val info = listState.layoutInfo
            (info.visibleItemsInfo.lastOrNull()?.index ?: -1) to info.totalItemsCount
        }.collect { (last, total) ->
            if (total > 0 && last >= total - 3) state.loadMore()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .navigationBarsPadding(),
    ) {
        YjTopBar(
            title = "会馆成员",
            leading = { GuildBackButton(onBack) },
        )
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                state.loading && state.members.isEmpty() -> GuildLoading()

                state.members.isEmpty() && state.error != null -> GuildError(
                    message = state.error ?: "成员加载失败",
                    onRetry = { state.refresh() },
                )

                state.members.isEmpty() -> Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.Center,
                ) {
                    YjEmpty(
                        text = "还没有成员",
                        modifier = Modifier.fillMaxWidth(),
                        action = { YjTextButton(text = "刷新", onClick = { state.refresh() }) },
                    )
                }

                else -> YjPullRefresh(
                    refreshing = state.refreshing,
                    onRefresh = { state.refresh() },
                ) {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = YjSpacing.lg,
                            end = YjSpacing.lg,
                            top = YjSpacing.sm,
                            bottom = YjSpacing.xxl,
                        ),
                        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                    ) {
                        item(key = "members-header") {
                            Column(
                                modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.xs),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                YjText(
                                    text = "馆长与成员",
                                    style = YjDesign.typography.subtitle,
                                    color = colors.textPrimary,
                                    maxLines = 1,
                                )
                                YjText(
                                    text = "设定角色会以角色名单独展示",
                                    style = YjDesign.typography.caption,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                )
                            }
                        }
                        items(items = state.members, key = { memberKey(it) }) { member ->
                            GuildMemberRow(
                                member = member,
                                onClick = {
                                    if (member.kind == "character" && member.characterId.isNotBlank()) {
                                        onOpenCharacter(member.characterId)
                                    } else {
                                        onOpenUser(member.id)
                                    }
                                },
                            )
                        }
                        item(key = "members-footer") {
                            MembersFooter(
                                loadingMore = state.loadingMore,
                                hasMore = state.hasMore,
                                error = state.error,
                                errorFromRefresh = state.errorFromRefresh,
                                onLoadMore = { state.loadMore() },
                                onRetry = { if (state.errorFromRefresh) state.refresh() else state.loadMore() },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MembersFooter(
    loadingMore: Boolean,
    hasMore: Boolean,
    error: String?,
    errorFromRefresh: Boolean,
    onLoadMore: () -> Unit,
    onRetry: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(top = YjSpacing.sm),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        when {
            loadingMore -> YjSpinner(size = 22.dp, contentDescription = "加载更多成员")

            error != null && !errorFromRefresh -> {
                YjText(
                    text = error,
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.danger,
                    textAlign = TextAlign.Center,
                )
                YjTextButton(text = "重试", onClick = onRetry)
            }

            hasMore -> YjButton(
                text = "加载更多",
                onClick = onLoadMore,
                modifier = Modifier.fillMaxWidth(),
                variant = YjButtonVariant.Secondary,
            )

            else -> YjText(
                text = "没有更多成员了",
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
                maxLines = 1,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.sm),
            )
        }
    }
}

@Composable
private fun GuildMemberRow(
    member: GuildMemberDto,
    onClick: () -> Unit,
) {
    val colors = YjDesign.colors
    val isCharacter = member.kind == "character"
    val displayName = if (isCharacter) {
        member.name.ifBlank { member.characterName }.ifBlank { "未命名角色" }
    } else {
        member.name.ifBlank { "匿名成员" }
    }
    val subtitle = if (isCharacter) {
        member.characterTitle.ifBlank { member.intro }
    } else {
        listOf(member.prefix, member.intro)
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString(" · ")
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                role = Role.Button,
                onClickLabel = if (isCharacter) "查看角色卡" else "查看用户主页",
                onClick = onClick,
            )
            .padding(horizontal = YjSpacing.md, vertical = YjSpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjAvatar(
            url = resolveMediaUrl(member.avatar),
            name = displayName,
            size = 44.dp,
        )
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(3.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.xs),
            ) {
                YjText(
                    text = displayName,
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (member.isLeader) {
                    YjChip(text = "馆长")
                }
                if (isCharacter) {
                    YjChip(
                        text = "设定角色",
                        background = colors.surfaceAlt,
                        contentColor = colors.textSecondary,
                    )
                }
            }
            if (subtitle.isNotBlank()) {
                YjText(
                    text = subtitle,
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 2,
                )
            } else if (!isCharacter) {
                YjText(
                    text = "这个人很懒，什么都没留下~",
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
        YjIcon(
            type = YjIconType.ChevronRight,
            size = 16.dp,
            color = colors.textTertiary,
        )
    }
}
