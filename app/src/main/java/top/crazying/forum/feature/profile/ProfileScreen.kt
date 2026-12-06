package top.crazying.forum.feature.profile

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.crazying.forum.core.net.ApiException
import top.crazying.forum.core.ui.components.YjAvatar
import top.crazying.forum.core.ui.components.YjButton
import top.crazying.forum.core.ui.components.YjButtonVariant
import top.crazying.forum.core.ui.components.YjCard
import top.crazying.forum.core.ui.components.YjEmpty
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjSizes
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.util.formatCount
import top.crazying.forum.core.util.resolveMediaUrl
import top.crazying.forum.data.remote.dto.StatsDto
import top.crazying.forum.data.remote.dto.UserDto
import top.crazying.forum.data.repository.SessionState
import top.crazying.forum.di.AppContainer
import java.time.LocalDate

/** 个人页：顶部账号卡片（头像/前缀/灵力/签到/三列统计）+ 功能入口。 */
@Composable
fun ProfileScreen(
    container: AppContainer,
    onOpenSettings: () -> Unit,
    onOpenMessages: () -> Unit = {},
    onOpenMyProfile: (String) -> Unit = {},
    onOpenCharacters: () -> Unit = {},
    onOpenFeedback: () -> Unit = {},
    onOpenGuides: () -> Unit = {},
    onOpenChangelogs: () -> Unit = {},
    onOpenSubmissions: () -> Unit = {},
    onOpenSecurity: () -> Unit = {},
) {
    val session by container.authRepository.state.collectAsState()
    val user = (session as? SessionState.LoggedIn)?.user

    ProfileContent(
        modifier = Modifier.statusBarsPadding(),
        verticalArrangement = Arrangement.spacedBy(YjSpacing.md),
    ) {
        YjText(
            text = "个人",
            modifier = Modifier.padding(top = YjSpacing.xs),
            style = YjDesign.typography.title,
            color = YjDesign.colors.textPrimary,
        )
        if (user == null) {
            YjEmpty(text = "登录后可查看个人主页", modifier = Modifier.fillMaxWidth())
            return@ProfileContent
        }
        ProfileCard(container = container, user = user)
        ProfileMenuGroup {
            ProfileMenuRow(
                title = "我的主页",
                icon = YjIconType.Profile,
                onClick = { onOpenMyProfile(user.id) },
            )
            ProfileMenuRow(
                title = "消息中心",
                icon = YjIconType.Mail,
                onClick = onOpenMessages,
            )
            ProfileMenuRow(
                title = "我的角色设定",
                icon = YjIconType.Post,
                onClick = onOpenCharacters,
            )
            ProfileMenuRow(
                title = "我的投稿",
                icon = YjIconType.Journal,
                onClick = onOpenSubmissions,
            )
        }
        ProfileMenuGroup {
            ProfileMenuRow(
                title = "论坛指南",
                icon = YjIconType.Search,
                onClick = onOpenGuides,
            )
            ProfileMenuRow(
                title = "更新日志",
                icon = YjIconType.Calendar,
                onClick = onOpenChangelogs,
            )
            ProfileMenuRow(
                title = "问题反馈",
                icon = YjIconType.Flag,
                onClick = onOpenFeedback,
            )
            ProfileMenuRow(
                title = "账号安全",
                icon = YjIconType.Lock,
                onClick = onOpenSecurity,
            )
            ProfileMenuRow(
                title = "设置",
                icon = YjIconType.Menu,
                onClick = onOpenSettings,
            )
        }
        // 大留白：让内容不贴底栏。
        Spacer(Modifier.height(YjSizes.bottomBarHeight + YjSpacing.xxl))
    }
}

@Composable
private fun ProfileCard(container: AppContainer, user: UserDto) {
    val scope = rememberCoroutineScope()
    var spirit by remember(user.id) { mutableIntStateOf(user.spirit) }
    var lastSignIn by remember(user.id) { mutableStateOf(user.lastSignIn) }
    var signingIn by remember(user.id) { mutableStateOf(false) }
    var stats by remember(user.id) { mutableStateOf<StatsDto?>(null) }
    var replyCount by remember(user.id) { mutableStateOf<Int?>(null) }

    LaunchedEffect(user.id) {
        // 两请求独立失败：其中一个挂了不影响另一个指标。
        runCatching { container.userRepository.profile(user.id) }
            .onSuccess { stats = it.stats }
        runCatching { container.userRepository.replyCount(user.id) }
            .onSuccess { replyCount = it }
    }

    // 会话层（refreshMe）更新时同步展示值；签到后的本地值不会被覆盖（键未变）。
    LaunchedEffect(user.spirit, user.lastSignIn) {
        spirit = user.spirit
        lastSignIn = user.lastSignIn
    }

    val signedToday = isSignedToday(lastSignIn)

    fun doSignIn() {
        if (signingIn || signedToday) return
        signingIn = true
        scope.launch {
            try {
                val data = container.userRepository.signIn()
                spirit = data.spirit
                lastSignIn = data.lastSignIn.ifBlank { LocalDate.now().toString() }
                container.toast.success("签到成功，灵力值 +10")
                // 同步会话：切页返回/重进个人页时仍能拿到刚更新后的灵力值；同步失败不影响签到反馈。
                try {
                    container.authRepository.refreshMe()
                } catch (_: Exception) {
                    // 忽略：本地展示值已更新，下次进入页面会重新拉取。
                }
            } catch (error: ApiException) {
                if (error.httpStatus == 409) {
                    // 服务端已判定今日签过，把按钮置为已签到，避免反复点击。
                    lastSignIn = LocalDate.now().toString()
                    container.toast.warning(error.message)
                } else {
                    container.toast.error(error.message)
                }
            } catch (error: Exception) {
                container.toast.error(error.message?.takeIf { it.isNotBlank() } ?: "签到失败，请稍后再试")
            } finally {
                signingIn = false
            }
        }
    }

    YjCard(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(YjSpacing.md),
        ) {
            YjAvatar(
                url = resolveMediaUrl(user.avatar),
                name = user.name,
                size = YjSizes.avatarLg,
            )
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
                        color = YjDesign.colors.textPrimary,
                        maxLines = 1,
                    )
                    if (user.prefix.isNotBlank()) {
                        PrefixBadge(user.prefix)
                    }
                }
                Row(
                    verticalAlignment = Alignment.Bottom,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    YjText(
                        text = "灵力值",
                        style = YjDesign.typography.label,
                        color = YjDesign.colors.textTertiary,
                        maxLines = 1,
                    )
                    YjText(
                        text = spirit.toString(),
                        style = YjDesign.typography.bodyStrong,
                        color = YjDesign.colors.primary,
                        maxLines = 1,
                    )
                }
            }
        }

        Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
            YjButton(
                text = if (signedToday) "今日已签到" else "签到 +10",
                onClick = { doSignIn() },
                enabled = !signedToday && !signingIn,
                loading = signingIn,
                variant = YjButtonVariant.Secondary,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceEvenly,
        ) {
            ProfileStat(
                value = stats?.postCount?.let { formatCount(it) } ?: "—",
                label = "帖子",
                modifier = Modifier.weight(1f),
            )
            ProfileStat(
                value = replyCount?.let { formatCount(it) } ?: "—",
                label = "回复",
                modifier = Modifier.weight(1f),
            )
            ProfileStat(
                value = stats?.totalLikes?.let { formatCount(it) } ?: "—",
                label = "被赞",
                modifier = Modifier.weight(1f),
            )
        }
    }
}

/** 前缀徽章：绿色实体色块（文字用 onPrimary，亮/暗色下都可读）。 */
@Composable
private fun PrefixBadge(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(YjDesign.colors.success)
            .padding(horizontal = 6.dp, vertical = 2.dp),
    ) {
        YjText(
            text = text,
            style = YjDesign.typography.label,
            color = YjDesign.colors.onPrimary,
            maxLines = 1,
        )
    }
}

/** 服务端把 last_sign_in 存为 YYYY-MM-DD；兼容带时间戳的旧数据，只比前 10 位。 */
private fun isSignedToday(lastSignIn: String): Boolean {
    val value = lastSignIn.trim()
    if (value.length < 10) return false
    return value.take(10) == LocalDate.now().toString()
}
