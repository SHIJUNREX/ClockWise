package com.screen.blackhole.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.screen.blackhole.data.NightStat
import com.screen.blackhole.data.ReviewStats
import com.screen.blackhole.data.SessionEntry
import com.screen.blackhole.data.UsageReport
import com.screen.blackhole.ui.components.AmbientGlow
import com.screen.blackhole.ui.components.AppRow
import com.screen.blackhole.ui.components.BouncyClickable
import com.screen.blackhole.ui.components.GlassCard
import com.screen.blackhole.ui.components.HourBars
import com.screen.blackhole.ui.components.ProgressRing
import com.screen.blackhole.ui.components.SectionTitle
import com.screen.blackhole.ui.components.ThinBar
import com.screen.blackhole.ui.components.WeekBars
import com.screen.blackhole.ui.components.clockText
import com.screen.blackhole.ui.components.minutesCompact
import com.screen.blackhole.ui.components.roast
import com.screen.blackhole.ui.theme.Black
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    report: UsageReport?,
    nightStat: NightStat?,
    reviewStats: ReviewStats?,
    sessions: List<SessionEntry>,
    streak: Int,
    refreshing: Boolean,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black.Bg)
    ) {
        AmbientGlow()
        PullToRefreshBox(
            isRefreshing = refreshing,
            onRefresh = onRefresh,
            modifier = Modifier.fillMaxSize()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 18.dp)
            ) {
        Spacer(Modifier.height(8.dp))
        Header(refreshing = refreshing, onOpenSettings = onOpenSettings, onRefresh = onRefresh)
        Spacer(Modifier.height(18.dp))
        HeroCard(report)
        Spacer(Modifier.height(14.dp))
        HourCard(report)
        Spacer(Modifier.height(14.dp))
        AppsCard(report)
        Spacer(Modifier.height(14.dp))
        WeekCard(report)
        Spacer(Modifier.height(14.dp))
        BillCard(report)
        Spacer(Modifier.height(14.dp))
        NightCard(nightStat)
        Spacer(Modifier.height(14.dp))
        ReviewCard(reviewStats)
        Spacer(Modifier.height(14.dp))
        InsightCard(sessions, streak)
        Spacer(Modifier.height(14.dp))
        RoastCard(report)
        Spacer(Modifier.height(30.dp))
            }
        }
    }
}

@Composable
private fun Header(
    refreshing: Boolean,
    onOpenSettings: () -> Unit,
    onRefresh: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                text = "今天",
                color = Black.TextSub,
                fontSize = 12.sp,
                letterSpacing = 1.2.sp
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = todayText(),
                color = Black.Text,
                fontSize = 25.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        RefreshButton(refreshing = refreshing, onClick = onRefresh)
        Spacer(Modifier.width(10.dp))
        BouncyClickable(onClick = onOpenSettings) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Black.Card.copy(alpha = 0.72f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Settings,
                    contentDescription = "设置",
                    tint = Black.TextSub,
                    modifier = Modifier.size(19.dp)
                )
            }
        }
    }
}

@Composable
private fun RefreshButton(refreshing: Boolean, onClick: () -> Unit) {
    val rotation = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    BouncyClickable(
        onClick = {
            onClick()
            scope.launch {
                rotation.snapTo(0f)
                rotation.animateTo(360f, animationSpec = tween(650, easing = LinearEasing))
                rotation.snapTo(0f)
            }
        }
    ) {
        Box(
            modifier = Modifier
                .size(42.dp)
                .clip(CircleShape)
                .background(Black.Card),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.Filled.Refresh,
                contentDescription = "刷新",
                tint = if (refreshing) Black.Cyan else Black.TextSub,
                modifier = Modifier
                    .size(19.dp)
                    .rotate(rotation.value)
            )
        }
    }
}

@Composable
private fun HeroCard(report: UsageReport?) {
    val total = report?.totalMillis ?: 0L
    val ent = report?.entertainmentMillis ?: 0L
    val limitMin = report?.limitMinutes ?: 60
    val limitMs = limitMin * 60_000L
    val progress = if (limitMs <= 0L) 0f else ent.toFloat() / limitMs.toFloat()
    val over = ent >= limitMs
    val leftMin = ((limitMs - ent) / 60_000L).toInt().coerceAtLeast(0)
    val overMin = ((ent - limitMs) / 60_000L).toInt().coerceAtLeast(0)

    GlassCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(
                    text = "屏幕使用",
                    color = Black.TextSub,
                    fontSize = 13.sp,
                    letterSpacing = 0.6.sp
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = clockText(total),
                    color = Black.Text,
                    fontSize = 58.sp,
                    fontWeight = FontWeight.Light,
                    letterSpacing = (-2).sp
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "短视频 ${minutesCompact(ent)} · ${((report?.entertainmentPercent() ?: 0f) * 100).toInt()}%",
                    color = when {
                        ent >= limitMs -> Black.Red
                        ent >= 30 * 60_000L -> Black.Orange
                        ent > 0L -> Black.Text
                        else -> Black.TextSub
                    },
                    fontSize = 13.sp
                )
            }
            Spacer(Modifier.width(12.dp))
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(98.dp)
            ) {
                ProgressRing(
                    progress = progress,
                    modifier = Modifier.fillMaxSize(),
                    strokeWidth = 11.dp,
                    track = Black.CardHi,
                    startColor = if (over) Black.Red else Black.Cyan,
                    endColor = if (over) Black.Orange else Black.Purple
                )
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (over) "$overMin" else "$leftMin",
                        color = if (over) Black.Red else Black.Text,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = if (over) "分钟超了" else "分钟剩余",
                        color = Black.TextDim,
                        fontSize = 10.sp
                    )
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        DiffRow(report)
    }
}

@Composable
private fun DiffRow(report: UsageReport?) {
    if (report == null) return
    val diff = report.totalMillis - report.yesterdayMillis
    val text: String
    val color: androidx.compose.ui.graphics.Color
    when {
        report.yesterdayMillis <= 0L -> {
            text = "昨天没有记录，从今天开始算账"
            color = Black.TextSub
        }
        diff > 0L -> {
            text = "比昨天多 ${minutesCompact(diff)}"
            color = Black.Orange
        }
        diff < 0L -> {
            text = "比昨天少 ${minutesCompact(-diff)}"
            color = Black.Green
        }
        else -> {
            text = "和昨天持平"
            color = Black.TextSub
        }
    }
    Text(text = text, color = color, fontSize = 12.sp)
}

@Composable
private fun HourCard(report: UsageReport?) {
    val minutes = report?.hourlyMinutes ?: IntArray(24)
    GlassCard(Modifier.fillMaxWidth()) {
        SectionTitle("今天的时间分布", "0 点 → 24 点")
        Spacer(Modifier.height(14.dp))
        HourBars(minutes)
    }
}

@Composable
private fun AppsCard(report: UsageReport?) {
    val apps = report?.apps.orEmpty()
    val totalCount = report?.totalAppCount ?: 0
    GlassCard(Modifier.fillMaxWidth()) {
        SectionTitle("谁吃掉了时间", if (totalCount > 0) "$totalCount 个应用" else null)
        Spacer(Modifier.height(6.dp))
        if (apps.isEmpty()) {
            Text(
                text = "还没有数据",
                color = Black.TextDim,
                fontSize = 13.sp
            )
        } else {
            val maxMillis = apps.maxOfOrNull { it.millis } ?: 1L
            val limitMs = (report?.limitMinutes ?: 60).toLong() * 60_000L
            apps.forEach { app ->
                val tone = when {
                    app.millis >= limitMs -> Black.Red
                    app.millis >= 30 * 60_000L -> Black.Orange
                    else -> Black.Cyan
                }
                AppRow(
                    label = app.label,
                    pkg = app.packageName,
                    millis = app.millis,
                    maxMillis = maxMillis,
                    tone = tone
                )
            }
            if (totalCount > apps.size) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = "仅显示前 ${apps.size} 个",
                    color = Black.TextDim,
                    fontSize = 11.sp
                )
            }
        }
    }
}

@Composable
private fun WeekCard(report: UsageReport?) {
    val last7 = report?.last7.orEmpty()
    val avg = if (last7.isEmpty()) 0L else last7.sumOf { it.millis } / last7.size
    GlassCard(Modifier.fillMaxWidth()) {
        SectionTitle(
            "近 7 天",
            if (last7.isEmpty()) null else "今天 ${minutesCompact(last7.last().millis)}"
        )
        Spacer(Modifier.height(16.dp))
        WeekBars(last7.map { it.label to it.millis })
        if (last7.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            Text(
                text = "日均 ${minutesCompact(avg)}",
                color = Black.TextDim,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun BillCard(report: UsageReport?) {
    val minutes = ((report?.entertainmentMillis ?: 0L) / 60_000L).toInt()
    GlassCard(Modifier.fillMaxWidth()) {
        SectionTitle("今天的账单", if (minutes > 0) "$minutes 分钟" else null)
        Spacer(Modifier.height(14.dp))
        if (minutes <= 0) {
            Text(
                text = "今天还没在娱乐上花时间，账单是空的。",
                color = Black.TextSub,
                fontSize = 13.sp
            )
        } else {
            val lessons = minutes / 45f
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                BillItem(String.format(Locale.US, "%.1f", lessons), "节课")
                BillItem("$minutes", "个单词")
                BillItem("${minutes / 3}", "元")
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "这 $minutes 分钟，够上 ${String.format(Locale.US, "%.1f", lessons)} 节高数课，或者背 $minutes 个单词。",
                color = Black.TextDim,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
        }
    }
}

@Composable
private fun BillItem(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = value,
            color = Black.Text,
            fontSize = 30.sp,
            fontWeight = FontWeight.Light
        )
        Text(text = label, color = Black.TextSub, fontSize = 12.sp)
    }
}

@Composable
private fun NightCard(night: NightStat?) {
    val days = night?.days ?: 0
    val minutes = night?.totalMinutes ?: 0
    GlassCard(Modifier.fillMaxWidth()) {
        SectionTitle("熬夜债", "近 30 天 · 0–6 点")
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.Bottom) {
            Text(
                text = "$days",
                color = if (days > 0) Black.Purple else Black.Text,
                fontSize = 44.sp,
                fontWeight = FontWeight.Light
            )
            Spacer(Modifier.width(6.dp))
            Text(
                text = "天",
                color = Black.TextSub,
                fontSize = 14.sp,
                modifier = Modifier.padding(bottom = 9.dp)
            )
            Spacer(Modifier.weight(1f))
            Text(
                text = "欠身体 ${minutes / 60} 小时 ${minutes % 60} 分",
                color = Black.TextSub,
                fontSize = 12.sp,
                modifier = Modifier.padding(bottom = 9.dp)
            )
        }
        if (days == 0) {
            Spacer(Modifier.height(4.dp))
            Text(
                text = "这 30 天没有熬夜记录，保持住。",
                color = Black.Green,
                fontSize = 12.sp
            )
        }
    }
}

@Composable
private fun ReviewCard(stats: ReviewStats?) {
    val count = stats?.count ?: 0
    val ratio = stats?.regretRatio() ?: 0f
    val totalMin = stats?.totalMinutes ?: 0
    val tone = if (ratio >= 0.5f) Black.Red else Black.Green
    GlassCard(Modifier.fillMaxWidth()) {
        SectionTitle("复盘", if (count > 0) "$count 次" else null)
        Spacer(Modifier.height(10.dp))
        if (count == 0) {
            Text(
                text = "刷完短视频时，点通知里的「复盘」记一下值不值，这里会算出你的后悔率。",
                color = Black.TextSub,
                fontSize = 13.sp,
                lineHeight = 20.sp
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "${(ratio * 100).toInt()}%",
                    color = tone,
                    fontSize = 40.sp,
                    fontWeight = FontWeight.Light
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "觉得不值得",
                    color = Black.TextSub,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(Modifier.height(12.dp))
            ThinBar(progress = ratio, color = tone)
            Spacer(Modifier.height(8.dp))
            Text(
                text = "累计复盘 $totalMin 分钟",
                color = Black.TextDim,
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun InsightCard(sessions: List<SessionEntry>, streak: Int) {
    val opens = sessions.size
    val shortOpens = sessions.count { it.millis < 2 * 60_000L }
    val avgMillis = if (opens > 0) sessions.sumOf { it.millis } / opens else 0L
    // 短会话占比高就算手痒，不再要求至少 3 次
    val mostlyShort = shortOpens >= 1 && shortOpens * 10 >= opens * 6

    GlassCard(Modifier.fillMaxWidth()) {
        SectionTitle("手痒指数", if (streak > 0) "连续 $streak 天达标" else null)
        Spacer(Modifier.height(12.dp))
        if (opens == 0) {
            Text(
                text = "今天还没打开过娱乐应用。",
                color = Black.TextSub,
                fontSize = 13.sp
            )
        } else {
            Row(verticalAlignment = Alignment.Bottom) {
                Text(
                    text = "$shortOpens",
                    color = if (mostlyShort) Black.Orange else Black.Text,
                    fontSize = 44.sp,
                    fontWeight = FontWeight.Light
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "次随手点开",
                    color = Black.TextSub,
                    fontSize = 13.sp,
                    modifier = Modifier.padding(bottom = 8.dp)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = "共打开 $opens 次 · 平均每次 ${formatSession(avgMillis)}",
                color = Black.TextDim,
                fontSize = 11.sp
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = if (mostlyShort) "大部分是习惯性检查，不是真的想看" else "打开都有目的，挺好",
                color = if (mostlyShort) Black.Orange else Black.Green,
                fontSize = 11.sp
            )
        }
    }
}

private fun formatSession(millis: Long): String {
    val sec = (millis / 1000L).toInt().coerceAtLeast(0)
    return if (sec >= 60) "${sec / 60} 分 ${sec % 60} 秒" else "$sec 秒"
}

@Composable
private fun RoastCard(report: UsageReport?) {
    val entMin = ((report?.entertainmentMillis ?: 0L) / 60_000L).toInt()
    val totalMin = ((report?.totalMillis ?: 0L) / 60_000L).toInt()
    val limit = report?.limitMinutes ?: 60
    GlassCard(Modifier.fillMaxWidth()) {
        Text(
            text = roast(entMin, limit, totalMin),
            color = Black.TextSub,
            fontSize = 14.sp,
            lineHeight = 22.sp
        )
    }
}

private fun todayText(): String {
    return try {
        SimpleDateFormat("M月d日 EEEE", Locale.CHINA).format(Date())
    } catch (t: Throwable) {
        ""
    }
}
