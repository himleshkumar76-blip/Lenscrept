package com.lenscraft.studio.media

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import com.lenscraft.studio.R

/** Displays real export progress notifications so users can minimize the app during MP4 render. */
object ExportNotifier {
    private const val CHANNEL_ID = "lenscraft_export_progress"
    private const val NOTIF_ID = 9002

    private fun ensureChannel(context: Context): NotificationManager {
        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val ch = NotificationChannel(
                CHANNEL_ID,
                "Video Export Progress",
                NotificationManager.IMPORTANCE_LOW
            ).apply { description = "Live MP4 rendering progress" }
            nm.createNotificationChannel(ch)
        }
        return nm
    }

    fun updateProgress(context: Context, percent: Int) {
        runCatching {
            val nm = ensureChannel(context)
            val p = percent.coerceIn(0, 100)
            val n = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("LensCraft Exporting...")
                .setContentText("$p% completed")
                .setProgress(100, p, false)
                .setOngoing(p < 100)
                .setOnlyAlertOnce(true)
                .build()
            nm.notify(NOTIF_ID, n)
        }
    }

    fun finish(context: Context, message: String) {
        runCatching {
            val nm = ensureChannel(context)
            val n = NotificationCompat.Builder(context, CHANNEL_ID)
                .setSmallIcon(R.mipmap.ic_launcher)
                .setContentTitle("LensCraft Export")
                .setContentText(message)
                .setAutoCancel(true)
                .setOngoing(false)
                .build()
            nm.notify(NOTIF_ID, n)
        }
    }
}
