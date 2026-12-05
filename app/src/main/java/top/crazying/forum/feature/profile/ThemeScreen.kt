package top.crazying.forum.feature.profile

import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.crazying.forum.core.ui.components.YjIconType
import top.crazying.forum.core.ui.components.YjText
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjThemeMode
import top.crazying.forum.di.AppContainer

/** 主题选择：亮色 / 暗色 / 跟随系统，扁平单选行，点击立即生效。 */
@Composable
fun ThemeScreen(container: AppContainer, onBack: () -> Unit) {
    val themeMode by container.prefs.themeMode.collectAsState(initial = YjThemeMode.System)
    val scope = rememberCoroutineScope()

    ProfilePage(title = "主题选择", onBack = onBack) {
        ProfileContent {
            ProfileMenuGroup {
                YjThemeMode.entries.forEach { option ->
                    ProfileRadioRow(
                        title = themeModeLabel(option),
                        subtitle = when (option) {
                            YjThemeMode.Light -> "始终使用亮色界面"
                            YjThemeMode.Dark -> "始终使用暗色界面"
                            YjThemeMode.System -> "跟随设备的深浅色设置"
                        },
                        icon = when (option) {
                            YjThemeMode.Light -> YjIconType.Sun
                            YjThemeMode.Dark -> YjIconType.Moon
                            YjThemeMode.System -> YjIconType.System
                        },
                        selected = themeMode == option,
                        onClick = { scope.launch { container.prefs.setThemeMode(option) } },
                    )
                }
            }
            YjText(
                text = "选择后立即生效，并会记住到下次启动。",
                modifier = Modifier.padding(horizontal = 3.dp),
                style = YjDesign.typography.caption,
                color = YjDesign.colors.textTertiary,
            )
        }
    }
}
