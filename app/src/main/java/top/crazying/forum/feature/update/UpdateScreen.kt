package top.crazying.forum.feature.update

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.crazying.forum.BuildConfig
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIconButton
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjSectionTitle
import top.crazying.forum.core.ui.components.YjSkeleton
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.components.YjTopBar
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatSize
import top.crazying.forum.data.remote.dto.ReleaseDto
import top.crazying.forum.di.AppContainer

/** 软件更新三级页：当前版本 + 检测更新 + 更新历史。 */
@Composable
fun UpdateScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var checking by remember { mutableStateOf(false) }
    var loadingHistory by remember { mutableStateOf(true) }
    var historyFailed by remember { mutableStateOf(false) }
    var releases by remember { mutableStateOf<List<ReleaseDto>>(emptyList()) }
    var notice by remember { mutableStateOf<String?>(null) }
    var prompt by remember { mutableStateOf<UpdatePrompt?>(null) }

    LaunchedEffect(Unit) {
        try {
            releases = container.releaseRepository.releases()
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (error: Exception) {
            historyFailed = true
            container.toast.error(error.message?.takeIf { it.isNotBlank() } ?: "更新历史加载失败")
        } finally {
            loadingHistory = false
        }
    }

    fun checkForUpdate() {
        if (checking) return
        checking = true
        scope.launch {
            try {
                val response = container.releaseRepository.check(BuildConfig.VERSION_NAME)
                val candidate = response.toUpdatePrompt()
                when {
                    candidate != null -> {
                        notice = null
                        // 手动检测也记入进程记忆，避免全局宿主 5 分钟后对同一版本再弹一次。
                        UpdatePromptMemory.promptedVersion = candidate.release.version
                        prompt = candidate
                    }
                    response.code == "NO_RELEASE" -> {
                        notice = "暂无发布版本"
                        container.toast.warning("暂无发布版本")
                    }
                    else -> {
                        notice = null
                        container.toast.success("已是最新版本")
                    }
                }
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (error: Exception) {
                container.toast.error(error.message?.takeIf { it.isNotBlank() } ?: "检查更新失败，请稍后重试")
            } finally {
                checking = false
            }
        }
    }

    Column(modifier = Modifier.fillMaxSize().background(YjDesign.colors.background)) {
        YjTopBar(
            title = "软件更新",
            leading = {
                YjIconButton(
                    type = YjIconType.Back,
                    onClick = onBack,
                    contentDescription = "返回",
                )
            },
            showDivider = true,
        )

        LazyColumn(
            modifier = Modifier.fillMaxSize().navigationBarsPadding(),
            contentPadding = PaddingValues(horizontal = YjSpacing.lg, vertical = YjSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            item {
                CurrentVersionCard(
                    checking = checking,
                    notice = notice,
                    onCheck = { checkForUpdate() },
                )
            }

            item { YjSectionTitle("更新历史") }

            when {
                loadingHistory -> items(count = 3) { YjSkeleton(height = 88.dp) }
                releases.isEmpty() -> item {
                    YjEmpty(
                        text = if (historyFailed) "更新历史加载失败，请稍后重试" else "暂无发布版本",
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                else -> items(releases) { release -> ReleaseHistoryCard(release) }
            }

            item { Spacer(Modifier.height(YjSpacing.xl)) }
        }
    }

    prompt?.let { current ->
        UpdateDialog(
            prompt = current,
            container = container,
            onDismiss = { prompt = null },
            onExit = { context.findActivity()?.finishAffinity() },
        )
    }
}

@Composable
private fun CurrentVersionCard(
    checking: Boolean,
    notice: String?,
    onCheck: () -> Unit,
) {
    YjCard(modifier = Modifier.fillMaxWidth()) {
        YjText(
            text = "当前版本",
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
        )
        YjText(
            text = "v${BuildConfig.VERSION_NAME}",
            style = YjDesign.typography.title,
            color = YjDesign.colors.textPrimary,
            maxLines = 1,
        )
        YjText(
            text = "versionCode ${BuildConfig.VERSION_CODE}",
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
        YjButton(
            text = "检测更新",
            onClick = onCheck,
            modifier = Modifier.fillMaxWidth(),
            loading = checking,
        )
        notice?.let {
            YjText(
                text = it,
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
            )
        }
    }
}

@Composable
private fun ReleaseHistoryCard(release: ReleaseDto) {
    val beta = release.channel.trim().equals("beta", ignoreCase = true)
    YjCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
        ) {
            YjText(
                text = "v${release.version.ifBlank { "—" }}",
                modifier = Modifier.weight(1f),
                style = YjDesign.typography.bodyStrong,
                color = YjDesign.colors.textPrimary,
                maxLines = 1,
            )
            YjChip(
                text = channelLabel(release.channel),
                background = if (beta) {
                    YjDesign.colors.warning.copy(alpha = 0.14f)
                } else {
                    YjDesign.colors.primarySoft
                },
                contentColor = if (beta) YjDesign.colors.warning else YjDesign.colors.primary,
            )
        }
        YjText(
            text = historyMetaLine(release),
            style = YjDesign.typography.label,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
        val preview = release.notesPreview(maxLines = 3)
        if (preview.isNotBlank()) {
            YjText(
                text = preview,
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textSecondary,
                maxLines = 5,
            )
        }
    }
}

private fun historyMetaLine(release: ReleaseDto): String {
    val parts = mutableListOf<String>()
    val date = releaseDateLabel(release.date)
    if (date != "—") parts += date
    val size = formatSize(release.size)
    if (size != "—") parts += size
    return parts.joinToString(" · ").ifBlank { "—" }
}
