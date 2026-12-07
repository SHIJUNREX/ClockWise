package com.screen.blackhole.ui

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import com.screen.blackhole.ui.theme.Black
import kotlinx.coroutines.delay
import kotlin.math.cos
import kotlin.math.sin

private val SoftEase = CubicBezierEasing(0.22f, 0.9f, 0.24f, 1f)

/**
 * 启动动画：指针快转 1.5 圈 → 整枚时钟 3D 翻面 → 放大回弹 → 淡出交给主界面。
 */
@Composable
fun LaunchScreen(onFinish: () -> Unit) {
    var started by remember { mutableStateOf(false) }
    var exiting by remember { mutableStateOf(false) }

    val handAngle by animateFloatAsState(
        targetValue = if (started) 540f else 0f,
        animationSpec = tween(durationMillis = 900, easing = SoftEase),
        label = "handAngle"
    )
    val flip by animateFloatAsState(
        targetValue = if (started) 360f else 0f,
        animationSpec = tween(durationMillis = 850, delayMillis = 400, easing = FastOutSlowInEasing),
        label = "flip"
    )
    val scale by animateFloatAsState(
        targetValue = if (started) 1f else 0.5f,
        animationSpec = spring(dampingRatio = 0.42f, stiffness = Spring.StiffnessLow),
        label = "scale"
    )
    val alpha by animateFloatAsState(
        targetValue = if (started) 1f else 0f,
        animationSpec = tween(durationMillis = 260),
        label = "alpha"
    )
    val exitAlpha by animateFloatAsState(
        targetValue = if (exiting) 0f else 1f,
        animationSpec = tween(durationMillis = 220),
        label = "exitAlpha"
    )
    val exitScale by animateFloatAsState(
        targetValue = if (exiting) 1.18f else 1f,
        animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing),
        label = "exitScale"
    )

    LaunchedEffect(Unit) {
        started = true
        delay(1280L)
        exiting = true
        delay(220L)
        onFinish()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Black.Bg),
        contentAlignment = Alignment.Center
    ) {
        // 背后的光晕，随缩放一起呼吸
        Box(
            modifier = Modifier
                .size(240.dp)
                .graphicsLayer {
                    this.alpha = 0.22f * alpha * exitAlpha
                    scaleX = scale
                    scaleY = scale
                }
                .clip(CircleShape)
                .background(
                    Brush.radialGradient(
                        listOf(Color(0xFF9B8AF0), Color(0x009B8AF0))
                    )
                )
        )

        Box(
            modifier = Modifier
                .size(180.dp)
                .graphicsLayer {
                    this.alpha = alpha * exitAlpha
                    scaleX = scale * exitScale
                    scaleY = scale * exitScale
                    rotationY = flip
                    cameraDistance = 22f * density
                }
        ) {
            Box(
                Modifier
                    .fillMaxSize()
                    .clip(CircleShape)
                    .background(
                        Brush.linearGradient(
                            listOf(Color(0xFFB49BF2), Color(0xFF9B8AF0), Color(0xFF6EC6E8))
                        )
                    )
            )
            Canvas(Modifier.fillMaxSize()) {
                val radius = size.minDimension / 2f
                val center = Offset(size.width / 2f, size.height / 2f)

                drawCircle(
                    color = Color.White,
                    radius = radius * 0.74f,
                    center = center,
                    style = Stroke(width = radius * 0.11f)
                )

                val rad = Math.toRadians(handAngle.toDouble() - 90.0)
                val handLength = radius * 0.46f
                drawLine(
                    color = Color.White,
                    start = center,
                    end = Offset(
                        center.x + handLength * cos(rad).toFloat(),
                        center.y + handLength * sin(rad).toFloat()
                    ),
                    strokeWidth = radius * 0.12f,
                    cap = StrokeCap.Round
                )

                drawCircle(color = Color.White, radius = radius * 0.10f, center = center)
            }
        }
    }
}
