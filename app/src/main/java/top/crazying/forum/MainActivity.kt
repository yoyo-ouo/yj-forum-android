package top.crazying.forum

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import top.crazying.forum.core.ui.theme.YjTheme
import top.crazying.forum.feature.home.HomeRoute

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            YjTheme {
                HomeRoute()
            }
        }
    }
}
