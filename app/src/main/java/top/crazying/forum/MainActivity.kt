package top.crazying.forum

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import top.crazying.forum.core.ui.LocalAppContainer
import top.crazying.forum.ui.AppRoot

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as ForumApplication).container
        setContent {
            CompositionLocalProvider(LocalAppContainer provides container) {
                AppRoot(container)
            }
        }
    }
}
