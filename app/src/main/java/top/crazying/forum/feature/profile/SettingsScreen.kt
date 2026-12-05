package top.crazying.forum.feature.profile

import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.theme.YjSpacing
import top.crazying.forum.core.ui.theme.YjThemeMode
import top.crazying.forum.di.AppContainer

/** 设置页：账户资料 / 主题选择 / 软件更新 / 关于 / 退出登录。 */
@Composable
fun SettingsScreen(
    container: AppContainer,
    onBack: () -> Unit,
    onOpenAccount: () -> Unit,
    onOpenTheme: () -> Unit,
    onOpenUpdate: () -> Unit,
    onOpenAbout: () -> Unit,
) {
    val themeMode by container.prefs.themeMode.collectAsState(initial = YjThemeMode.System)
    val scope = rememberCoroutineScope()
    var loggingOut by remember { mutableStateOf(false) }

    fun doLogout() {
        if (loggingOut) return
        loggingOut = true
        scope.launch {
            try {
                container.authRepository.logout()
                container.toast.success("已退出登录")
            } finally {
                loggingOut = false
            }
        }
    }

    ProfilePage(title = "设置", onBack = onBack) {
        ProfileContent {
            ProfileMenuGroup {
                ProfileMenuRow(
                    title = "账户资料",
                    icon = YjIconType.Profile,
                    onClick = onOpenAccount,
                )
                ProfileMenuRow(
                    title = "主题选择",
                    icon = YjIconType.Sun,
                    trailingText = themeModeLabel(themeMode),
                    onClick = onOpenTheme,
                )
                ProfileMenuRow(
                    title = "软件更新",
                    icon = YjIconType.Download,
                    onClick = onOpenUpdate,
                )
                ProfileMenuRow(
                    title = "关于",
                    icon = YjIconType.Journal,
                    onClick = onOpenAbout,
                )
                ProfileMenuRow(
                    title = if (loggingOut) "正在退出…" else "退出登录",
                    icon = YjIconType.Logout,
                    danger = true,
                    enabled = !loggingOut,
                    onClick = { doLogout() },
                )
            }
            Spacer(Modifier.height(YjSpacing.xxl))
        }
    }
}
