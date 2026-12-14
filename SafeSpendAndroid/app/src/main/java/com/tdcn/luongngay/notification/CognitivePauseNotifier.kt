package com.tdcn.luongngay.notification

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.tdcn.luongngay.MainActivity
import com.tdcn.luongngay.R
import com.tdcn.luongngay.domain.BudgetCalculator
import com.tdcn.luongngay.model.BudgetSnapshot
import com.tdcn.luongngay.receiver.PauseActionReceiver

object CognitivePauseNotifier {

    const val CHANNEL_COGNITIVE_PAUSE = "cognitive_pause_channel_v2"
    const val CHANNEL_MORNING_SUMMARY = "morning_summary_channel"
    const val CHANNEL_MONITOR_SERVICE = "monitor_foreground_channel"

    const val NOTIF_ID_PAUSE = 1001
    const val NOTIF_ID_MORNING = 1002
    const val NOTIF_ID_SERVICE = 1003

    fun ensureChannels(context: Context) {
        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttr = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val pauseChannel = NotificationChannel(
            CHANNEL_COGNITIVE_PAUSE,
            "Khoảng dừng nhận thức (Trước khi quét QR)",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Nhắc nhẹ định mức an toàn hôm nay khi bạn mở app ngân hàng/ví điện tử"
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 120L, 80L, 120L)
            setSound(soundUri, audioAttr)
        }

        val morningChannel = NotificationChannel(
            CHANNEL_MORNING_SUMMARY,
            "Tổng kết cân bằng ngân sách",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Thông báo nhẹ vào sáng hôm sau khi hệ thống tự động san sẻ vượt chi"
        }

        val serviceChannel = NotificationChannel(
            CHANNEL_MONITOR_SERVICE,
            "Theo dõi điểm chạm ngân hàng",
            NotificationManager.IMPORTANCE_MIN
        ).apply {
            description = "Giữ dịch vụ nhận diện mở app ngân hàng chạy ổn định, tiết kiệm pin"
        }

        manager.createNotificationChannel(pauseChannel)
        manager.createNotificationChannel(morningChannel)
        manager.createNotificationChannel(serviceChannel)
    }

    fun buildMonitorServiceNotification(context: Context): Notification {
        ensureChannels(context)
        val openAppIntent = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        return NotificationCompat.Builder(context, CHANNEL_MONITOR_SERVICE)
            .setSmallIcon(R.drawable.ic_battery_notify)
            .setContentTitle("Lương Ngày đang theo dõi nhẹ nhàng")
            .setContentText("Xử lý 100% cục bộ trên máy • Không lưu mật khẩu/OTP")
            .setContentIntent(openAppIntent)
            .setOngoing(true)
            .setSilent(true)
            .build()
    }

    fun showCognitivePause(context: Context, bankDisplayName: String, snapshot: BudgetSnapshot) {
        if (Settings.canDrawOverlays(context)) {
            FloatingPauseBanner.show(context.applicationContext, bankDisplayName, snapshot)
        }

        if (!hasPostNotificationPermission(context)) return
        ensureChannels(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            10,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val splitIntent = PendingIntent.getBroadcast(
            context,
            11,
            Intent(context, PauseActionReceiver::class.java).apply {
                action = PauseActionReceiver.ACTION_SPLIT_BILL
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val checkOnlyIntent = PendingIntent.getBroadcast(
            context,
            12,
            Intent(context, PauseActionReceiver::class.java).apply {
                action = PauseActionReceiver.ACTION_JUST_CHECK_BALANCE
            },
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val bodyText = BudgetCalculator.buildCognitivePauseMessage(snapshot)

        val notification = NotificationCompat.Builder(context, CHANNEL_COGNITIVE_PAUSE)
            .setSmallIcon(R.drawable.ic_battery_notify)
            .setContentTitle("Khoảng dừng nhận thức • $bankDisplayName")
            .setContentText(bodyText)
            .setStyle(NotificationCompat.BigTextStyle().bigText(bodyText))
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setDefaults(NotificationCompat.DEFAULT_ALL)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .addAction(0, "Trả hộ / Chia tiền", splitIntent)
            .addAction(0, "Chỉ xem số dư", checkOnlyIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_PAUSE, notification)
    }

    fun showMorningSummary(context: Context, message: String) {
        if (!hasPostNotificationPermission(context)) return
        ensureChannels(context)

        val openAppIntent = PendingIntent.getActivity(
            context,
            20,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )

        val notification = NotificationCompat.Builder(context, CHANNEL_MORNING_SUMMARY)
            .setSmallIcon(R.drawable.ic_battery_notify)
            .setContentTitle("Lương Ngày • Cân bằng nhẹ nhàng")
            .setContentText(message)
            .setStyle(NotificationCompat.BigTextStyle().bigText(message))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(openAppIntent)
            .build()

        NotificationManagerCompat.from(context).notify(NOTIF_ID_MORNING, notification)
    }

    fun cancelCognitivePause(context: Context) {
        NotificationManagerCompat.from(context).cancel(NOTIF_ID_PAUSE)
        FloatingPauseBanner.dismiss()
    }

    private fun hasPostNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }
}
