package com.screen.blackhole.data

import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Process
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

data class AppUsage(
    val packageName: String,
    val label: String,
    val millis: Long,
    val isEntertainment: Boolean
)

data class DayStat(val label: String, val millis: Long, val entMillis: Long, val isToday: Boolean)

/** 今天的使用统计：各应用时长、24 小时分布、娱乐应用打开记录，一次遍历得出 */
data class TodayStats(
    val totals: Map<String, Long>,
    val hourly: IntArray,
    val sessions: List<SessionEntry>
)

/** 熬夜统计：近 N 天里 0:00-6:00 有使用的天数与累计分钟 */
data class NightStat(val days: Int, val totalMinutes: Int)

data class UsageReport(
    val totalMillis: Long,
    val entertainmentMillis: Long,
    val yesterdayMillis: Long,
    val apps: List<AppUsage>,
    val totalAppCount: Int,
    val hourlyMinutes: IntArray,
    val last7: List<DayStat>,
    val limitMinutes: Int,
    val sessions: List<SessionEntry>
) {
    fun entertainmentPercent(): Float =
        if (totalMillis <= 0L) 0f else entertainmentMillis.toFloat() / totalMillis.toFloat()
}

data class InstalledApp(val packageName: String, val label: String)

/** 读取系统使用统计，所有系统调用都做了异常隔离 */
class UsageRepository(private val context: Context) {

    private val usm: UsageStatsManager? = try {
        context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
    } catch (t: Throwable) {
        null
    }

    private val pm: PackageManager = context.packageManager

    /** 不计入统计的包：自己、系统界面、桌面启动器、通话界面等 */
    private val excludedPackages: Set<String> by lazy {
        val set = LinkedHashSet<String>()
        set.add(context.packageName)
        set.add("com.android.systemui")
        set.add("com.miui.systemui")
        set.add("com.android.incallui")
        set.add("com.android.server.telecom")
        set.add("com.android.settings")
        set.add("com.miui.securitycenter")
        // 常见启动器兜底（包可见性受限时可能查不到）
        set.add("com.miui.home")
        set.add("com.google.android.apps.nexuslauncher")
        set.add("com.android.launcher3")
        set.add("com.bbk.launcher2")
        set.add("com.oppo.launcher")
        set.add("com.huawei.android.launcher")
        set.add("com.sec.android.app.launcher")
        set.add("com.oneplus.launcher")
        try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(intent, 0).forEach { ri ->
                ri.activityInfo?.packageName?.let { set.add(it) }
            }
        } catch (t: Throwable) {
            // 忽略
        }
        set
    }

    /** 用事件流计算任意区间的各应用时长（用于「昨天」这类跨天区间） */
    private fun computeRangeUsage(start: Long, end: Long): Map<String, Long> {
        val totals = HashMap<String, Long>()
        val manager = usm ?: return totals
        try {
            val events = manager.queryEvents(start, end) ?: return totals
            val ev = UsageEvents.Event()
            var activePkg: String? = null
            var activeStart = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                val t = ev.timeStamp
                when (ev.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (activePkg != null && activeStart > 0L) {
                            totals[activePkg] = (totals[activePkg] ?: 0L) + (t - activeStart)
                        }
                        activePkg = ev.packageName
                        activeStart = t
                    }
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        if (activePkg != null && ev.packageName == activePkg && activeStart > 0L) {
                            totals[activePkg] = (totals[activePkg] ?: 0L) + (t - activeStart)
                            activePkg = null
                            activeStart = 0L
                        }
                    }
                }
            }
            if (activePkg != null && activeStart > 0L) {
                totals[activePkg] = (totals[activePkg] ?: 0L) + (end - activeStart)
            }
        } catch (t: Throwable) {
            // 忽略
        }
        return totals
    }

    /**
     * 一次事件遍历同时算出：各应用时长、24 小时分布、娱乐应用打开记录。
     * queryUsageStats 按日桶聚合，跨天时会混入昨天的数据，不能用于「今天」。
     */
    private fun computeTodayStats(ent: Set<String>): TodayStats {
        val totals = HashMap<String, Long>()
        val hourly = IntArray(24)
        val sessions = ArrayList<SessionEntry>()
        val manager = usm ?: return TodayStats(totals, hourly, sessions)
        val start = startOfDay(0)
        val now = System.currentTimeMillis()
        try {
            val events = manager.queryEvents(start, now) ?: return TodayStats(totals, hourly, sessions)
            val ev = UsageEvents.Event()
            var activePkg: String? = null
            var activeStart = 0L
            var entPkg: String? = null
            var entStart = 0L

            fun closeActive(at: Long) {
                if (activePkg != null && activeStart > 0L && at > activeStart) {
                    totals[activePkg!!] = (totals[activePkg!!] ?: 0L) + (at - activeStart)
                    addSpan(hourly, activeStart, at, start)
                }
                activePkg = null
                activeStart = 0L
            }

            fun closeEnt(at: Long) {
                if (entPkg != null && entStart > 0L && at > entStart) {
                    sessions.add(SessionEntry(entStart, entPkg!!, at - entStart))
                }
                entPkg = null
                entStart = 0L
            }

            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                val pkg = ev.packageName
                val t = ev.timeStamp
                when (ev.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        closeActive(t)
                        activePkg = pkg
                        activeStart = t
                        if (ent.contains(pkg)) {
                            // 同应用内部切换不算新的一次打开
                            if (entPkg != pkg) {
                                closeEnt(t)
                                entPkg = pkg
                                entStart = t
                            }
                        } else {
                            closeEnt(t)
                        }
                    }
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        if (activePkg != null && pkg == activePkg) closeActive(t)
                    }
                }
            }
            closeActive(now)
            closeEnt(now)
        } catch (t: Throwable) {
            // 忽略
        }
        return TodayStats(totals, hourly, sessions)
    }

    fun hasUsageAccess(): Boolean {
        return try {
            val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as AppOpsManager
            val mode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                appOps.unsafeCheckOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            } else {
                @Suppress("DEPRECATION")
                appOps.checkOpNoThrow(
                    AppOpsManager.OPSTR_GET_USAGE_STATS,
                    Process.myUid(),
                    context.packageName
                )
            }
            mode == AppOpsManager.MODE_ALLOWED
        } catch (t: Throwable) {
            false
        }
    }

    private var cachedReport: UsageReport? = null
    private var cachedReportAt = 0L

    fun buildReport(): UsageReport {
        val now = System.currentTimeMillis()
        cachedReport?.let { if (now - cachedReportAt < 3000L) return it }
        val report = buildReportInternal()
        cachedReport = report
        cachedReportAt = now
        return report
    }

    private fun buildReportInternal(): UsageReport {
        val ent = AppSettings.entertainment(context)
        val limit = AppSettings.dailyLimitMinutes(context)
        val now = System.currentTimeMillis()
        val dayStart = startOfDay(0)
        val yesterdayStart = startOfDay(1)

        val stats = computeTodayStats(ent)
        val visible = stats.totals.filterKeys { !excludedPackages.contains(it) }
        val yesterday = computeRangeUsage(yesterdayStart, dayStart)
            .filterKeys { !excludedPackages.contains(it) }

        val apps = visible.entries
            .filter { it.value >= 60_000L }
            .map { AppUsage(it.key, labelOf(it.key), it.value, ent.contains(it.key)) }
            .sortedByDescending { it.millis }

        val total = visible.values.sum()
        val entMillis = visible.entries.filter { ent.contains(it.key) }.sumOf { it.value }

        return UsageReport(
            totalMillis = total,
            entertainmentMillis = entMillis,
            yesterdayMillis = yesterday.entries.sumOf { it.value },
            apps = apps.take(10),
            totalAppCount = apps.size,
            hourlyMinutes = stats.hourly,
            last7 = last7Days(),
            limitMinutes = limit,
            sessions = stats.sessions
        )
    }

    fun todayMillisFor(pkg: String): Long = try {
        queryTotals(startOfDay(0), System.currentTimeMillis())[pkg] ?: 0L
    } catch (t: Throwable) {
        0L
    }

    private var lastForeground: String? = null

    /**
     * 当前前台应用。
     * 先扫描最近 6 小时（绝大多数场景足够），找不到再退回全天，
     * 避免每 15 秒轮询都遍历一整天的事件。
     */
    fun currentForeground(): String? {
        val manager = usm ?: return lastForeground
        val now = System.currentTimeMillis()
        val recent = scanLastForeground(now - 6 * 3_600_000L, now, manager)
        if (recent != null) {
            lastForeground = recent
            return recent
        }
        val full = scanLastForeground(startOfDay(0), now, manager)
        if (full != null) lastForeground = full
        return full ?: lastForeground
    }

    private fun scanLastForeground(start: Long, end: Long, manager: UsageStatsManager): String? {
        return try {
            val events = manager.queryEvents(start, end) ?: return null
            val ev = UsageEvents.Event()
            var candidate: String? = null
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                if (ev.eventType == UsageEvents.Event.MOVE_TO_FOREGROUND) {
                    candidate = ev.packageName
                }
            }
            candidate
        } catch (t: Throwable) {
            null
        }
    }

    fun labelOf(pkg: String): String = try {
        pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
    } catch (t: Throwable) {
        pkg
    }

    fun iconOf(pkg: String): Drawable? = try {
        pm.getApplicationIcon(pkg)
    } catch (t: Throwable) {
        null
    }

    fun launchableApps(): List<InstalledApp> {
        return try {
            val intent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
            @Suppress("DEPRECATION")
            val list = pm.queryIntentActivities(intent, 0)
            list.mapNotNull { ri ->
                val pkg = ri.activityInfo?.packageName ?: return@mapNotNull null
                if (pkg == context.packageName) return@mapNotNull null
                InstalledApp(pkg, runCatching { ri.loadLabel(pm).toString() }.getOrDefault(pkg))
            }.distinctBy { it.packageName }.sortedBy { it.label }
        } catch (t: Throwable) {
            emptyList()
        }
    }

    private fun startOfDay(daysAgo: Int): Long {
        val cal = Calendar.getInstance()
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private fun queryTotals(start: Long, end: Long): Map<String, Long> {
        val out = HashMap<String, Long>()
        val manager = usm ?: return out
        try {
            val stats = manager.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end)
                ?: return out
            for (s in stats) {
                if (s.totalTimeInForeground > 0) {
                    out[s.packageName] = (out[s.packageName] ?: 0L) + s.totalTimeInForeground
                }
            }
        } catch (t: Throwable) {
            // 忽略：权限被撤或厂商实现差异
        }
        return out
    }

    private fun addSpan(minutes: IntArray, from: Long, to: Long, dayStart: Long) {
        if (to <= from) return
        if (to - from > 6 * 3_600_000L) return
        var cursor = from
        var guard = 0
        while (cursor < to && guard < 48) {
            val idx = ((cursor - dayStart) / 3_600_000L).toInt()
            if (idx !in 0..23) {
                cursor += 3_600_000L
                guard++
                continue
            }
            val hourEnd = dayStart + (idx + 1) * 3_600_000L
            val segEnd = if (to < hourEnd) to else hourEnd
            val delta = ((segEnd - cursor) / 60_000L).toInt()
            minutes[idx] = (minutes[idx] + delta).coerceAtMost(60)
            cursor = segEnd
            guard++
        }
    }

    private var cachedNight: NightStat? = null
    private var cachedNightAt: Long = 0L

    /** 熬夜统计，5 分钟缓存，避免每次刷新都遍历 30 天事件 */
    fun nightStat(): NightStat {
        val now = System.currentTimeMillis()
        val cached = cachedNight
        if (cached != null && now - cachedNightAt < 300_000L) return cached
        val fresh = computeNightStat(30)
        cachedNight = fresh
        cachedNightAt = now
        return fresh
    }

    private fun computeNightStat(periodDays: Int): NightStat {
        val manager = usm ?: return NightStat(0, 0)
        val now = System.currentTimeMillis()
        val from = startOfDay(periodDays - 1)
        val dayMinutes = HashMap<Long, Int>()
        try {
            val events = manager.queryEvents(from, now) ?: return NightStat(0, 0)
            val ev = UsageEvents.Event()
            var activePkg: String? = null
            var activeStart = 0L
            while (events.hasNextEvent()) {
                events.getNextEvent(ev)
                val t = ev.timeStamp
                when (ev.eventType) {
                    UsageEvents.Event.MOVE_TO_FOREGROUND -> {
                        if (activePkg != null && activeStart > 0L) addNightSpan(dayMinutes, activeStart, t)
                        activePkg = ev.packageName
                        activeStart = t
                    }
                    UsageEvents.Event.MOVE_TO_BACKGROUND -> {
                        if (activePkg != null && ev.packageName == activePkg && activeStart > 0L) {
                            addNightSpan(dayMinutes, activeStart, t)
                            activePkg = null
                            activeStart = 0L
                        }
                    }
                }
            }
            if (activePkg != null && activeStart > 0L) addNightSpan(dayMinutes, activeStart, now)
        } catch (t: Throwable) {
            return NightStat(0, 0)
        }
        val days = dayMinutes.count { it.value >= 1 }
        val total = dayMinutes.values.sum()
        return NightStat(days, total)
    }

    private fun addNightSpan(map: MutableMap<Long, Int>, from: Long, to: Long) {
        if (to <= from) return
        if (to - from > 12 * 3_600_000L) return
        var cursor = from
        var guard = 0
        val cal = Calendar.getInstance()
        while (cursor < to && guard < 96) {
            cal.timeInMillis = cursor
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            val nextHour = cursor + (60 - cal.get(Calendar.MINUTE)) * 60_000L
            val segEnd = if (to < nextHour) to else nextHour
            if (hour in 0..5) {
                val dayStart = startOfDayOf(cursor)
                val minutes = ((segEnd - cursor) / 60_000L).toInt()
                if (minutes > 0) map[dayStart] = (map[dayStart] ?: 0) + minutes
            }
            cursor = segEnd
            guard++
        }
    }

    private fun startOfDayOf(ts: Long): Long {
        val cal = Calendar.getInstance().apply { timeInMillis = ts }
        cal.set(Calendar.HOUR_OF_DAY, 0)
        cal.set(Calendar.MINUTE, 0)
        cal.set(Calendar.SECOND, 0)
        cal.set(Calendar.MILLISECOND, 0)
        return cal.timeInMillis
    }

    private var cachedLast7: List<DayStat>? = null
    private var cachedLast7At: Long = 0L

    private fun last7Days(): List<DayStat> {
        val now = System.currentTimeMillis()
        val cached = cachedLast7
        if (cached != null && now - cachedLast7At < 60_000L) return cached
        val fresh = computeLast7Days()
        cachedLast7 = fresh
        cachedLast7At = now
        return fresh
    }

    private fun computeLast7Days(): List<DayStat> {
        val out = ArrayList<DayStat>(7)
        val fmt = SimpleDateFormat("M/d", Locale.getDefault())
        val ent = AppSettings.entertainment(context)
        for (i in 6 downTo 0) {
            val s = startOfDay(i)
            val e = startOfDay(i - 1)
            // 今天用事件流精确计算，历史天用日桶聚合
            val totals = if (i == 0) computeTodayStats(ent).totals else queryTotals(s, e)
            val visible = totals.filterKeys { !excludedPackages.contains(it) }
            val total = visible.values.sum()
            val entMillis = visible.entries.filter { ent.contains(it.key) }.sumOf { it.value }
            val cal = Calendar.getInstance().apply { timeInMillis = s }
            out.add(DayStat(fmt.format(cal.time), total, entMillis, i == 0))
        }
        return out
    }

    /** 连续达标天数：从昨天往前数娱乐时长未超额度的天数；今天已超额则归零 */
    fun entertainmentStreak(limitMinutes: Int): Int {
        val limitMs = limitMinutes * 60_000L
        val days = last7Days()
        if (days.isEmpty()) return 0
        val today = days.last()
        if (today.entMillis > limitMs) return 0
        var streak = 0
        for (i in days.size - 2 downTo 0) {
            if (days[i].entMillis <= limitMs) streak++ else break
        }
        return streak
    }

    /** 今天各娱乐应用的会话是否已被服务记录（用于诊断） */
    fun hadSessionToday(): Boolean = AppSettings.sessionsToday(context).isNotEmpty()
}
