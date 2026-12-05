package top.crazying.forum.core.ui

import androidx.compose.runtime.staticCompositionLocalOf
import top.crazying.forum.di.AppContainer

val LocalAppContainer = staticCompositionLocalOf<AppContainer> {
    error("AppContainer 未提供：请在 setContent 处用 CompositionLocalProvider 注入")
}
