package top.crazying.forum.feature.characters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.timeAgo
import top.crazying.forum.data.remote.dto.CharacterSheetDto
import top.crazying.forum.di.AppContainer

/** 我的角色设定：列表 + 新建（创建后直接进编辑器）+ 批量创建入口。 */
@Composable
fun CharactersScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenCharacter: (String) -> Unit,
    onOpenBatch: () -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    var items by remember { mutableStateOf<List<CharacterSheetDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }
    var creating by remember { mutableStateOf(false) }
    var editingId by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        try {
            items = container.characterRepository.mine().items
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            error = characterErrorMessage(failure)
        } finally {
            loading = false
        }
    }

    val createCharacter: () -> Unit = {
        if (!creating) {
            creating = true
            scope.launch {
                try {
                    val created = container.characterRepository.create().item
                    val id = created?.id.orEmpty()
                    if (id.isBlank()) {
                        container.toast.error("创建失败，请稍后再试")
                    } else {
                        editingId = id
                    }
                } catch (failure: CancellationException) {
                    throw failure
                } catch (failure: Exception) {
                    container.toast.error(characterErrorMessage(failure))
                } finally {
                    creating = false
                }
            }
        }
    }

    val editing = editingId
    if (editing != null) {
        CharacterEditScreen(
            container = container,
            characterId = editing,
            onBack = {
                editingId = null
                reloadKey += 1
            },
            onSaved = { savedId ->
                editingId = null
                reloadKey += 1
                onOpenCharacter(savedId)
            },
        )
        return
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "我的角色",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
            actions = {
                YjTextButton(text = "批量创建", onClick = onOpenBatch)
                YjIconButton(
                    type = YjIconType.Plus,
                    onClick = createCharacter,
                    contentDescription = "新建角色",
                    tint = colors.primary,
                    enabled = !creating,
                )
            },
            showDivider = true,
        )

        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                loading && items.isEmpty() -> CharacterLoading()
                error != null && items.isEmpty() -> CharacterErrorState(
                    message = error ?: "加载失败",
                    onRetry = { reloadKey += 1 },
                )
                items.isEmpty() -> YjEmpty(
                    text = "还没有角色设定。新建一个，或批量粘贴多个角色。",
                    modifier = Modifier.fillMaxSize(),
                    action = {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                        ) {
                            YjButton(
                                text = "新建角色",
                                onClick = createCharacter,
                                enabled = !creating,
                                loading = creating,
                            )
                            YjTextButton(text = "批量创建", onClick = onOpenBatch)
                        }
                    },
                )
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize().navigationBarsPadding(),
                    contentPadding = PaddingValues(
                        start = YjSpacing.lg,
                        end = YjSpacing.lg,
                        top = YjSpacing.md,
                        bottom = YjSpacing.xxl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
                ) {
                    item(key = "summary") {
                        YjText(
                            text = "共 ${items.size} 个角色 · 草稿仅自己可见",
                            modifier = Modifier.padding(horizontal = 2.dp),
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                    items(items = items, key = { it.id }) { sheet ->
                        CharacterListCard(
                            sheet = sheet,
                            onClick = { onOpenCharacter(sheet.id) },
                        )
                    }
                    if (error != null) {
                        item(key = "error") {
                            CharacterErrorState(
                                message = error ?: "加载失败",
                                onRetry = { reloadKey += 1 },
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CharacterListCard(sheet: CharacterSheetDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val display = sheet.forDisplay()
    val avatar = characterMediaUrl(display.avatar) ?: characterMediaUrl(display.avatarMediaId)
    val updated = display.updatedAt ?: display.createdAt
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(role = Role.Button, onClickLabel = "查看角色") { onClick() }
            .padding(YjSpacing.lg),
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        CharacterAvatar(url = avatar, name = display.name, size = 64.dp)
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                YjText(
                    text = display.name.ifBlank { "未命名角色" },
                    modifier = Modifier.weight(1f, fill = false),
                    style = YjDesign.typography.subtitle,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                if (display.title.isNotBlank()) {
                    YjChip(
                        text = display.title,
                        background = colors.primarySoft,
                        contentColor = colors.primary,
                    )
                }
                CharacterStatusBadge(status = sheet.status)
            }
            if (display.alias.isNotBlank()) {
                YjText(
                    text = "别称 · ${display.alias}",
                    style = YjDesign.typography.caption,
                    color = colors.textSecondary,
                    maxLines = 1,
                )
            }
            if (sheet.hasDraft && sheet.status != 0) {
                YjText(
                    text = "有未保存的草稿" + sheet.draftUpdatedAt?.let { " · ${timeAgo(it)}" }.orEmpty(),
                    style = YjDesign.typography.label,
                    color = colors.warning,
                    maxLines = 1,
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    YjIcon(type = YjIconType.Like, size = 14.dp, color = colors.textTertiary)
                    YjText(
                        text = formatCount(display.likeCount),
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
                Spacer(Modifier.weight(1f))
                if (updated != null) {
                    YjText(
                        text = "更新于 ${timeAgo(updated)}",
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}
