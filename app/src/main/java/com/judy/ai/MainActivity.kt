package com.judy.ai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import com.judy.ai.ui.Interactor
import com.judy.ai.ui.JudyRoot
import com.judy.ai.ui.theme.JudyTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as JudyApp
        setContent {
            JudyTheme {
                val scope = rememberCoroutineScope()
                val interactor = remember { Interactor(app, scope) }
                JudyRoot(app, interactor)
            }
        }
    }

    override fun onStart() { super.onStart(); AssistantState.appInForeground = true }
    override fun onStop() { super.onStop(); AssistantState.appInForeground = false }
}
