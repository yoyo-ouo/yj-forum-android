package top.crazying.forum.feature.update

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import top.crazying.forum.BuildConfig
import top.crazying.forum.di.AppContainer
import kotlin.time.Duration.Companion.minutes

/** 全局轮询间隔。 */
private val CHECK_INTERVAL = 5.minutes

/**
 * 全局更新宿主：抹在主壳外侧即可。
 *
 * - 启动立即检查一次，之后每 5 分钟检查一次（页面离开时随 LaunchedEffect 取消）。
 * - 同一版本在本次进程内只主动提示一次；强制更新弹窗不可跳过。
 */
@Composable
fun AppUpdateHost(container: AppContainer) {
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val scope = rememberCoroutineScope()
    var prompt by remember { mutableStateOf<UpdatePrompt?>(null) }

    LaunchedEffect(Unit) {
        // 轮询跑在页面作用域的 scope 上：离开主壳时一并取消。
        scope.launch {
            while (true) {
                // 弹窗展示期间不重复请求；检查失败静默（下个周期再试），避免轮询刷 Toast。
                if (prompt == null) {
                    val candidate = try {
                        container.releaseRepository.check(BuildConfig.VERSION_NAME).toUpdatePrompt()
                    } catch (cancelled: CancellationException) {
                        throw cancelled
                    } catch (_: Exception) {
                        null
                    }
                    if (candidate != null && UpdatePromptMemory.promptedVersion != candidate.release.version) {
                        UpdatePromptMemory.promptedVersion = candidate.release.version
                        prompt = candidate
                    }
                }
                delay(CHECK_INTERVAL)
            }
        }
    }

    prompt?.let { current ->
        UpdateDialog(
            prompt = current,
            container = container,
            onDismiss = { prompt = null },
            onExit = { activity?.finishAffinity() },
        )
    }
}
