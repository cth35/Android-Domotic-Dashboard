package com.domoboard.app

import android.os.Build
import android.os.Bundle
import android.content.res.Configuration
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.LocalActivityResultRegistryOwner
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.CreationExtras
import com.domoboard.app.ui.dashboard.DashboardScreen
import com.domoboard.app.ui.dashboard.DashboardViewModel
import com.domoboard.app.ui.dashboard.NightModeEffect
import com.domoboard.app.ui.theme.DomoBoardTheme
import java.util.Locale

class MainActivity : ComponentActivity() {

    private val viewModel: DashboardViewModel by viewModels {
        object : ViewModelProvider.Factory {
            @Suppress("UNCHECKED_CAST")
            override fun <T : ViewModel> create(modelClass: Class<T>, extras: CreationExtras): T {
                val repository = (application as DomoBoardApp).configRepository
                return DashboardViewModel(repository) as T
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Full screen mode (Immersive Mode)
        hideSystemUI()

        // "Always on" requirement: wall screen type usage.
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        // Turning back on over the locked screen (used by
        // ScreenPowerController.performScreenOn after a planned
        // actual shutdown). The XML attributes showWhenLocked/turnScreenOn
        // from the manifest only apply from API 27 onwards: these window
        // flags also cover older versions (minSdk 23),
        // at the cost of a deprecated but still functional API.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1) {
            @Suppress("DEPRECATION")
            window.addFlags(
                WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED or
                    WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON or
                    WindowManager.LayoutParams.FLAG_DISMISS_KEYGUARD
            )
        }

        viewModel.load()

        setContent {
            val config by viewModel.config.collectAsState()
            val localizedContext = remember(config.settings.language) {
                val locale = Locale.forLanguageTag(config.settings.language)
                Locale.setDefault(locale)
                val localizedConfiguration = Configuration(resources.configuration).apply {
                    setLocale(locale)
                }
                @Suppress("DEPRECATION")
                resources.updateConfiguration(localizedConfiguration, resources.displayMetrics)
                @Suppress("DEPRECATION")
                applicationContext.resources.updateConfiguration(localizedConfiguration, applicationContext.resources.displayMetrics)
                createConfigurationContext(localizedConfiguration)
            }
            CompositionLocalProvider(
                LocalContext provides localizedContext,
                LocalConfiguration provides localizedContext.resources.configuration,
                LocalActivityResultRegistryOwner provides this@MainActivity
            ) {
                DomoBoardTheme {
                    NightModeEffect(settings = config.settings)
                    DashboardScreen(viewModel = viewModel)
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            hideSystemUI()
        }
    }

    private fun hideSystemUI() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
    }
}
