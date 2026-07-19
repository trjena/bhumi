package com.shieldteq.bhumi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.shieldteq.bhumi.ui.MainScreen
import com.shieldteq.bhumi.ui.theme.BhumiTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BhumiTheme {
                MainScreen()
            }
        }
    }
}
