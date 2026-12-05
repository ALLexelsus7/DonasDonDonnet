package com.example.donasdondonnet

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.donasdondonnet.core.sensors.AmbientLightObserver
import com.example.donasdondonnet.domain.model.ThemeMode
import com.example.donasdondonnet.domain.repository.PreferencesRepository
import com.example.donasdondonnet.ui.navigation.AppNavHost
import com.example.donasdondonnet.ui.theme.DonasDonDonnetTheme
import org.koin.android.ext.android.inject

class MainActivity : ComponentActivity() {

    private val preferencesRepository: PreferencesRepository by inject()
    private val ambientLightObserver: AmbientLightObserver by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val systemDark = isSystemInDarkTheme()
            val themeModeFlow = remember { preferencesRepository.observeThemeMode() }
            val ambientDarkFlow = remember(systemDark) {
                ambientLightObserver.observeIsDark(fallbackDark = systemDark)
            }

            val themeMode by themeModeFlow.collectAsStateWithLifecycle(initialValue = ThemeMode.AUTO_LUX)
            val isAmbientDark by ambientDarkFlow.collectAsStateWithLifecycle(initialValue = systemDark)

            val useDarkTheme = when (themeMode) {
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
                ThemeMode.AUTO_LUX -> isAmbientDark
            }

            LaunchedEffect(useDarkTheme) {
                val barStyle = if (useDarkTheme) {
                    SystemBarStyle.dark(Color.TRANSPARENT)
                } else {
                    SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
                }
                enableEdgeToEdge(
                    statusBarStyle = barStyle,
                    navigationBarStyle = barStyle,
                )
            }

            DonasDonDonnetTheme(darkTheme = useDarkTheme) {
                AppNavHost()
            }
        }
    }
}
