package app.xijian.still

import android.app.Application
import app.xijian.still.service.Notifications

class XijianApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        Notifications.ensureChannel(this)
        container = AppContainer(this)
    }
}
