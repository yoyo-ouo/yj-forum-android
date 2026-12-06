package top.crazying.forum

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import top.crazying.forum.core.ui.LocalAppContainer
import top.crazying.forum.ui.AppRoot

class MainActivity : ComponentActivity() {

    private var deepLinkPostId by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        deepLinkPostId = intent.deepLinkPostId()
        val container = (application as ForumApplication).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AppRoot(
                    container = container,
                    deepLinkPostId = deepLinkPostId,
                    onDeepLinkConsumed = { deepLinkPostId = null },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        deepLinkPostId = intent.deepLinkPostId()
    }
}

/** yjlt://posts/<id> → 帖子 id；其他链接忽略。 */
private fun Intent?.deepLinkPostId(): String? {
    val data = this?.data ?: return null
    if (data.scheme != "yjlt" || data.host != "posts") return null
    return data.pathSegments.firstOrNull()?.takeIf { id ->
        id.isNotBlank() && id.length <= 64 && id.all { it.isLetterOrDigit() || it == '-' || it == '_' }
    }
}
