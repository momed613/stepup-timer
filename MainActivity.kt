package com.progressivetimer.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.lifecycle.viewmodel.compose.viewModel
import com.progressivetimer.app.ui.TimerApp
import com.progressivetimer.app.ui.theme.ProgressiveTimerTheme
import com.progressivetimer.app.viewmodel.TimerViewModel

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ProgressiveTimerTheme {
                val vm: TimerViewModel = viewModel()
                TimerApp(viewModel = vm)
            }
        }
    }
}
