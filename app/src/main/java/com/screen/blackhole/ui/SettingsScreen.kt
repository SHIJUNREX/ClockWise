package com.screen.blackhole.ui

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.app.NotificationManagerCompat
import com.screen.blackhole.BuildConfig
import com.screen.blackhole.data.AppSettings
import com.screen.blackhole.data.InstalledApp
import com.screen.blackhole.data.UsageRepository
import com.screen.blackhole.service.UsageMonitorService
import com.screen.blackhole.ui.components.AmbientGlow
import com.screen.blackhole.ui.components.AppIcon
import com.screen.blackhole.ui.components.BouncyClickable
import com.screen.blackhole.ui.components.GlassCard
import com.screen.blackhole.ui.components.SectionTitle
import com.screen.blackhole.ui.theme.Black
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    hasPermission: Boolean,
    onRequestPermission: () -> Unit,
    themeMode: Int,
    onThemeChange: (Int) -> Unit
) {
    val context = LocalContext.current
    val repo = remember { UsageRepository(context) }
    val notificationsEnabled = remember {
        NotificationManagerCompat.from(context).areNotificationsEnabled()
    }

    var limit by remember { mutableIntStateOf(AppSettings.dailyLimitMinutes(context)) }
    var monitor by remember { mutableStateOf(AppSettings.monitorEnabled(context)) }
    var splashAnim by remember { mutableStateOf(AppSettings.splashAnimation(context)) }
    var lockDetail by remember { mutableStateOf(AppSettings.lockScreenDetail(context)) }
    var entertainment by remember { mutableStateOf(AppSettings.entertainment(context)) }
    var apps by remember { mutableStateOf<List<InstalledApp>>(emptyList()) }
    var loading by remember { mutableStateOf(true) }
    var query by remember { mutableStateOf("") }

    val filteredApps = remember(apps, query) {
        if (query.isBlank()) apps else apps.filter { it.label.contains(query, ignoreCase = true) }
    }

    LaunchedEffect(Unit) {
        apps = withContext(Dispatchers.IO) {
            runCatching { repo.launchableApps() }.getOrDefault(emptyList())
        }
        loading = false
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black.Bg)
    ) {
        AmbientGlow()
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 56.dp)
        ) {
        item { SettingsHeader(onBack) }
        item { Spacer(Modifier.height(16.dp)) }

        if (!hasPermission) {
            item {
                GlassCard(Modifier.fillMaxWidth()) {
                    Text(
                        text = "还没有「使用情况访问」权限",
                        color = Black.Text,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        text = "没有这个权限，统计不到任何数据。",
                        color = Black.TextSub,
                        fontSize = 13.sp
                    )
                    Spacer(Modifier.height(14.dp))
                    PillButton(text = "去开启", onClick = onRequestPermission)
                }
                Spacer(Modifier.height(14.dp))
            }
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("每天娱乐额度")
                Spacer(Modifier.height(4.dp))
                Text("超过这个时长会提醒你", color = Black.TextSub, fontSize = 12.sp)
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(30, 45, 60, 90, 120).forEach { m ->
                        val selected = limit == m
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Black.Cyan else Black.CardHi)
                                .clickable {
                                    limit = m
                                    AppSettings.setDailyLimitMinutes(context, m)
                                }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "$m",
                                color = if (selected) Color(0xFF00131C) else Black.TextSub,
                                fontSize = 14.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text("单位：分钟", color = Black.TextDim, fontSize = 11.sp)
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "实时提醒",
                            color = Black.Text,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "通知栏显示正在刷的时长",
                            color = Black.TextSub,
                            fontSize = 12.sp
                        )
                    }
                    Switch(
                        checked = monitor,
                        onCheckedChange = { checked ->
                            monitor = checked
                            AppSettings.setMonitorEnabled(context, checked)
                            if (checked) {
                                UsageMonitorService.start(context)
                            } else {
                                UsageMonitorService.stop(context)
                            }
                        }
                    )
                }
                if (monitor && !notificationsEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        text = "系统通知权限已关闭，提醒不会显示",
                        color = Black.Orange,
                        fontSize = 11.sp
                    )
                }
            }
            Spacer(Modifier.height(18.dp))
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("外观")
                Spacer(Modifier.height(12.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(
                        AppSettings.THEME_SYSTEM to "跟随系统",
                        AppSettings.THEME_DARK to "深色",
                        AppSettings.THEME_LIGHT to "浅色"
                    ).forEach { (mode, label) ->
                        val selected = themeMode == mode
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(14.dp))
                                .background(if (selected) Black.Cyan else Black.CardHi)
                                .clickable { onThemeChange(mode) }
                                .padding(vertical = 12.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = label,
                                color = if (selected) Color(0xFF00131C) else Black.TextSub,
                                fontSize = 13.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
                Spacer(Modifier.height(16.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "启动动画",
                            color = Black.Text,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "关闭后启动更快",
                            color = Black.TextSub,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = splashAnim,
                        onCheckedChange = {
                            splashAnim = it
                            AppSettings.setSplashAnimation(context, it)
                        }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("隐私")
                Spacer(Modifier.height(12.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            text = "锁屏显示通知详情",
                            color = Black.Text,
                            fontSize = 14.sp
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = "关闭后，锁屏只显示「ClockWise」不显示具体应用和时长",
                            color = Black.TextSub,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = lockDetail,
                        onCheckedChange = {
                            lockDetail = it
                            AppSettings.setLockScreenDetail(context, it)
                        }
                    )
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            GlassCard(Modifier.fillMaxWidth()) {
                SectionTitle("系统设置")
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "小米 / 澎湃 OS 需要放开后台，否则提醒可能中断",
                    color = Black.TextSub,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(14.dp))
                PillButton("使用情况访问", Modifier.fillMaxWidth()) {
                    runCatching {
                        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS))
                    }
                }
                Spacer(Modifier.height(8.dp))
                PillButton("应用信息（省电 / 自启动）", Modifier.fillMaxWidth()) {
                    runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS)
                                .setData(Uri.parse("package:${context.packageName}"))
                        )
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
        }

        item {
            SectionTitle("娱乐应用", "勾选计入短视频")
            Spacer(Modifier.height(10.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(Black.CardHi)
                    .padding(horizontal = 14.dp, vertical = 11.dp)
            ) {
                BasicTextField(
                    value = query,
                    onValueChange = { query = it },
                    singleLine = true,
                    textStyle = TextStyle(color = Black.Text, fontSize = 14.sp),
                    cursorBrush = SolidColor(Black.Cyan),
                    decorationBox = { inner ->
                        if (query.isEmpty()) {
                            Text(text = "搜索应用", color = Black.TextDim, fontSize = 14.sp)
                        }
                        inner()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
            Spacer(Modifier.height(8.dp))
            if (loading) {
                Text("正在读取应用列表…", color = Black.TextDim, fontSize = 12.sp)
            }
            Spacer(Modifier.height(6.dp))
        }

        items(filteredApps, key = { it.packageName }) { app ->
            val checked = entertainment.contains(app.packageName)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .clickable {
                        val next = entertainment.toMutableSet()
                        if (checked) next.remove(app.packageName) else next.add(app.packageName)
                        entertainment = next
                        AppSettings.setEntertainment(context, next)
                    }
                    .padding(horizontal = 2.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Checkbox(checked = checked, onCheckedChange = null)
                Spacer(Modifier.width(6.dp))
                AppIcon(pkg = app.packageName, size = 34.dp, corner = 9.dp)
                Spacer(Modifier.width(12.dp))
                Text(
                    text = app.label,
                    color = if (checked) Black.Text else Black.TextSub,
                    fontSize = 14.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item {
            Spacer(Modifier.height(30.dp))
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "ClockWise ${BuildConfig.VERSION_NAME}",
                    color = Black.TextDim,
                    fontSize = 12.sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "数据仅保存在本机，不联网、不上传",
                    color = Black.TextDim,
                    fontSize = 11.sp,
                    textAlign = TextAlign.Center
                )
            }
            Spacer(Modifier.height(30.dp))
        }
        }
    }
}

@Composable
private fun SettingsHeader(onBack: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        BouncyClickable(onClick = onBack) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(Black.Card.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.ArrowBack,
                    contentDescription = "返回",
                    tint = Black.TextSub,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Text(
            text = "设置",
            color = Black.Text,
            fontSize = 25.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun PillButton(text: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    BouncyClickable(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(22.dp))
                .background(Brush.horizontalGradient(listOf(Black.Cyan, Black.Purple)))
                .padding(horizontal = 24.dp, vertical = 11.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = text,
                color = Color(0xFF00131C),
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold
            )
        }
    }
}
