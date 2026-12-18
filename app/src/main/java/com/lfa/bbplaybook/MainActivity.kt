package com.lfa.bbplaybook

import android.content.Context
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color as AndroidColor
import android.hardware.Sensor
import android.hardware.SensorManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.lfa.bbplaybook.browser.PlayBookBrowserShellScreen
import com.lfa.bbplaybook.calculator.PlayBookCalculatorScreen
import com.lfa.bbplaybook.calendar.PlayBookCalendarScreen
import com.lfa.bbplaybook.clock.PlayBookClockScreen
import com.lfa.bbplaybook.contacts.PlayBookContactsScreen
import com.lfa.bbplaybook.designsystem.PlayBookAppId
import com.lfa.bbplaybook.designsystem.PlayBookColors
import com.lfa.bbplaybook.designsystem.PlayBookOrientationMode
import com.lfa.bbplaybook.designsystem.PlayBookTheme
import com.lfa.bbplaybook.files.PlayBookFileBrowserScreen
import com.lfa.bbplaybook.launcher.PlayBookShellHost
import com.lfa.bbplaybook.media.PlayBookMediaGalleryScreen
import com.lfa.bbplaybook.messages.PlayBookMessagesHubScreen
import com.lfa.bbplaybook.notes.PlayBookNotesMemosScreen

class MainActivity : ComponentActivity() {
    private var requestedApp by mutableStateOf<PlayBookAppId?>(null)
    private var requestedFolder by mutableStateOf<String?>(null)
    private var intentNonce by mutableIntStateOf(0)
    private var resumeNonce by mutableIntStateOf(0)
    private var hasAccelerometer by mutableStateOf(false)
    private var orientationMode by mutableStateOf(PlayBookOrientationMode.LANDSCAPE)

    private fun applyOrientationMode(mode: PlayBookOrientationMode) {
        orientationMode = mode
        getSharedPreferences("playbook_shell_prefs", Context.MODE_PRIVATE)
            .edit()
            .putString("orientation_mode", mode.name)
            .apply()
        requestedOrientation = when (mode) {
            PlayBookOrientationMode.AUTO_SENSOR -> ActivityInfo.SCREEN_ORIENTATION_FULL_SENSOR
            PlayBookOrientationMode.LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE
            PlayBookOrientationMode.PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            PlayBookOrientationMode.REVERSE_LANDSCAPE -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_LANDSCAPE
            PlayBookOrientationMode.REVERSE_PORTRAIT -> ActivityInfo.SCREEN_ORIENTATION_REVERSE_PORTRAIT
        }
    }

    private fun applyPlayBookImmersiveMode() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes = window.attributes.apply {
                layoutInDisplayCutoutMode =
                    WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            }
        }
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior =
            WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.systemBars())

        @Suppress("DEPRECATION")
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) {
            window.decorView.systemUiVisibility = (
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    or View.SYSTEM_UI_FLAG_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    or View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    or View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                )
        }
    }

    private fun handleNavigationIntent(intent: Intent?) {
        val openAppExtra = intent?.getStringExtra("open_app")
        val openFolderExtra = intent?.getStringExtra("open_folder")
        val openSettings = intent?.getBooleanExtra("open_settings", false) == true
        when {
            openSettings -> {
                requestedApp = null
                requestedFolder = "SETTINGS"
                intentNonce++
            }
            openAppExtra != null -> {
                requestedApp = runCatching { PlayBookAppId.valueOf(openAppExtra.uppercase()) }.getOrNull()
                requestedFolder = null
                intentNonce++
            }
            openFolderExtra != null -> {
                requestedApp = null
                requestedFolder = openFolderExtra.uppercase()
                intentNonce++
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0A0B0D")),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.parseColor("#0A0B0D"))
        )
        applyPlayBookImmersiveMode()
        val sensorManager = getSystemService(SensorManager::class.java)
        hasAccelerometer = sensorManager?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER) != null
        val savedModeName = getSharedPreferences("playbook_shell_prefs", Context.MODE_PRIVATE)
            .getString("orientation_mode", null)
        val initialMode = savedModeName
            ?.let { runCatching { PlayBookOrientationMode.valueOf(it) }.getOrNull() }
            ?.takeIf { it != PlayBookOrientationMode.AUTO_SENSOR || hasAccelerometer }
            ?: if (hasAccelerometer) PlayBookOrientationMode.AUTO_SENSOR else PlayBookOrientationMode.LANDSCAPE
        applyOrientationMode(initialMode)
        handleNavigationIntent(intent)

        setContent {
            PlayBookTheme {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(PlayBookColors.ObsidianBase)
                ) {
                    PlayBookShellHost(
                        initialApp = requestedApp,
                        initialFolder = requestedFolder,
                        intentNonce = intentNonce,
                        resumeNonce = resumeNonce,
                        hasAccelerometer = hasAccelerometer,
                        orientationMode = orientationMode,
                        onOrientationModeChange = { mode ->
                            applyOrientationMode(mode)
                        }
                    ) { appId, onMinimize ->
                        when (appId) {
                            PlayBookAppId.CALCULATOR -> PlayBookCalculatorScreen(onMinimize = onMinimize)
                            PlayBookAppId.CLOCK -> PlayBookClockScreen(onMinimize = onMinimize)
                            PlayBookAppId.CALENDAR -> PlayBookCalendarScreen(onMinimize = onMinimize)
                            PlayBookAppId.MESSAGES -> PlayBookMessagesHubScreen(onMinimize = onMinimize)
                            PlayBookAppId.CONTACTS -> PlayBookContactsScreen(onMinimize = onMinimize)
                            PlayBookAppId.NOTES -> PlayBookNotesMemosScreen(onMinimize = onMinimize)
                            PlayBookAppId.MEDIA -> PlayBookMediaGalleryScreen(onMinimize = onMinimize)
                            PlayBookAppId.FILES -> PlayBookFileBrowserScreen(onMinimize = onMinimize)
                            PlayBookAppId.BROWSER -> PlayBookBrowserShellScreen(onMinimize = onMinimize)
                        }
                    }
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        applyPlayBookImmersiveMode()
        resumeNonce++
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            applyPlayBookImmersiveMode()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyPlayBookImmersiveMode()
        val hasExplicitExtra = intent.hasExtra("open_app") ||
            intent.hasExtra("open_folder") ||
            intent.getBooleanExtra("open_settings", false)
        if (hasExplicitExtra) {
            handleNavigationIntent(intent)
        } else {
            // Returning via Home button / swipe-up gesture from an external Android app
            resumeNonce++
        }
    }
}
