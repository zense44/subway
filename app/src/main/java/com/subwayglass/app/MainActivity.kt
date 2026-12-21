package com.subwayglass.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import com.subwayglass.app.ui.MainScreen
import com.subwayglass.app.ui.theme.SubwayGlassTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            SubwayGlassTheme {
                MainScreen()
            }
        }
    }
}
