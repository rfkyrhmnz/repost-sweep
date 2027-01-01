package com.repostsweep.app.util

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.repostsweep.app.MainActivity
import com.repostsweep.app.R
import java.text.NumberFormat
import java.util.Locale

object CompletionNotifier {

  private const val CHANNEL_ID = "unreel_clean_done"
  private const val NOTIFICATION_ID = 4101

  fun ensureChannel(context: Context) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
      if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
        val channel = NotificationChannel(
          CHANNEL_ID,
          "Notifikasi Pembersihan Unreel",
          NotificationManager.IMPORTANCE_HIGH
        ).apply {
          description = "Memberi tahu saat semua repost TikTok sudah selesai dibersihkan hingga 0."
          enableVibration(true)
        }
        mgr.createNotificationChannel(channel)
      }
    }
  }

  fun notifyAllClean(context: Context, cleanedCount: Int, username: String?) {
    ensureChannel(context)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val granted = ContextCompat.checkSelfPermission(
        context,
        Manifest.permission.POST_NOTIFICATIONS
      ) == PackageManager.PERMISSION_GRANTED
      if (!granted) return
    }

    val openIntent = Intent(context, MainActivity::class.java).apply {
      flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
    }
    val pendingIntent = PendingIntent.getActivity(
      context,
      0,
      openIntent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )

    val formattedCount = NumberFormat.getIntegerInstance(Locale.US).format(cleanedCount.coerceAtLeast(0))
    val handleSuffix = username?.takeIf { it.isNotBlank() }?.let { " (@$it)" } ?: ""
    val body = if (cleanedCount > 0) {
      "$formattedCount repost berhasil dihapus$handleSuffix. Sekarang 0 tersisa — akun kamu sudah bersih!"
    } else {
      "Semua repost TikTok kamu$handleSuffix sudah bersih (0 tersisa)."
    }

    val notif = NotificationCompat.Builder(context, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle("Semua Repost Sudah Bersih! ✓")
      .setContentText(body)
      .setStyle(NotificationCompat.BigTextStyle().bigText(body))
      .setPriority(NotificationCompat.PRIORITY_HIGH)
      .setAutoCancel(true)
      .setContentIntent(pendingIntent)
      .build()

    runCatching {
      NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, notif)
    }
  }
}
