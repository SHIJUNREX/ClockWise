package com.screen.blackhole.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.IBinder
import android.os.PowerManager
import com.screen.blackhole.MainActivity
import com.screen.blackhole.R
import com.screen.blackhole.ReviewActivity
import com.screen.blackhole.data.AppSettings
import com.screen.blackhole.data.UsageRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** 前台服务：定时检查前台应用并更新提醒 */
class UsageMonitorService : Service() {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private var repo: UsageRepository? = null
    private var tickJob: Job? = null
    private var lastTitle: String? = null
    private var lastText: String? = null
    private var sessionPkg: String? = null
    private var sessionStart = 0L
    private var lastEntAt = 0L

    override fun onCreate() {
        super.onCreate()
        repo = UsageRepository(this)
        ensureChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        try {
            startForeground(NOTIF_ID, buildStatusNotification(lastTitle, lastText))
        } catch (t: Throwable) {
            stopSelf()
            return START_NOT_STICKY
        }
        // 防止重复 start 产生多个计时循环
        if (tickJob?.isActive != true) {
            tickJob = scope.launch {
                while (isActive) {
                    try {
                        tick()
                    } catch (_: Throwable) {
                        // 单次失败不终止循环
                    }
                    delay(15_000L)
                }
            }
        }
        return START_STICKY
    }

    private fun tick() {
        val r = repo ?: return
        if (!r.hasUsageAccess()) return
        if (!AppSettings.monitorEnabled(this)) return

        val now = System.currentTimeMillis()

        // 熄屏或锁屏时视为离开，结算当前会话
        val power = getSystemService(Context.POWER_SERVICE) as? PowerManager
        if (power != null && !power.isInteractive) {
            if (sessionPkg != null) settleSession(now)
            notifyStatus(null, null)
            return
        }

        val pkg = r.currentForeground() ?: return
        val ent = AppSettings.entertainment(this)
        val isEntertainment = ent.contains(pkg)

        trackSession(pkg, isEntertainment, now)

        if (!isEntertainment) {
            notifyStatus(null, null)
            return
        }

        val used = r.todayMillisFor(pkg)
        val limitMin = AppSettings.dailyLimitMinutes(this)
        val limitMs = limitMin * 60_000L
        val label = r.labelOf(pkg)
        val usedMin = (used / 60_000L).toInt()

        if (used >= limitMs) {
            notifyStatus("$label · $usedMin 分钟", "已超过今天 $limitMin 分钟额度，该停了")
            if (!AppSettings.warnedToday(this, pkg)) {
                AppSettings.markWarned(this, pkg)
                warn(label, usedMin, limitMin)
            }
        } else {
            val left = (limitMin - usedMin).coerceAtLeast(0)
            notifyStatus("$label · $usedMin 分钟", "今天额度还剩 $left 分钟")
        }
    }

    /** 会话跟踪：进入娱乐应用立即记一笔，离开 60 秒后再补时长 */
    private fun trackSession(pkg: String, isEntertainment: Boolean, now: Long) {
        if (isEntertainment) {
            if (sessionPkg != pkg) {
                if (sessionPkg != null) settleSession(now)
                sessionPkg = pkg
                sessionStart = now
                // 进入即记录，不必等离开
                AppSettings.addSessionStart(this, pkg)
            }
            lastEntAt = now
        } else if (sessionPkg != null && now - lastEntAt > 60_000L) {
            settleSession(now)
        }
    }

    private fun settleSession(now: Long) {
        val pkg = sessionPkg ?: return
        // 用最后一次检测到娱乐应用的时间结算，避免把 60 秒防抖期算进使用时长
        val endTime = if (lastEntAt > sessionStart) lastEntAt else now
        val millis = (endTime - sessionStart).coerceAtLeast(0L)
        val minutes = (millis / 60_000L).toInt()
        sessionPkg = null
        sessionStart = 0L
        AppSettings.updateLastSessionMillis(this, millis)
        if (minutes >= 5) {
            showReview(minutes)
        }
    }

    private fun showReview(minutes: Int) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val intent = Intent(this, ReviewActivity::class.java).apply {
                putExtra(ReviewActivity.EXTRA_MINUTES, minutes)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
            val pi = PendingIntent.getActivity(
                this,
                3000 + (minutes % 1000),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_REVIEW)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }
            builder
                .setContentTitle("刚才刷了 $minutes 分钟")
                .setContentText("这段时间值吗？点一下做个复盘")
                .setSmallIcon(R.drawable.ic_stat_blackhole)
                .setAutoCancel(true)
                .setContentIntent(pi)
                .setDefaults(Notification.DEFAULT_ALL)
                .setVisibility(notificationVisibility())
            nm.notify(REVIEW_ID, builder.build())
        } catch (t: Throwable) {
            // 通知被禁用时静默失败
        }
    }

    private fun warn(label: String, usedMin: Int, limitMin: Int) {
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(this, CHANNEL_ALERT)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(this)
            }
            val time = SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date())
            builder
                .setContentTitle("$label 已经超额度了")
                .setContentText("今天 $usedMin 分钟，额度 $limitMin。现在 $time。")
                .setSmallIcon(R.drawable.ic_stat_blackhole)
                .setAutoCancel(true)
                .setOnlyAlertOnce(true)
                .setDefaults(Notification.DEFAULT_ALL)
                .setVisibility(notificationVisibility())
                .setContentIntent(contentIntent(1))
            nm.notify(ALERT_ID, builder.build())
        } catch (t: Throwable) {
            // 通知被禁用时静默失败
        }
    }

    private fun notifyStatus(title: String?, text: String?) {
        if (title == lastTitle && text == lastText) return
        lastTitle = title
        lastText = text
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            nm.notify(NOTIF_ID, buildStatusNotification(title, text))
        } catch (t: Throwable) {
            // 忽略
        }
    }

    private fun buildStatusNotification(title: String?, text: String?): Notification {
        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_STATUS)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }
        builder
            .setContentTitle(title ?: "ClockWise 运行中")
            .setContentText(text ?: "正在记录你的屏幕时间")
            .setSmallIcon(R.drawable.ic_stat_blackhole)
            .setContentIntent(contentIntent(0))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setShowWhen(false)
            .setVisibility(notificationVisibility())
        return builder.build()
    }

    private fun notificationVisibility(): Int =
        if (AppSettings.lockScreenDetail(this)) Notification.VISIBILITY_PUBLIC
        else Notification.VISIBILITY_PRIVATE

    private fun contentIntent(requestCode: Int): PendingIntent {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        return PendingIntent.getActivity(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun ensureChannels() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        try {
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            val status = NotificationChannel(
                CHANNEL_STATUS, "实时计时", NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "常驻显示你今天刷了多久"
                setShowBadge(false)
            }
            val alert = NotificationChannel(
                CHANNEL_ALERT, "超时警告", NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "娱乐时间超过额度时提醒你"
            }
            val review = NotificationChannel(
                CHANNEL_REVIEW, "时间复盘", NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "刷完后问一句这段时间值不值"
            }
            nm.createNotificationChannel(status)
            nm.createNotificationChannel(alert)
            nm.createNotificationChannel(review)
        } catch (t: Throwable) {
            // 忽略
        }
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        private const val CHANNEL_STATUS = "status"
        private const val CHANNEL_ALERT = "alert"
        private const val CHANNEL_REVIEW = "review"
        private const val NOTIF_ID = 1001
        private const val ALERT_ID = 1002
        private const val REVIEW_ID = 1003

        fun start(context: Context) {
            try {
                val intent = Intent(context, UsageMonitorService::class.java)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    context.startForegroundService(intent)
                } else {
                    context.startService(intent)
                }
            } catch (t: Throwable) {
                // 系统限制后台启动时静默失败，下次打开 App 再拉起
            }
        }

        fun stop(context: Context) {
            try {
                context.stopService(Intent(context, UsageMonitorService::class.java))
            } catch (t: Throwable) {
                // 忽略
            }
        }
    }
}
