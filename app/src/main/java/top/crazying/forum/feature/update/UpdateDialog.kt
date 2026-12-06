package top.crazying.forum.feature.update

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.collectAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjChip
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatSize
import top.crazying.forum.di.AppContainer

/**
 * 居中更新弹窗（扁平、无高光）：版本、更新说明、大小与操作按钮。
 * mandatory 时只有「立即更新」与「退出 App」，且不可点外/返回键关闭。
 */
@Composable
fun UpdateDialog(
    prompt: UpdatePrompt,
    container: AppContainer,
    onDismiss: () -> Unit,
    onExit: () -> Unit,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val downloader = remember { UpdateDownloader(container.okHttpClient) }
    val progress by downloader.progress.collectAsState()
    var downloading by remember { mutableStateOf(false) }
    var errorText by remember { mutableStateOf<String?>(null) }

    val release = prompt.release
    val mandatory = prompt.mandatory
    val notes = remember(release) { release.notesText() }

    fun startInstall() {
        if (downloading) return
        errorText = null
        downloading = true
        downloader.reset()
        scope.launch {
            try {
                val file = downloader.download(context, release)
                downloading = false
                when (UpdateInstaller(context).install(file)) {
                    InstallOutcome.Launched -> Unit
                    InstallOutcome.NeedsPermission ->
                        container.toast.warning("请允许「安装未知应用」后再次点击「立即更新」")

                    InstallOutcome.InvalidPackage ->
                        container.toast.error("安装包校验失败：不是本应用的安装包")
                }
            } catch (cancelled: CancellationException) {
                downloading = false
                throw cancelled
            } catch (error: Exception) {
                downloading = false
                val message = error.message?.takeIf { it.isNotBlank() } ?: "下载失败，请稍后重试"
                errorText = message
                container.toast.error(message)
            }
        }
    }

    Dialog(
        onDismissRequest = { if (!mandatory) onDismiss() },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = !mandatory,
            dismissOnClickOutside = !mandatory,
        ),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(YjDesign.colors.overlay)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (!mandatory) onDismiss() },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .clip(YjDesign.shapes.card)
                    .background(YjDesign.colors.surface)
                    .padding(YjSpacing.xl)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    YjText(
                        text = "发现新版本",
                        modifier = Modifier.weight(1f),
                        style = YjDesign.typography.subtitle,
                        color = YjDesign.colors.textPrimary,
                        maxLines = 1,
                    )
                    YjChip(text = if (mandatory) "必须更新" else channelLabel(release.channel))
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    YjChip(text = "v${release.version.ifBlank { "?" }}")
                    val meta = metaLine(release)
                    if (meta.isNotBlank()) {
                        YjText(
                            text = meta,
                            style = YjDesign.typography.label,
                            color = YjDesign.colors.textTertiary,
                            maxLines = 1,
                        )
                    }
                }

                if (notes.isNotBlank()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 200.dp)
                            .clip(YjDesign.shapes.cardSmall)
                            .background(YjDesign.colors.surfaceAlt)
                            .verticalScroll(rememberScrollState())
                            .padding(YjSpacing.md),
                    ) {
                        YjText(
                            text = notes,
                            style = YjDesign.typography.caption,
                            color = YjDesign.colors.textSecondary,
                        )
                    }
                }

                if (downloading) {
                    YjText(
                        text = if (progress > 0f) "正在下载 ${(progress * 100).toInt()}%" else "正在下载…",
                        style = YjDesign.typography.label,
                        color = YjDesign.colors.textTertiary,
                    )
                    ProgressTrack(progress = progress)
                }

                errorText?.let { message ->
                    YjText(
                        text = message,
                        style = YjDesign.typography.caption,
                        color = YjDesign.colors.danger,
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    if (mandatory) {
                        YjButton(
                            text = "退出 App",
                            onClick = onExit,
                            modifier = Modifier.weight(1f),
                            variant = YjButtonVariant.Secondary,
                        )
                    } else {
                        YjButton(
                            text = "稍后",
                            onClick = onDismiss,
                            modifier = Modifier.weight(1f),
                            enabled = !downloading,
                            variant = YjButtonVariant.Secondary,
                        )
                    }
                    YjButton(
                        text = if (errorText != null) "重试" else "立即更新",
                        onClick = { startInstall() },
                        modifier = Modifier.weight(1f),
                        loading = downloading,
                    )
                }
            }
        }
    }
}

/** 扁平的进度条：底层 surfaceAlt，前景 primary。 */
@Composable
private fun ProgressTrack(progress: Float) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(4.dp)
            .clip(YjDesign.shapes.pill)
            .background(YjDesign.colors.surfaceAlt),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress.coerceIn(0f, 1f))
                .fillMaxHeight()
                .background(YjDesign.colors.primary),
        )
    }
}

/** 日期 · 大小 的组合行。 */
private fun metaLine(release: top.crazying.forum.data.remote.dto.ReleaseDto): String {
    val parts = mutableListOf<String>()
    val date = releaseDateLabel(release.date)
    if (date != "—") parts += date
    val size = formatSize(release.size)
    if (size != "—") parts += size
    return parts.joinToString(" · ")
}
