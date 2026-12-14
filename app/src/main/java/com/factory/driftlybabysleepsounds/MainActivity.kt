package com.factory.driftlybabysleepsounds

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.getValue
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.factory.driftlybabysleepsounds.audio.AudioEngine
import com.factory.driftlybabysleepsounds.data.local.AppThemeMode
import com.factory.driftlybabysleepsounds.ui.DriftlyApp
import com.factory.driftlybabysleepsounds.ui.settings.SettingsViewModel
import com.factory.driftlybabysleepsounds.ui.theme.DriftlyTheme
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val settingsViewModel: SettingsViewModel by viewModels()

    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        requestNotificationPermissionOnFirstPlayback()

        setContent {
            val themeMode by settingsViewModel.themeMode.collectAsStateWithLifecycle()
            val darkTheme = when (themeMode) {
                AppThemeMode.SYSTEM -> isSystemInDarkTheme()
                AppThemeMode.LIGHT -> false
                AppThemeMode.DARK -> true
            }
            DriftlyTheme(darkTheme = darkTheme) {
                DriftlyApp()
            }
        }
    }

    /**
     * Waits until a sound is playing (from any screen), then asks for POST_NOTIFICATIONS once so
     * the request comes with context: the playback notification with Stop and the timer.
     */
    private fun requestNotificationPermissionOnFirstPlayback() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return
        val preferences = (application as DriftlyApplication).themePreferences
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                val alreadyAsked = preferences.notificationPermissionAsked.first()
                if (alreadyAsked) return@repeatOnLifecycle
                AudioEngine.activeVolumes.first { it.isNotEmpty() }
                val granted = ContextCompat.checkSelfPermission(
                    this@MainActivity,
                    Manifest.permission.POST_NOTIFICATIONS
                ) == PackageManager.PERMISSION_GRANTED
                if (shouldRequestNotificationPermission(Build.VERSION.SDK_INT, granted, alreadyAsked)) {
                    preferences.markNotificationPermissionAsked()
                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
    }
}
