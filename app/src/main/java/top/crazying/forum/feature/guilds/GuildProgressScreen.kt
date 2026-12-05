package top.crazying.forum.feature.guilds

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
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
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.data.remote.dto.GuildDetailDto
import top.crazying.forum.data.remote.dto.GuildJoinRequestDto
import top.crazying.forum.data.repository.ContentRepository
import top.crazying.forum.di.AppContainer

private data class GuildProgressData(
    val guild: GuildDetailDto?,
    val request: GuildJoinRequestDto?,
)

/** 会馆详情优先给本馆最近一次申请；为空时回退到全局待审（仅取本馆）。 */
private suspend fun fetchGuildProgress(
    repository: ContentRepository,
    slug: String,
): GuildProgressData {
    val detail = repository.guildDetail(slug)
    val guild = detail.guild
    var request = detail.myState?.latestRequest
    if (request == null) {
        val mine = try {
            repository.myJoinRequest()
        } catch (_: Exception) {
            null
        }
        val data = mine?.data
        val candidate = data?.request
        if (data != null && candidate != null) {
            val matchesThisGuild = data.guild?.slug == slug ||
                (guild != null && (data.guild?.id == guild.id || candidate.guildId == guild.id))
            if (matchesThisGuild) request = candidate
        }
    }
    return GuildProgressData(guild = guild, request = request)
}

/** 会馆三级：审核进度（状态 / 时间 / 理由 / 处理备注；待审可撤销）。 */
@Composable
fun GuildProgressScreen(
    container: AppContainer,
    slug: String,
    onBack: () -> Unit,
    onCancelled: () -> Unit,
) {
    val colors = YjDesign.colors
    val repository = container.contentRepository
    val scope = rememberCoroutineScope()
    var guild by remember(slug) { mutableStateOf<GuildDetailDto?>(null) }
    var request by remember(slug) { mutableStateOf<GuildJoinRequestDto?>(null) }
    var loading by remember(slug) { mutableStateOf(true) }
    var loadError by remember(slug) { mutableStateOf<String?>(null) }
    var loaded by remember(slug) { mutableStateOf(false) }
    var cancelling by remember(slug) { mutableStateOf(false) }
    var reloadKey by remember(slug) { mutableIntStateOf(0) }

    LaunchedEffect(slug, reloadKey) {
        loading = true
        loadError = null
        try {
            val data = fetchGuildProgress(repository, slug)
            guild = data.guild
            request = data.request
        } catch (error: Exception) {
            loadError = guildErrorMessage(error)
        } finally {
            loading = false
            loaded = true
        }
    }

    val cancel: () -> Unit = {
        if (!cancelling) {
            cancelling = true
            scope.launch {
                try {
                    repository.cancelJoinGuild(slug)
                    container.toast.success("申请已撤回")
                    onCancelled()
                } catch (error: Exception) {
                    container.toast.error(guildErrorMessage(error))
                } finally {
                    cancelling = false
                }
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(colors.background)) {
        YjTopBar(
            title = "审核进度",
            leading = { GuildBackButton(onBack) },
            showDivider = true,
        )
        when {
            !loaded -> GuildLoading(modifier = Modifier.weight(1f))
            loadError != null && guild == null -> GuildError(
                message = loadError ?: "加载失败",
                onRetry = { reloadKey += 1 },
                modifier = Modifier.weight(1f),
            )
            else -> Column(
                modifier = Modifier
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .navigationBarsPadding()
                    .padding(horizontal = YjSpacing.xl, vertical = YjSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.lg),
            ) {
                guild?.let { GuildSummaryBanner(guild = it) }
                val current = request
                if (current == null) {
                    YjCard(modifier = Modifier.fillMaxWidth()) {
                        YjText(
                            text = "暂无申请记录",
                            style = YjDesign.typography.subtitle,
                            color = colors.textPrimary,
                        )
                        YjText(
                            text = "你还没有向本馆提交过入馆申请",
                            style = YjDesign.typography.body,
                            color = colors.textSecondary,
                        )
                    }
                } else {
                    GuildJoinStatusCard(guildName = guild?.name ?: "—", request = current)
                }
                if (current != null && current.status == 0) {
                    YjButton(
                        text = "撤销申请",
                        onClick = cancel,
                        modifier = Modifier.fillMaxWidth(),
                        enabled = !cancelling,
                        loading = cancelling,
                        variant = YjButtonVariant.Danger,
                    )
                } else {
                    YjButton(
                        text = "返回会馆",
                        onClick = onBack,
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
private fun GuildJoinStatusCard(guildName: String, request: GuildJoinRequestDto) {
    val colors = YjDesign.colors
    val (chipBackground, chipContent) = joinStatusColors(request.status)
    YjCard(modifier = Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            YjText(
                text = "申请状态",
                modifier = Modifier.weight(1f),
                style = YjDesign.typography.subtitle,
                color = colors.textPrimary,
                maxLines = 1,
            )
            YjChip(
                text = joinStatusLabel(request.status),
                background = chipBackground,
                contentColor = chipContent,
            )
        }
        if (request.status == 0) {
            YjText(
                text = "审批结果会通过消息中心通知你，可以随时回来查看进度。",
                style = YjDesign.typography.caption,
                color = colors.textTertiary,
            )
        }
        GuildMetaLine(label = "申请会馆", value = guildName)
        GuildMetaLine(label = "提交时间", value = formatGuildTime(request.createdAt))
        GuildMetaLine(label = "处理时间", value = formatGuildTime(request.handledAt))
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            YjText(
                text = "申请理由",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
            )
            YjText(
                text = request.reason.ifBlank { "—" },
                style = YjDesign.typography.body,
                color = colors.textPrimary,
            )
        }
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            YjText(
                text = "处理备注",
                style = YjDesign.typography.label,
                color = colors.textTertiary,
            )
            YjText(
                text = request.handledNote.ifBlank { "—" },
                style = YjDesign.typography.body,
                color = colors.textPrimary,
            )
        }
    }
}

@Composable
private fun GuildMetaLine(label: String, value: String) {
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        YjText(
            text = label,
            modifier = Modifier.width(76.dp),
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
        YjText(
            text = value,
            modifier = Modifier.weight(1f),
            style = YjDesign.typography.body,
            color = YjDesign.colors.textPrimary,
        )
    }
}
