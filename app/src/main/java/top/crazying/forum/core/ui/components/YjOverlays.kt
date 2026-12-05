package top.crazying.forum.core.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.delay
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjMotion

enum class YjToastType { Info, Success, Error, Warning }

data class YjToastMessage(val id: Long, val text: String, val type: YjToastType = YjToastType.Info)

/** 全局 Toast：页面与仓库都可调用；同一时刻只展示最新一条。 */
class YjToastController {
    var current by mutableStateOf<YjToastMessage?>(null)
        private set
    private var seq = 0L

    fun show(text: String, type: YjToastType = YjToastType.Info) {
        if (text.isBlank()) return
        current = YjToastMessage(++seq, text, type)
    }

    fun success(text: String) = show(text, YjToastType.Success)
    fun error(text: String) = show(text, YjToastType.Error)
    fun warning(text: String) = show(text, YjToastType.Warning)
    fun dismiss() { current = null }
}

/** 旧首页的底部 Toast（新页面统一用 YjToastHost）。 */
@Composable
fun YjToast(
    message: YjToastMessage?,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (message == null) return
    LaunchedEffect(message.id) {
        delay(2200)
        onDismiss()
    }
    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 20.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Row(
            modifier = Modifier
                .clip(YjDesign.shapes.pill)
                .background(YjDesign.colors.textPrimary)
                .padding(horizontal = 18.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            YjText(
                text = message.text,
                style = YjDesign.typography.caption,
                color = YjDesign.colors.background,
                maxLines = 2,
            )
        }
    }
}

@Composable
fun YjToastHost(controller: YjToastController, modifier: Modifier = Modifier) {
    val message = controller.current
    LaunchedEffect(message?.id) {
        if (message != null) {
            delay(2000)
            controller.dismiss()
        }
    }
    Box(modifier = modifier.fillMaxWidth().statusBarsPadding(), contentAlignment = Alignment.TopCenter) {
        AnimatedVisibility(
            visible = message != null,
            enter = slideInVertically { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
        ) {
            val msg = message ?: return@AnimatedVisibility
            Row(
                modifier = Modifier
                    .padding(top = 8.dp, start = 20.dp, end = 20.dp)
                    .clip(YjDesign.shapes.pill)
                    .background(YjDesign.colors.textPrimary)
                    .padding(horizontal = 16.dp, vertical = 9.dp)
                    .semantics { liveRegion = LiveRegionMode.Polite },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(7.dp)
                        .height(7.dp)
                        .clip(CircleShape)
                        .background(
                            when (msg.type) {
                                YjToastType.Info -> YjDesign.colors.primary
                                YjToastType.Success -> YjDesign.colors.success
                                YjToastType.Error -> YjDesign.colors.danger
                                YjToastType.Warning -> YjDesign.colors.warning
                            },
                        ),
                )
                YjText(
                    text = msg.text,
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.background,
                    maxLines = 2,
                )
            }
        }
    }
}

@Composable
fun YjConfirmDialog(
    visible: Boolean,
    title: String,
    message: String,
    confirmText: String = "确定",
    cancelText: String = "取消",
    onConfirm: () -> Unit,
    onDismiss: () -> Unit,
    confirmDanger: Boolean = false,
    dismissible: Boolean = true,
) {
    if (!visible) return
    Dialog(
        onDismissRequest = { if (dismissible) onDismiss() },
        properties = DialogProperties(usePlatformDefaultWidth = false, dismissOnClickOutside = dismissible),
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(YjDesign.colors.overlay)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (dismissible) onDismiss() },
                ),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .padding(horizontal = 28.dp)
                    .clip(YjDesign.shapes.card)
                    .background(YjDesign.colors.surface)
                    .padding(20.dp)
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                YjText(text = title, style = YjDesign.typography.subtitle, color = YjDesign.colors.textPrimary)
                YjText(
                    text = message,
                    style = YjDesign.typography.body,
                    color = YjDesign.colors.textSecondary,
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    YjButton(
                        text = cancelText,
                        onClick = onDismiss,
                        modifier = Modifier.weight(1f),
                        variant = YjButtonVariant.Secondary,
                    )
                    YjButton(
                        text = confirmText,
                        onClick = onConfirm,
                        modifier = Modifier.weight(1f),
                        variant = if (confirmDanger) YjButtonVariant.Danger else YjButtonVariant.Primary,
                    )
                }
            }
        }
    }
}

@Composable
fun YjBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!visible) return
    var shown by remember(visible) { mutableStateOf(false) }
    LaunchedEffect(visible) { shown = true }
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
            contentAlignment = Alignment.BottomCenter,
        ) {
            AnimatedVisibility(
                visible = shown,
                enter = slideInVertically { it } + fadeIn(),
                exit = slideOutVertically { it } + fadeOut(),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                        .background(YjDesign.colors.surface)
                        .padding(16.dp)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .width(38.dp)
                            .height(4.dp)
                            .clip(YjDesign.shapes.pill)
                            .background(YjDesign.colors.divider),
                    )
                    content()
                }
            }
        }
    }
}

@Composable
fun YjSheetAction(
    title: String,
    subtitle: String? = null,
    danger: Boolean = false,
    onClick: () -> Unit,
) {
    val fg = if (danger) YjDesign.colors.danger else YjDesign.colors.textPrimary
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(YjDesign.shapes.cardSmall)
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(if (danger) YjDesign.colors.danger.copy(alpha = 0.12f) else YjDesign.colors.primarySoft),
            contentAlignment = Alignment.Center,
        ) {
            YjIcon(
                type = if (danger) YjIconType.Flag else YjIconType.ChevronRight,
                size = 18.dp,
                color = if (danger) YjDesign.colors.danger else YjDesign.colors.primary,
            )
        }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            YjText(text = title, style = YjDesign.typography.bodyStrong, color = fg)
            if (!subtitle.isNullOrBlank()) {
                YjText(text = subtitle, style = YjDesign.typography.label, color = YjDesign.colors.textTertiary)
            }
        }
        YjIcon(type = YjIconType.ChevronRight, size = 18.dp, color = YjDesign.colors.textTertiary)
    }
}
