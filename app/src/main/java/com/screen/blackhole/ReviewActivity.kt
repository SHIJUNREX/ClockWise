package com.screen.blackhole

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.screen.blackhole.data.AppSettings
import com.screen.blackhole.ui.ReviewScreen
import com.screen.blackhole.ui.theme.BlackholeTheme

/**
 * 复盘弹窗：从通知点进来，一句话记录这次刷得值不值。
 * 使用透明主题，看起来像浮在桌面上的对话框。
 */
class ReviewActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val minutes = intent.getIntExtra(EXTRA_MINUTES, 0)
        if (minutes <= 0) {
            finish()
            return
        }
        setContent {
            BlackholeTheme {
                ReviewScreen(
                    minutes = minutes,
                    onVerdict = { verdict ->
                        AppSettings.addReview(this, minutes, verdict)
                        finish()
                    },
                    onDismiss = { finish() }
                )
            }
        }
    }

    companion object {
        const val EXTRA_MINUTES = "minutes"
        const val EXTRA_PKG = "pkg"
    }
}
