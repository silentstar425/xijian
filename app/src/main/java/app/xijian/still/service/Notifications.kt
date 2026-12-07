package app.xijian.still.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import app.xijian.still.MainActivity
import app.xijian.still.R
import app.xijian.still.domain.RunStatus
import app.xijian.still.domain.TimeUtils
import app.xijian.still.domain.TimerUiState

object Notifications {
    const val CHANNEL_ID = "focus_session"
    const val NOTIF_ID = 17

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val mgr = context.getSystemService(NotificationManager::class.java) ?: return
        val existing = mgr.getNotificationChannel(CHANNEL_ID)
        if (existing != null) return
        val channel = NotificationChannel(
            CHANNEL_ID,
            context.getString(R.string.notif_channel_name),
            NotificationManager.IMPORTANCE_LOW,
        ).apply {
            description = context.getString(R.string.notif_channel_desc)
            setShowBadge(false)
            enableVibration(false)
            setSound(null, null)
        }
        mgr.createNotificationChannel(channel)
    }

    fun build(context: Context, state: TimerUiState): Notification {
        ensureChannel(context)
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val pause = PendingIntent.getService(
            context,
            1,
            Intent(context, FocusForegroundService::class.java).setAction(FocusForegroundService.ACTION_PAUSE),
            flags,
        )
        val resume = PendingIntent.getService(
            context,
            2,
            Intent(context, FocusForegroundService::class.java).setAction(FocusForegroundService.ACTION_RESUME),
            flags,
        )
        val time = TimeUtils.formatClock(state.displayMillis)
        val title = when {
            state.status == RunStatus.PAUSED -> "已暂停 · ${state.phase.label}"
            state.isCountUp -> "正计时进行中"
            else -> "${state.phase.label}进行中"
        }
        val text = buildString {
            append(if (state.isCountUp) "已过 $time" else "剩余 $time")
            val label = state.intention.ifBlank { state.taskTitle.orEmpty() }
            if (label.isNotBlank()) {
                append("  ·  ")
                append(label)
            }
        }
        val builder = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_stat_xijian)
            .setContentTitle(title)
            .setContentText(text)
            .setContentIntent(open)
            .setOngoing(state.status == RunStatus.RUNNING || state.status == RunStatus.PAUSED)
            .setOnlyAlertOnce(true)
            .setSilent(true)
            .setCategory(NotificationCompat.CATEGORY_STOPWATCH)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setPriority(NotificationCompat.PRIORITY_LOW)
        if (state.status == RunStatus.RUNNING) {
            builder.addAction(0, context.getString(R.string.notif_pause), pause)
        } else if (state.status == RunStatus.PAUSED) {
            builder.addAction(0, context.getString(R.string.notif_resume), resume)
        }
        return builder.build()
    }
}
