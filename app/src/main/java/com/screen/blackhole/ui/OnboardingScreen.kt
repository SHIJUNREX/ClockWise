package com.screen.blackhole.ui

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.screen.blackhole.ui.components.AmbientGlow
import com.screen.blackhole.ui.components.BouncyClickable
import com.screen.blackhole.ui.components.GlassCard
import com.screen.blackhole.ui.theme.Black

@Composable
fun OnboardingScreen(onRequestPermission: () -> Unit) {
    val transition = rememberInfiniteTransition(label = "boot")
    val pulse by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.06f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black.Bg)
    ) {
        AmbientGlow()
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(horizontal = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
        val ringPurple = Black.Purple
        val ringCyan = Black.Cyan
        val dotColor = Black.Text
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(172.dp)
                .graphicsLayer {
                    scaleX = pulse
                    scaleY = pulse
                }
        ) {
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(ringPurple.copy(alpha = 0.30f), Color.Transparent),
                        radius = radius
                    ),
                    radius = radius
                )
                drawCircle(
                    color = ringCyan.copy(alpha = 0.9f),
                    radius = radius - 3.dp.toPx(),
                    style = Stroke(width = 2.dp.toPx())
                )
                drawCircle(
                    color = ringPurple.copy(alpha = 0.85f),
                    radius = radius * 0.62f,
                    style = Stroke(width = 1.5.dp.toPx())
                )
            }
            Box(
                Modifier
                    .size(24.dp)
                    .clip(CircleShape)
                    .background(dotColor)
            )
        }

        Spacer(Modifier.height(42.dp))

        Text(
            text = "ClockWise",
            color = Black.Text,
            fontSize = 36.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = (-0.5).sp
        )
        Spacer(Modifier.height(12.dp))
        Text(
            text = "它不拦你，只把被吃掉的时间摆给你看。",
            color = Black.TextSub,
            fontSize = 14.sp,
            lineHeight = 22.sp,
            textAlign = TextAlign.Center
        )

        Spacer(Modifier.height(34.dp))

        GlassCard(Modifier.fillMaxWidth()) {
            Text(
                text = "下一步会弹系统权限提示",
                color = Black.Text,
                fontSize = 13.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "安卓对「使用情况访问」这类权限会强制显示警告，所有同类应用都一样，系统自带的数字健康也一样。ClockWise 只在本机读取使用时长，不联网、不上传。",
                color = Black.TextSub,
                fontSize = 11.sp,
                lineHeight = 17.sp
            )
        }

        Spacer(Modifier.height(18.dp))

        BouncyClickable(onClick = onRequestPermission) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(Brush.horizontalGradient(listOf(Black.Cyan, Black.Purple)))
                    .padding(vertical = 16.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "开启使用情况访问",
                    color = Color(0xFF00131C),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "数据只保存在本机，不联网、不上传。",
            color = Black.TextDim,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
        }
    }
}
