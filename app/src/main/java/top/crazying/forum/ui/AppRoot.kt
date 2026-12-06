package top.crazying.forum.ui

import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import top.crazying.forum.core.prefs.AppPreferences
import top.crazying.forum.core.ui.components.YjToastHost
import top.crazying.forum.core.ui.theme.YjDesign
import top.crazying.forum.core.ui.theme.YjTheme
import top.crazying.forum.core.ui.theme.YjThemeMode
import top.crazying.forum.data.repository.SessionState
import top.crazying.forum.di.AppContainer
import top.crazying.forum.feature.auth.AuthScreen
import top.crazying.forum.feature.gate.TermsScreen
import top.crazying.forum.feature.shell.MainShell
import top.crazying.forum.core.ui.components.YjSpinner

@Composable
fun AppRoot(
    container: AppContainer,
    deepLinkPostId: String? = null,
    onDeepLinkConsumed: () -> Unit = {},
) {
    val theme by container.prefs.themeMode.collectAsState(initial = YjThemeMode.System)
    YjTheme(mode = theme) {
        val termsVersion by container.prefs.termsVersion.collectAsState(initial = null)
        val session by container.authRepository.state.collectAsState()
        val scope = rememberCoroutineScope()
        val context = LocalContext.current

        LaunchedEffect(Unit) {
            container.authRepository.restore()
        }

        Box(modifier = Modifier.fillMaxSize().background(YjDesign.colors.background)) {
            when {
                termsVersion != AppPreferences.TERMS_VERSION -> TermsScreen(
                    onAgree = {
                        scope.launch { container.prefs.acceptTerms(AppPreferences.TERMS_VERSION) }
                    },
                    onExit = {
                        (context as? Activity)?.finishAffinity()
                    },
                )

                session is SessionState.Loading -> Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    YjSpinner(size = 30.dp, contentDescription = "加载中")
                }

                session is SessionState.LoggedOut -> AuthScreen(
                    repository = container.authRepository,
                    onToast = { text, success ->
                        if (success) container.toast.success(text) else container.toast.error(text)
                    },
                )

                session is SessionState.LoggedIn -> MainShell(
                    container = container,
                    deepLinkPostId = deepLinkPostId,
                    onDeepLinkConsumed = onDeepLinkConsumed,
                )
            }

            YjToastHost(container.toast, Modifier.align(Alignment.TopCenter))
        }
    }
}
