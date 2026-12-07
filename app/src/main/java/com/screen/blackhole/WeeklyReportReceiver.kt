package com.screen.blackhole

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.screen.blackhole.data.UsageRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** 每周日晚推送上一周的屏幕时间报告 */
class WeeklyReportReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        val pending = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                sendReport(context.applicationContext)
            } catch (_: Throwable) {
                // 报告发送失败不影响其他功能
            } finally {
                pending.finish()
            }
        }
    }

    private fun sendReport(context: Context) {
        val repo = UsageRepository(context)
        if (!repo.hasUsageAccess()) return
        val report = repo.buildReport()
        val days = report.last7
        if (days.isEmpty()) return

        val total = days.sumOf { it.millis }
        val avg = total / days.size
        val worst = days.maxByOrNull { it.millis }

        val text = buildString {
            append("共 ").append(fmt(total)).append("，日均 ").append(fmt(avg))
            if (worst != null && worst.millis > 0) {
                append("；最高 ").append(worst.label).append(" ").append(fmt(worst.millis))
            }
        }

        val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        ensureChannel(context, nm)

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(context, CHANNEL)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(context)
        }
        val pi = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        builder
            .setContentTitle("本周时间报告")
            .setContentText(text)
            .setStyle(Notification.BigTextStyle().bigText(text))
            .setSmallIcon(R.drawable.ic_stat_blackhole)
            .setAutoCancel(true)
            .setVisibility(
                if (com.screen.blackhole.data.AppSettings.lockScreenDetail(context)) {
                    Notification.VISIBILITY_PUBLIC
                } else {
                    Notification.VISIBILITY_PRIVATE
                }
            )
            .setContentIntent(pi)
        nm.notify(NOTIFICATION_ID, builder.build())
    }

    private fun ensureChannel(context: Context, nm: NotificationManager) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val channel = NotificationChannel(
            CHANNEL, "每周报告", NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "每周日晚推送上一周的屏幕时间总结"
        }
        nm.createNotificationChannel(channel)
    }

    private fun fmt(millis: Long): String {
        val minutes = (millis / 60_000L).toInt()
        return if (minutes >= 60) "${minutes / 60} 小时 ${minutes % 60} 分" else "$minutes 分钟"
    }

    companion object {
        private const val CHANNEL = "weekly"
        private const val NOTIFICATION_ID = 4001
    }
}
