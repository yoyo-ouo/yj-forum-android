package top.crazying.forum.feature.characters

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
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
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjSpinner
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTextButton
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.formatDate
import top.crazying.forum.core.util.parseHexColor
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.CharacterSheetDto
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.newspaper.RichText

/** 角色卡详情：档案 + 图集 + 描述 + 能力 + 语录 + 点赞 + 拥有者入口。 */
@Composable
fun CharacterDetailScreen(
    container: AppContainer,
    characterId: String,
    onBack: () -> Unit,
    onOpenUser: (String) -> Unit,
    onEdit: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val scope = rememberCoroutineScope()
    var sheet by remember(characterId) { mutableStateOf<CharacterSheetDto?>(null) }
    var loading by remember(characterId) { mutableStateOf(true) }
    var error by remember(characterId) { mutableStateOf<String?>(null) }
    var reloadKey by remember(characterId) { mutableIntStateOf(0) }
    var liking by remember(characterId) { mutableStateOf(false) }

    LaunchedEffect(characterId, reloadKey) {
        loading = true
        error = null
        try {
            sheet = container.characterRepository.detail(characterId).item
        } catch (failure: CancellationException) {
            throw failure
        } catch (failure: Exception) {
            error = characterErrorMessage(failure)
        } finally {
            loading = false
        }
    }

    val display = sheet?.forDisplay()
    val avatar = display?.let { characterMediaUrl(it.avatar) ?: characterMediaUrl(it.avatarMediaId) }

    val toggleLike: () -> Unit = {
        if (!liking && display != null && !display.mine) {
            liking = true
            scope.launch {
                try {
                    val (liked, likes) = container.characterRepository.like(characterId)
                    sheet = sheet?.copy(liked = liked, likeCount = likes)
                } catch (failure: CancellationException) {
                    throw failure
                } catch (failure: Exception) {
                    container.toast.error(characterErrorMessage(failure))
                } finally {
                    liking = false
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "角色设定",
            leading = { YjIconButton(YjIconType.Back, onBack, contentDescription = "返回") },
            actions = {
                if (display?.mine == true) {
                    YjTextButton(text = "编辑", onClick = { onEdit(characterId) })
                }
            },
            showDivider = true,
        )
        if (display == null) {
            when {
                loading -> CharacterLoading(modifier = Modifier.weight(1f))
                error != null -> CharacterErrorState(
                    message = error ?: "加载失败",
                    onRetry = { reloadKey += 1 },
                    modifier = Modifier.weight(1f),
                )
                else -> YjEmpty(
                    text = "角色不存在或已删除",
                    modifier = Modifier.weight(1f),
                    action = {
                        YjButton(text = "重试", onClick = { reloadKey += 1 }, variant = YjButtonVariant.Secondary)
                    },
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
                CharacterProfileHeader(
                    sheet = display,
                    avatar = avatar,
                )

                if (display.mine) {
                    CharacterOwnerNotice(sheet = display, onEdit = { onEdit(display.id) })
                }

                CharacterAttributes(sheet = display)

                if (display.guildName.isNotBlank() || display.userId.isNotBlank()) {
                    CharacterOwnerCard(
                        sheet = display,
                        onOpenUser = onOpenUser,
                    )
                }

                val images = display.images.mapNotNull { characterMediaUrl(it) }
                if (images.isNotEmpty()) {
                    YjSectionTitle(text = "图集")
                    images.forEachIndexed { index, url ->
                        CharacterImage(
                            url = url,
                            contentDescription = "${display.name.ifBlank { "角色" }} 图片 ${index + 1}",
                            modifier = Modifier.fillMaxWidth().aspectRatio(4f / 3f),
                        )
                    }
                }

                if (display.descriptionHtml.isNotBlank()) {
                    YjCard {
                        YjSectionTitle(text = "角色描述")
                        RichText(
                            html = display.descriptionHtml,
                            contentRepository = container.contentRepository,
                        )
                    }
                }

                if (display.abilities.isNotEmpty()) {
                    YjCard {
                        YjSectionTitle(
                            text = "能力",
                            trailing = {
                                YjText(
                                    text = "${display.abilities.size} 项",
                                    style = YjDesign.typography.label,
                                    color = colors.textTertiary,
                                    maxLines = 1,
                                )
                            },
                        )
                        display.abilities.forEach { ability ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                            ) {
                                val accent = abilityAccent(ability.category)
                                YjChip(
                                    text = ability.category,
                                    background = accent.copy(alpha = 0.14f),
                                    contentColor = accent,
                                )
                                YjText(
                                    text = ability.detail.ifBlank { "—" },
                                    modifier = Modifier.weight(1f),
                                    style = YjDesign.typography.body,
                                    color = colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                val quotes = display.quotes.map { it.content }.filter { it.isNotBlank() }
                if (display.quotesVisible && quotes.isNotEmpty()) {
                    YjCard {
                        YjSectionTitle(text = "语录")
                        quotes.forEach { quote ->
                            YjText(
                                text = "“$quote”",
                                style = YjDesign.typography.body,
                                color = colors.textSecondary,
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
                ) {
                    if (display.mine) {
                        Row(
                            modifier = Modifier
                                .clip(YjDesign.shapes.pill)
                                .background(colors.surfaceAlt)
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            YjIcon(type = YjIconType.Like, size = 15.dp, color = colors.textTertiary)
                            YjText(
                                text = "获赞 ${formatCount(display.likeCount)}",
                                style = YjDesign.typography.caption,
                                color = colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .clip(YjDesign.shapes.pill)
                                .background(if (display.liked) colors.primarySoft else colors.surfaceAlt)
                                .clickable(
                                    role = Role.Button,
                                    onClickLabel = if (display.liked) "取消点赞" else "点赞",
                                ) { toggleLike() }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (liking) {
                                YjSpinner(size = 15.dp, strokeWidth = 2.dp, contentDescription = "点赞中")
                            } else {
                                YjIcon(
                                    type = YjIconType.Like,
                                    size = 15.dp,
                                    color = if (display.liked) colors.primary else colors.textSecondary,
                                )
                            }
                            YjText(
                                text = formatCount(display.likeCount),
                                style = YjDesign.typography.caption,
                                color = if (display.liked) colors.primary else colors.textSecondary,
                                maxLines = 1,
                            )
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    val publishedAt = display.publishedAt
                    if (publishedAt != null) {
                        YjText(
                            text = "发布于 ${formatDate(publishedAt)}",
                            style = YjDesign.typography.label,
                            color = colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                }

                if (display.userId.isNotBlank()) {
                    YjButton(
                        text = "去 ${display.ownerName.ifBlank { "TA" }} 的主页",
                        onClick = { onOpenUser(display.userId) },
                        modifier = Modifier.fillMaxWidth(),
                        variant = YjButtonVariant.Secondary,
                    )
                }
                Spacer(Modifier.height(YjSpacing.sm))
            }
        }
    }
}

@Composable
private fun CharacterProfileHeader(sheet: CharacterSheetDto, avatar: String?) {
    val colors = YjDesign.colors
    YjCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            CharacterAvatar(url = avatar, name = sheet.name, size = 88.dp)
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    YjText(
                        text = sheet.name.ifBlank { "未命名角色" },
                        modifier = Modifier.weight(1f, fill = false),
                        style = YjDesign.typography.headline,
                        color = colors.textPrimary,
                        maxLines = 2,
                    )
                    if (sheet.title.isNotBlank()) {
                        YjChip(
                            text = sheet.title,
                            background = colors.primarySoft,
                            contentColor = colors.primary,
                        )
                    }
                }
                if (sheet.alias.isNotBlank()) {
                    YjText(
                        text = "别称 · ${sheet.alias}",
                        style = YjDesign.typography.caption,
                        color = colors.textSecondary,
                    )
                }
                CharacterStatusBadge(status = sheet.status)
            }
        }
    }
}

@Composable
private fun CharacterOwnerNotice(sheet: CharacterSheetDto, onEdit: () -> Unit) {
    val colors = YjDesign.colors
    val notice = when {
        sheet.status == 2 -> "这个角色已被管理员下架，仅你自己可见。修改后可重新发布。"
        sheet.name.isBlank() && sheet.descriptionHtml.isBlank() -> "还没有填写档案。点「编辑角色」补充信息后发布。"
        sheet.hasDraft && sheet.status != 0 -> "有未保存的草稿：草稿只在编辑器里可见，发布后才会更新展示。"
        sheet.status == 0 -> "这是草稿，只有你自己能看到；点「完成并公开」后才会公开。"
        else -> null
    }
    if (notice == null) return
    YjCard(background = colors.surfaceAlt) {
        YjText(
            text = notice,
            style = YjDesign.typography.body,
            color = colors.textSecondary,
        )
        YjTextButton(text = "编辑角色", onClick = onEdit)
    }
}

@Composable
private fun CharacterAttributes(sheet: CharacterSheetDto) {
    val colors = YjDesign.colors
    YjCard {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            CharacterAttribute(label = "性别", value = genderLabel(sheet.gender), modifier = Modifier.weight(1f))
            CharacterAttribute(label = "年龄", value = sheet.age, modifier = Modifier.weight(1f))
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            CharacterAttribute(label = "体态", value = sheet.build, modifier = Modifier.weight(1f))
            CharacterAttribute(label = "物种", value = sheet.species, modifier = Modifier.weight(1f))
        }
        if (sheet.identity.isNotBlank()) {
            YjDivider()
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjText(
                    text = "身份",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
                YjText(
                    text = sheet.identity,
                    modifier = Modifier.weight(1f),
                    style = YjDesign.typography.bodyStrong,
                    color = colors.textPrimary,
                )
            }
        }
    }
}

@Composable
private fun CharacterAttribute(label: String, value: String, modifier: Modifier = Modifier) {
    val colors = YjDesign.colors
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
        YjText(
            text = label,
            style = YjDesign.typography.label,
            color = colors.textTertiary,
            maxLines = 1,
        )
        YjText(
            text = value.ifBlank { "—" },
            style = YjDesign.typography.bodyStrong,
            color = colors.textPrimary,
            maxLines = 1,
        )
    }
}

@Composable
private fun CharacterOwnerCard(sheet: CharacterSheetDto, onOpenUser: (String) -> Unit) {
    val colors = YjDesign.colors
    YjCard {
        if (sheet.guildName.isNotBlank()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjText(
                    text = "所属会馆",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
                YjChip(
                    text = sheet.guildName,
                    background = parseHexColor(sheet.guildThemeColor),
                    contentColor = Color.White,
                )
            }
        }
        if (sheet.userId.isNotBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(YjDesign.shapes.cardSmall)
                    .clickable(role = Role.Button, onClickLabel = "打开拥有者主页") {
                        onOpenUser(sheet.userId)
                    }
                    .padding(vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
            ) {
                YjAvatar(
                    url = resolveMediaUrl(sheet.ownerAvatar),
                    name = sheet.ownerName,
                    size = 32.dp,
                )
                YjText(
                    text = "${sheet.ownerPrefix}${sheet.ownerName}".ifBlank { "拥有者" },
                    modifier = Modifier.weight(1f),
                    style = YjDesign.typography.body,
                    color = colors.textPrimary,
                    maxLines = 1,
                )
                YjText(
                    text = "个人主页",
                    style = YjDesign.typography.label,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
                YjIcon(type = YjIconType.ChevronRight, size = 16.dp, color = colors.textTertiary)
            }
        }
    }
}
