package com.screen.blackhole.data

import android.content.Context
import java.util.Calendar
import java.util.Locale

/** 本地配置：额度、娱乐应用、主题、复盘记录 */
object AppSettings {

    private const val PREFS = "blackhole_prefs"
    private const val KEY_ENT = "entertainment_pkgs"
    private const val KEY_LIMIT = "daily_limit_minutes"
    private const val KEY_MONITOR = "monitor_enabled"
    private const val KEY_WARNED = "warned_records"
    private const val KEY_THEME = "theme_mode"
    private const val KEY_REVIEWS = "review_entries"
    private const val KEY_SESSIONS = "session_entries"
    private const val KEY_SPLASH = "splash_animation"
    private const val KEY_LOCK_DETAIL = "lock_screen_detail"

    const val THEME_SYSTEM = 0
    const val THEME_DARK = 1
    const val THEME_LIGHT = 2

    /** 复盘结果：0 = 值得，1 = 还行，2 = 不值得 */
    const val VERDICT_WORTH = 0
    const val VERDICT_OK = 1
    const val VERDICT_REGRET = 2

    /** 默认娱乐应用（抖音、快手、小红书、微博、西瓜、皮皮虾、知乎、抖音直播） */
    val DEFAULT_ENTERTAINMENT: Set<String> = linkedSetOf(
        "com.ss.android.ugc.aweme",
        "com.ss.android.ugc.aweme.lite",
        "com.smile.gifmaker",
        "com.kuaishou.nebula",
        "com.xingin.xhs",
        "com.sina.weibo",
        "com.ss.android.article.video",
        "com.sup.android.superb",
        "com.zhihu.android",
        "com.ss.android.ugc.live"
    )

    private fun prefs(c: Context) =
        c.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun entertainment(c: Context): Set<String> {
        val raw = prefs(c).getString(KEY_ENT, null) ?: return DEFAULT_ENTERTAINMENT
        return raw.split("|").filter { it.isNotBlank() }.toSet()
    }

    fun setEntertainment(c: Context, pkgs: Set<String>) {
        prefs(c).edit().putString(KEY_ENT, pkgs.joinToString("|")).apply()
    }

    fun dailyLimitMinutes(c: Context): Int = prefs(c).getInt(KEY_LIMIT, 60)

    fun setDailyLimitMinutes(c: Context, v: Int) {
        prefs(c).edit().putInt(KEY_LIMIT, v.coerceIn(10, 600)).apply()
    }

    fun monitorEnabled(c: Context): Boolean = prefs(c).getBoolean(KEY_MONITOR, true)

    fun setMonitorEnabled(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_MONITOR, v).apply()
    }

    fun themeMode(c: Context): Int = prefs(c).getInt(KEY_THEME, THEME_SYSTEM)

    fun setThemeMode(c: Context, v: Int) {
        prefs(c).edit().putInt(KEY_THEME, v).apply()
    }

    fun splashAnimation(c: Context): Boolean = prefs(c).getBoolean(KEY_SPLASH, true)

    fun setSplashAnimation(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_SPLASH, v).apply()
    }

    /** 锁屏时是否显示通知详情，默认关闭 */
    fun lockScreenDetail(c: Context): Boolean = prefs(c).getBoolean(KEY_LOCK_DETAIL, false)

    fun setLockScreenDetail(c: Context, v: Boolean) {
        prefs(c).edit().putBoolean(KEY_LOCK_DETAIL, v).apply()
    }

    fun addReview(c: Context, minutes: Int, verdict: Int) {
        val raw = prefs(c).getString(KEY_REVIEWS, "").orEmpty()
        val list = raw.split("|").filter { it.isNotBlank() }.toMutableList()
        list.add("${System.currentTimeMillis()},$minutes,$verdict")
        val trimmed = list.takeLast(300).joinToString("|")
        prefs(c).edit().putString(KEY_REVIEWS, trimmed).apply()
    }

    fun reviews(c: Context): List<ReviewEntry> {
        val raw = prefs(c).getString(KEY_REVIEWS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        return raw.split("|").mapNotNull { item ->
            val parts = item.split(",")
            if (parts.size != 3) return@mapNotNull null
            val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
            val minutes = parts[1].toIntOrNull() ?: return@mapNotNull null
            val verdict = parts[2].toIntOrNull() ?: return@mapNotNull null
            ReviewEntry(ts, minutes, verdict)
        }
    }

    fun reviewStats(c: Context): ReviewStats {
        val all = reviews(c)
        if (all.isEmpty()) return ReviewStats(0, 0, 0)
        val regretMinutes = all.filter { it.verdict == VERDICT_REGRET }.sumOf { it.minutes }
        val totalMinutes = all.sumOf { it.minutes }
        return ReviewStats(all.size, totalMinutes, regretMinutes)
    }

    fun addSession(c: Context, pkg: String, millis: Long) {
        val raw = prefs(c).getString(KEY_SESSIONS, "").orEmpty()
        val list = raw.split("|").filter { it.isNotBlank() }.toMutableList()
        list.add("${System.currentTimeMillis()},$pkg,$millis")
        prefs(c).edit().putString(KEY_SESSIONS, list.takeLast(240).joinToString("|")).apply()
    }

    /** 进入娱乐应用时立即记一笔（时长先记 0，离开后补上） */
    fun addSessionStart(c: Context, pkg: String) {
        val raw = prefs(c).getString(KEY_SESSIONS, "").orEmpty()
        val list = raw.split("|").filter { it.isNotBlank() }.toMutableList()
        list.add("${System.currentTimeMillis()},$pkg,0")
        prefs(c).edit().putString(KEY_SESSIONS, list.takeLast(240).joinToString("|")).apply()
    }

    /** 离开后把最后一条记录的停留时长补上 */
    fun updateLastSessionMillis(c: Context, millis: Long) {
        val raw = prefs(c).getString(KEY_SESSIONS, "").orEmpty()
        val list = raw.split("|").filter { it.isNotBlank() }.toMutableList()
        if (list.isEmpty()) return
        val parts = list.last().split(",")
        if (parts.size != 3) return
        list[list.size - 1] = "${parts[0]},${parts[1]},$millis"
        prefs(c).edit().putString(KEY_SESSIONS, list.joinToString("|")).apply()
    }

    /** 今天的娱乐会话记录 */
    fun sessionsToday(c: Context): List<SessionEntry> {
        val raw = prefs(c).getString(KEY_SESSIONS, "").orEmpty()
        if (raw.isBlank()) return emptyList()
        val cal = Calendar.getInstance().apply {
            set(Calendar.HOUR_OF_DAY, 0)
            set(Calendar.MINUTE, 0)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        val start = cal.timeInMillis
        return raw.split("|").mapNotNull { item ->
            val parts = item.split(",")
            if (parts.size != 3) return@mapNotNull null
            val ts = parts[0].toLongOrNull() ?: return@mapNotNull null
            val millis = parts[2].toLongOrNull() ?: return@mapNotNull null
            if (ts < start) return@mapNotNull null
            SessionEntry(ts, parts[1], millis)
        }
    }

    fun warnedToday(c: Context, pkg: String): Boolean {
        val key = dayKey() + "@" + pkg
        return prefs(c).getString(KEY_WARNED, "").orEmpty().contains(key)
    }

    fun markWarned(c: Context, pkg: String) {
        val key = dayKey() + "@" + pkg
        val cur = prefs(c).getString(KEY_WARNED, "").orEmpty()
        val set = cur.split("|").filter { it.isNotBlank() }.toMutableSet()
        set.add(key)
        // 只保留最近 200 条，避免无限增长
        val trimmed = set.toList().takeLast(200).joinToString("|")
        prefs(c).edit().putString(KEY_WARNED, trimmed).apply()
    }

    private fun dayKey(): String {
        val cal = Calendar.getInstance()
        return String.format(
            Locale.US,
            "%04d%02d%02d",
            cal.get(Calendar.YEAR),
            cal.get(Calendar.MONTH) + 1,
            cal.get(Calendar.DAY_OF_MONTH)
        )
    }
}

data class ReviewEntry(val timestamp: Long, val minutes: Int, val verdict: Int)

data class SessionEntry(val timestamp: Long, val pkg: String, val millis: Long)

data class ReviewStats(val count: Int, val totalMinutes: Int, val regretMinutes: Int) {
    /** 后悔率：0..1 */
    fun regretRatio(): Float =
        if (totalMinutes <= 0) 0f else regretMinutes.toFloat() / totalMinutes.toFloat()
}
