package com.example

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.example.ui.LocaleHelper
import com.example.ui.MainWorkstationScreen
import com.example.ui.TradingViewModel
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
        // Sync ViewModel language with stored preference so AI text matches UI
        tradingViewModel.setPreferPersian(LocaleHelper.isPersian(this))
        setContent {
            AurumTheme {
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
