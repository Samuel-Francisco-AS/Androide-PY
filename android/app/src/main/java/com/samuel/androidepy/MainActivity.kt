package com.samuel.androidepy

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.samuel.androidepy.ui.AndroidePyTheme
import com.samuel.androidepy.ui.MainScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AndroidePyTheme {
                MainScreen(application as AndroidePyApplication)
            }
        }
    }
}
