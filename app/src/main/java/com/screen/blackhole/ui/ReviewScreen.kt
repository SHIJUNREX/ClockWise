package com.screen.blackhole.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.screen.blackhole.data.AppSettings
import com.screen.blackhole.ui.components.BouncyClickable
import com.screen.blackhole.ui.components.GlassCard
import com.screen.blackhole.ui.theme.Black

@Composable
fun ReviewScreen(
    minutes: Int,
    onVerdict: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    // 防止连点导致重复写入
    var submitted by remember { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0x99000000))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.Center
    ) {
        GlassCard(
            modifier = Modifier
                .padding(horizontal = 28.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { /* 吃掉点击，避免穿透到背景 */ }
                )
        ) {
            Text(
                text = "复盘一下",
                color = Black.TextSub,
                fontSize = 13.sp,
                letterSpacing = 1.sp
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "刚才刷了 $minutes 分钟",
                color = Black.Text,
                fontSize = 26.sp,
                fontWeight = FontWeight.SemiBold
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "这段时间，值吗？",
                color = Black.TextSub,
                fontSize = 15.sp
            )
            Spacer(Modifier.height(22.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                VerdictButton("值得", Black.Green, Modifier.weight(1f)) {
                    if (!submitted) {
                        submitted = true
                        onVerdict(AppSettings.VERDICT_WORTH)
                    }
                }
                VerdictButton("还行", Black.TextSub, Modifier.weight(1f)) {
                    if (!submitted) {
                        submitted = true
                        onVerdict(AppSettings.VERDICT_OK)
                    }
                }
                VerdictButton("不值", Black.Red, Modifier.weight(1f)) {
                    if (!submitted) {
                        submitted = true
                        onVerdict(AppSettings.VERDICT_REGRET)
                    }
                }
            }
            Spacer(Modifier.height(14.dp))
            Text(
                text = "点一下就记下来，月底会给你一份「后悔率」报告",
                color = Black.TextDim,
                fontSize = 11.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun VerdictButton(
    label: String,
    color: Color,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    BouncyClickable(onClick = onClick, modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(color.copy(alpha = 0.16f))
                .padding(vertical = 14.dp),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = label,
                color = color,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}
