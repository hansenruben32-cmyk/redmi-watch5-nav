package id.redminav.watch5

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat

object WatchNotifier {
    const val CHANNEL_ID = "redminav_watch_alerts"
    private const val WATCH_NOTIF_ID = 5051

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Arah Belokan Redmi Watch",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "Meneruskan arah Google Maps ke Redmi Watch 5 Active melalui Mi Fitness"
                enableVibration(false)
                setSound(null, null)
                setShowBadge(false)
            }
            nm.createNotificationChannel(channel)
        }
    }

    fun hasPostPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun sendToWatch(context: Context, title: String, body: String) {
        if (!hasPostPermission(context)) return
        ensureChannel(context)

        val nm = NotificationManagerCompat.from(context)
        // Cancel before re-posting so Mi Fitness always treats it as a fresh alert & vibrates the watch
        nm.cancel(WATCH_NOTIF_ID)

        val notification = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_nav_arrow)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setCategory(NotificationCompat.CATEGORY_NAVIGATION)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setOnlyAlertOnce(false)
            .setAutoCancel(true)
            .setSilent(true)
            .build()

        try {
            nm.notify(WATCH_NOTIF_ID, notification)
            BridgeState.recordSent(title, body)
        } catch (_: SecurityException) {
            // Permission revoked at runtime
        }
    }

    fun clearWatchAlert(context: Context) {
        NotificationManagerCompat.from(context).cancel(WATCH_NOTIF_ID)
    }

    fun sendTestAlert(context: Context) {
        sendToWatch(
            context = context,
            title = "⬅️ 150 m",
            body = "Belok kiri ke Jl. Sudirman • 12 mnt (14:25)"
        )
    }
}
