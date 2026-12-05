package top.crazying.forum

import android.app.Application
import top.crazying.forum.di.AppContainer

class ForumApplication : Application() {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer()
    }
}
