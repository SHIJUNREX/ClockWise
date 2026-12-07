package com.screen.blackhole

import android.Manifest
import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalOverscrollConfiguration
import androidx.compose.foundation.OverscrollConfiguration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.screen.blackhole.data.AppSettings
import com.screen.blackhole.data.NightStat
import com.screen.blackhole.data.ReviewStats
import com.screen.blackhole.data.SessionEntry
import com.screen.blackhole.data.UsageReport
import com.screen.blackhole.data.UsageRepository
import com.screen.blackhole.service.UsageMonitorService
import com.screen.blackhole.ui.HomeScreen
import com.screen.blackhole.ui.LaunchScreen
import com.screen.blackhole.ui.OnboardingScreen
import com.screen.blackhole.ui.SettingsScreen
import com.screen.blackhole.ui.theme.Black
import com.screen.blackhole.ui.theme.BlackholeTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
import java.util.Calendar

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        val splashStart = SystemClock.uptimeMillis()
        val splash = installSplashScreen()
        // 系统启动画面只做短暂衔接，真正的动效由 LaunchScreen 播放
        val splashAnim = AppSettings.splashAnimation(this)
        splash.setKeepOnScreenCondition {
            splashAnim && SystemClock.uptimeMillis() - splashStart < 120L
        }
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        super.onCreate(savedInstanceState)
        setContent {
            ClockWiseApp()
        }
        scheduleWeeklyReport()
    }

    /** 每周日 21:00 推送周报 */
    private fun scheduleWeeklyReport() {
        try {
            val am = getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val pi = PendingIntent.getBroadcast(
                this,
                0,
                Intent(this, WeeklyReportReceiver::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            val cal = Calendar.getInstance().apply {
                set(Calendar.DAY_OF_WEEK, Calendar.SUNDAY)
                set(Calendar.HOUR_OF_DAY, 21)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
            if (cal.timeInMillis <= System.currentTimeMillis()) {
                cal.add(Calendar.DAY_OF_YEAR, 7)
            }
            am.setInexactRepeating(
                AlarmManager.RTC_WAKEUP,
                cal.timeInMillis,
                7L * 24 * 60 * 60 * 1000,
                pi
            )
        } catch (_: Throwable) {
            // 调度失败不影响主功能
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ClockWiseApp() {
    val context = LocalContext.current
    var themeMode by remember { mutableIntStateOf(AppSettings.themeMode(context)) }
    val dark = when (themeMode) {
        AppSettings.THEME_DARK -> true
        AppSettings.THEME_LIGHT -> false
        else -> isSystemInDarkTheme()
    }
    // 保留拉伸变形，去掉边缘发光
    CompositionLocalProvider(
        LocalOverscrollConfiguration provides OverscrollConfiguration(
            glowColor = androidx.compose.ui.graphics.Color.Transparent
        )
    ) {
        BlackholeTheme(darkTheme = dark) {
            AppRoot(
                themeMode = themeMode,
                onThemeChange = { mode ->
                    themeMode = mode
                    AppSettings.setThemeMode(context, mode)
                }
            )
        }
    }
}

@Composable
private fun AppRoot(
    themeMode: Int,
    onThemeChange: (Int) -> Unit
) {
    val context = LocalContext.current
    val repo = remember { UsageRepository(context) }
    val lifecycleOwner = LocalLifecycleOwner.current

    var granted by remember { mutableStateOf(repo.hasUsageAccess()) }
    var screen by remember { mutableIntStateOf(0) } // 0 = 首页, 1 = 设置
    var report by remember { mutableStateOf<UsageReport?>(null) }
    var nightStat by remember { mutableStateOf<NightStat?>(null) }
    var reviewStats by remember { mutableStateOf<ReviewStats?>(null) }
    var sessions by remember { mutableStateOf<List<SessionEntry>>(emptyList()) }
    var streak by remember { mutableIntStateOf(0) }
    var refreshTick by remember { mutableIntStateOf(0) }
    var refreshing by remember { mutableStateOf(false) }

    val notificationLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { /* 拒绝也不影响统计，只是没有通知 */ }

    // 每次回到前台重新检查权限并触发刷新
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                granted = repo.hasUsageAccess()
                refreshTick++
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // 前台可见时每 8 秒刷新一次；手动点刷新会立即重查
    LaunchedEffect(granted, refreshTick) {
        if (!granted) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val loaded = withContext(Dispatchers.IO) {
                    val r = runCatching { repo.buildReport() }.getOrNull()
                    val n = runCatching { repo.nightStat() }.getOrNull()
                    val s = runCatching { AppSettings.reviewStats(context) }.getOrNull()
                    val se = runCatching { AppSettings.sessionsToday(context) }.getOrDefault(emptyList())
                    val st = runCatching {
                        repo.entertainmentStreak(AppSettings.dailyLimitMinutes(context))
                    }.getOrDefault(0)
                    LoadedData(r, n, s, se, st)
                }
                report = loaded.report
                nightStat = loaded.night
                reviewStats = loaded.review
                sessions = loaded.sessions
                streak = loaded.streak
                refreshing = false
                delay(8_000L)
            }
        }
    }

    // 有权限且开启监控时拉起前台服务
    LaunchedEffect(granted) {
        if (granted && AppSettings.monitorEnabled(context)) {
            UsageMonitorService.start(context)
        }
    }

    // Android 13+ 通知权限
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val grantedNotif = ContextCompat.checkSelfPermission(
                context, Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!grantedNotif) {
                runCatching {
                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }

    BackHandler(enabled = screen == 1) {
        screen = 0
        refreshTick++
    }

    var showLaunch by rememberSaveable { mutableStateOf(AppSettings.splashAnimation(context)) }
    if (showLaunch) {
        LaunchScreen(onFinish = { showLaunch = false })
        return
    }

    Box(
        Modifier
            .fillMaxSize()
            .background(Black.Bg)
    ) {
        when {
            !granted -> OnboardingScreen(
                onRequestPermission = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                }
            )

            screen == 0 -> HomeScreen(
                report = report,
                nightStat = nightStat,
                reviewStats = reviewStats,
                sessions = sessions,
                streak = streak,
                refreshing = refreshing,
                onOpenSettings = { screen = 1 },
                onRefresh = {
                    if (!refreshing) {
                        refreshing = true
                        refreshTick++
                    }
                }
            )

            else -> SettingsScreen(
                onBack = {
                    screen = 0
                    refreshTick++
                },
                hasPermission = granted,
                onRequestPermission = {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)
                                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                        )
                    }
                },
                themeMode = themeMode,
                onThemeChange = onThemeChange
            )
        }
    }
}

private data class LoadedData(
    val report: UsageReport?,
    val night: NightStat?,
    val review: ReviewStats?,
    val sessions: List<SessionEntry>,
    val streak: Int
)
