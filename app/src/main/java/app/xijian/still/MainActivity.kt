package app.xijian.still

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.getValue
import app.xijian.still.data.prefs.AppSettings
import app.xijian.still.ui.navigation.XijianRoot
import app.xijian.still.ui.theme.XijianTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val container = (application as XijianApplication).container
        setContent {
            val settings by container.settings.settings.collectAsStateWithLifecycle(AppSettings())
            XijianTheme(themeId = settings.themeId, darkMode = settings.darkMode, reduceMotion = settings.reduceMotion) {
                XijianRoot(container)
            }
        }
    }
}
