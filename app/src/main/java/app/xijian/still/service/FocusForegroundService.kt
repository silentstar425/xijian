package app.xijian.still.service

import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.ServiceCompat
import app.xijian.still.XijianApplication
import app.xijian.still.domain.RunStatus
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class FocusForegroundService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private var observeJob: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val container = (application as XijianApplication).container
        when (intent?.action) {
            ACTION_PAUSE -> container.timer.pause()
            ACTION_RESUME -> container.timer.resume()
            ACTION_STOP -> {
                stopForegroundSilently()
                stopSelf()
                return START_NOT_STICKY
            }
        }
        scope.launch {
            container.timer.awaitReady()
            val state = container.timer.state.value
            if (state.status != RunStatus.RUNNING && state.status != RunStatus.PAUSED) {
                stopForegroundSilently()
                stopSelf()
                return@launch
            }
            promote(Notifications.build(this@FocusForegroundService, state))
            observe()
        }
        return START_STICKY
    }

    private fun observe() {
        if (observeJob != null) return
        val container = (application as XijianApplication).container
        observeJob = scope.launch {
            var lastSecond = -1L
            container.timer.state.collectLatest { state ->
                if (state.status != RunStatus.RUNNING && state.status != RunStatus.PAUSED) {
                    delay(200)
                    if (container.timer.state.value.status != RunStatus.RUNNING &&
                        container.timer.state.value.status != RunStatus.PAUSED
                    ) {
                        stopForegroundSilently()
                        stopSelf()
                    }
                    return@collectLatest
                }
                val second = state.displayMillis / 1000L
                if (second != lastSecond) {
                    lastSecond = second
                    promote(Notifications.build(this@FocusForegroundService, state))
                }
            }
        }
    }

    private fun promote(notification: android.app.Notification) {
        val ambientOn = try {
            (application as XijianApplication).container.ambient.playing.value
        } catch (_: Exception) {
            false
        }
        val types = if (Build.VERSION.SDK_INT >= 34) {
            var t = ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            if (ambientOn) t = t or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
            t
        } else if (Build.VERSION.SDK_INT >= 29) {
            if (ambientOn) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        } else {
            0
        }
        try {
            if (Build.VERSION.SDK_INT >= 29) {
                ServiceCompat.startForeground(
                    this,
                    Notifications.NOTIF_ID,
                    notification,
                    types,
                )
            } else {
                @Suppress("DEPRECATION")
                startForeground(Notifications.NOTIF_ID, notification)
            }
        } catch (_: Exception) {
            try {
                @Suppress("DEPRECATION")
                startForeground(Notifications.NOTIF_ID, notification)
            } catch (_: Exception) {
            }
        }
    }

    private fun stopForegroundSilently() {
        try {
            ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        } catch (_: Exception) {
        }
    }

    override fun onDestroy() {
        observeJob?.cancel()
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val ACTION_SYNC = "app.xijian.still.action.SYNC"
        const val ACTION_STOP = "app.xijian.still.action.STOP"
        const val ACTION_PAUSE = "app.xijian.still.action.PAUSE"
        const val ACTION_RESUME = "app.xijian.still.action.RESUME"
    }
}
