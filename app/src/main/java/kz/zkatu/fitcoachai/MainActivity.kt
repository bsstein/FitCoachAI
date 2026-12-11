package kz.zkatu.fitcoachai

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import kz.zkatu.fitcoachai.ui.theme.FitCoachAITheme
import kz.zkatu.fitcoachai.ui.FitCoachApp
import kz.zkatu.fitcoachai.ui.components.AppWallpaperBackground

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            FitCoachAITheme {
                AppWallpaperBackground { FitCoachApp(modifier = Modifier.fillMaxSize()) }
            }
        }
    }
}
