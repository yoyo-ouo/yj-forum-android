package top.crazying.forum.feature.profile

import android.os.SystemClock
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import top.crazying.forum.BuildConfig
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjIcon
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.di.AppContainer

private const val GITHUB_URL = "https://github.com/yoyo-ouo/yj-forum-android"
private const val TERMS_URL = "https://www.yjlt.top/terms"
private const val PRIVACY_URL = "https://www.yjlt.top/privacy"

/** 关于页：版本信息、服务器连接状态、开发者与声明。 */
@Composable
fun AboutScreen(container: AppContainer, onBack: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var health by remember { mutableStateOf<HealthUi?>(null) }
    var checking by remember { mutableStateOf(false) }

    fun checkHealth() {
        if (checking) return
        checking = true
        scope.launch {
            val started = SystemClock.elapsedRealtime()
            health = try {
                val response = container.releaseRepository.health()
                HealthUi(
                    connected = response.ok,
                    millis = SystemClock.elapsedRealtime() - started,
                    service = response.service,
                    detail = if (response.ok) "服务运行正常" else "服务返回异常",
                )
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                HealthUi(
                    connected = false,
                    millis = SystemClock.elapsedRealtime() - started,
                    service = "",
                    detail = error.message?.takeIf { it.isNotBlank() } ?: "连接失败",
                )
            }
            checking = false
        }
    }

    LaunchedEffect(Unit) { checkHealth() }

    ProfilePage(title = "关于", onBack = onBack) {
        ProfileContent {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = YjSpacing.md),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(YjSpacing.xs),
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(YjDesign.colors.primarySoft),
                    contentAlignment = Alignment.Center,
                ) {
                    YjIcon(type = YjIconType.Journal, size = 28.dp, color = YjDesign.colors.primary)
                }
                YjText(
                    text = "妖精论坛",
                    style = YjDesign.typography.title,
                    color = YjDesign.colors.textPrimary,
                )
                YjText(
                    text = "非官方同人 Android 客户端",
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.textTertiary,
                )
            }

            ProfileMenuGroup {
                AboutInfoRow(label = "版本", value = BuildConfig.VERSION_NAME)
                AboutInfoRow(label = "版本号", value = BuildConfig.VERSION_CODE.toString())
                AboutInfoRow(label = "包名", value = BuildConfig.APPLICATION_ID)
            }

            YjCard(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    val connected = health?.connected == true
                    val failed = health != null && !connected
                    val dotColor = when {
                        connected -> YjDesign.colors.success
                        failed -> YjDesign.colors.danger
                        else -> YjDesign.colors.textTertiary
                    }
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(dotColor),
                    )
                    YjText(
                        text = when {
                            health == null -> "检测中…"
                            connected -> "已连接"
                            else -> "连接失败"
                        },
                        modifier = Modifier.weight(1f),
                        style = YjDesign.typography.bodyStrong,
                        color = if (failed) YjDesign.colors.danger else YjDesign.colors.textPrimary,
                        maxLines = 1,
                    )
                    YjText(
                        text = health?.let { "${it.millis} ms" } ?: "—",
                        style = YjDesign.typography.caption,
                        color = YjDesign.colors.textTertiary,
                        maxLines = 1,
                    )
                }
                YjText(
                    text = "service：${health?.service?.takeIf { it.isNotBlank() } ?: "—"}",
                    style = YjDesign.typography.caption,
                    color = YjDesign.colors.textTertiary,
                )
                if (health != null && health?.connected != true) {
                    YjText(
                        text = health?.detail.orEmpty(),
                        style = YjDesign.typography.caption,
                        color = YjDesign.colors.danger,
                    )
                }
                YjButton(
                    text = "重新检测",
                    onClick = { checkHealth() },
                    modifier = Modifier.fillMaxWidth(),
                    enabled = !checking,
                    loading = checking,
                    variant = YjButtonVariant.Secondary,
                )
            }

            ProfileMenuGroup {
                ProfileMenuRow(
                    title = "服务条款",
                    icon = YjIconType.Journal,
                    onClick = {
                        if (!openExternalUrl(context, TERMS_URL)) {
                            container.toast.error("未找到可打开链接的应用")
                        }
                    },
                )
                ProfileMenuRow(
                    title = "隐私政策",
                    icon = YjIconType.Lock,
                    onClick = {
                        if (!openExternalUrl(context, PRIVACY_URL)) {
                            container.toast.error("未找到可打开链接的应用")
                        }
                    },
                )
            }

            ProfileMenuGroup {
                AboutInfoRow(label = "开发者", value = "yoyo-ouo")
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clip(YjDesign.shapes.cardSmall)
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            role = Role.Button,
                            onClick = {
                                if (!openExternalUrl(context, GITHUB_URL)) {
                                    container.toast.error("未找到可打开链接的应用")
                                }
                            },
                        )
                        .padding(horizontal = YjSpacing.md, vertical = YjSpacing.sm),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(YjSpacing.sm),
                ) {
                    YjIcon(type = YjIconType.External, size = 16.dp, color = YjDesign.colors.primary)
                    YjText(
                        text = GITHUB_URL,
                        style = YjDesign.typography.caption,
                        color = YjDesign.colors.primary,
                        maxLines = 1,
                    )
                }
            }

            YjCard(modifier = Modifier.fillMaxWidth()) {
                YjText(
                    text = "非官方同人声明",
                    style = YjDesign.typography.subtitle,
                    color = YjDesign.colors.textPrimary,
                )
                YjText(
                    text = "本应用由 yoyo-ouo 独立开发维护，是妖精论坛（yjlt.top）的非官方 Android 客户端，与论坛运营团队无隶属关系；应用内展示的帖子、文章与会馆内容版权归原作者所有。",
                    style = YjDesign.typography.body,
                    color = YjDesign.colors.textSecondary,
                )
                Spacer(Modifier.height(2.dp))
                YjText(
                    text = "内容许可：CC BY-NC 4.0",
                    style = YjDesign.typography.bodyStrong,
                    color = YjDesign.colors.textPrimary,
                )
                YjText(
                    text = "署名—非商业性使用 4.0 国际（Creative Commons Attribution-NonCommercial 4.0 International）",
                    style = YjDesign.typography.label,
                    color = YjDesign.colors.textTertiary,
                )
            }

            Spacer(Modifier.height(YjSpacing.xl))
        }
    }
}

private data class HealthUi(
    val connected: Boolean,
    val millis: Long,
    val service: String,
    val detail: String,
)

@Composable
private fun AboutInfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = YjSpacing.md, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjText(
            text = label,
            modifier = Modifier.weight(1f),
            style = YjDesign.typography.caption,
            color = YjDesign.colors.textTertiary,
            maxLines = 1,
        )
        YjText(
            text = value,
            modifier = Modifier.weight(2f),
            style = YjDesign.typography.body,
            color = YjDesign.colors.textSecondary,
            maxLines = 1,
            textAlign = TextAlign.End,
        )
    }
}
