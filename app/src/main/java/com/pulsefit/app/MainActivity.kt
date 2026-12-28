package com.pulsefit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.SystemBarStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.ui.graphics.Color

val Lime = Color(0xFFB6FF3B)
private val Navy = Color(0xFF070B16)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val bars = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bars, bars)
        setContent {
            MaterialTheme(
                colorScheme = darkColorScheme(
                    primary = Lime, onPrimary = Navy, background = Navy, surface = Navy,
                    surfaceVariant = Color(0xFF141C31), surfaceContainerHighest = Color(0xFF141C31),
                    secondaryContainer = Color(0xFF2C3F17),
                )
            ) { App() }
        }
    }
}
