package top.crazying.forum.feature.guilds

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjGuildLogo
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.guildLogoUrl
import top.crazying.forum.data.remote.dto.GuildItemDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer

private suspend fun loadGuildList(repository: ContentRepository): Result<List<GuildItemDto>> = try {
    Result.success(repository.guilds())
} catch (error: Exception) {
    Result.failure(error)
}

/** 会馆一级：会馆列表。点击整卡进入会馆详情。 */
@Composable
fun GuildsScreen(
    container: AppContainer,
    onOpenGuild: (String) -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.contentRepository
    var guilds by remember { mutableStateOf<List<GuildItemDto>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var error by remember { mutableStateOf<String?>(null) }
    var reloadKey by remember { mutableIntStateOf(0) }

    LaunchedEffect(reloadKey) {
        loading = true
        error = null
        loadGuildList(repository)
            .onSuccess { guilds = it }
            .onFailure { error = guildErrorMessage(it) }
        loading = false
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(title = "会馆")
        Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
            when {
                loading && guilds.isEmpty() -> GuildLoading()
                error != null && guilds.isEmpty() -> GuildError(
                    message = error ?: "加载失败",
                    onRetry = { reloadKey += 1 },
                )
                guilds.isEmpty() -> YjEmpty(text = "还没有会馆，晚点再来看看", modifier = Modifier.fillMaxSize())
                else -> LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = YjSpacing.lg,
                        end = YjSpacing.lg,
                        top = YjSpacing.md,
                        bottom = YjSizes.bottomBarHeight + YjSpacing.xl,
                    ),
                    verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
                ) {
                    items(items = guilds, key = { it.slug.ifBlank { it.id.toString() } }) { guild ->
                        GuildListCard(
                            guild = guild,
                            onClick = { onOpenGuild(guild.slug.ifBlank { guild.uuid }) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GuildListCard(guild: GuildItemDto, onClick: () -> Unit) {
    val colors = YjDesign.colors
    val interaction = remember { MutableInteractionSource() }
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.card)
            .background(colors.surface)
            .clickable(
                interactionSource = interaction,
                indication = null,
                role = Role.Button,
                onClick = onClick,
            )
            .padding(YjSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.sm),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            YjGuildLogo(
                url = guildLogoUrl(guild.logoFileId, guild.hasLogo),
                name = guild.name,
                colorHex = guild.themeColor,
                size = 52.dp,
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    YjText(
                        text = guild.name.ifBlank { "未命名会馆" },
                        modifier = Modifier.weight(1f),
                        style = YjDesign.typography.subtitle,
                        color = colors.textPrimary,
                        maxLines = 1,
                    )
                    YjText(
                        text = "#${guild.id}",
                        style = YjDesign.typography.label,
                        color = colors.textTertiary,
                        maxLines = 1,
                    )
                }
                YjText(
                    text = "馆长 ${guild.leader?.name?.takeIf { it.isNotBlank() } ?: "虚位以待"}",
                    style = YjDesign.typography.caption,
                    color = colors.textTertiary,
                    maxLines = 1,
                )
            }
        }
        if (guild.intro.isNotBlank()) {
            YjText(
                text = guild.intro,
                style = YjDesign.typography.body,
                color = colors.textSecondary,
                maxLines = 2,
            )
        }
        YjText(
            text = "${formatCount(guild.memberCount)} 人 · ${formatCount(guild.postCount)} 帖",
            style = YjDesign.typography.caption,
            color = colors.textTertiary,
            maxLines = 1,
        )
    }
}
