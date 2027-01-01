package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.example.ui.LocaleHelper
import com.example.ui.MainWorkstationScreen
import com.example.ui.TradingViewModel
import com.example.ui.components.SplashWelcomeScreen
import com.example.ui.theme.AurumTheme

class MainActivity : ComponentActivity() {
    private val tradingViewModel: TradingViewModel by viewModels()

    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(LocaleHelper.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        )
        tradingViewModel.setPreferPersian(LocaleHelper.isPersian(this))
        setContent {
            AurumTheme {
                var showSplash by remember { mutableStateOf(true) }
                if (showSplash) {
                    SplashWelcomeScreen(
                        preferPersian = LocaleHelper.isPersian(this),
                        onEnter = { showSplash = false }
                    )
                } else {
                    MainWorkstationScreen(
                        viewModel = tradingViewModel,
                        onToggleLanguage = {
                            LocaleHelper.toggle(this)
                        }
                    )
                }
            }
        }
    }
}
