package com.komugi.workout

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import com.komugi.workout.ui.AppRoot
import com.komugi.workout.ui.theme.KomugiTheme
import com.komugi.workout.ui.theme.LedgerInk
import com.komugi.workout.ui.theme.ThemeMode
import com.komugi.workout.ui.theme.appColorScheme

class MainActivity : ComponentActivity() {

    /** Android 13+ 通知權限：組間休息倒數要在狀態列顯示進度需要它。 */
    private val notificationPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as KomugiApp
        val themeManager = app.themeManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }

        setContent {
            val theme by themeManager.theme.collectAsState()
            val mode by themeManager.mode.collectAsState()
            val accent by themeManager.accent.collectAsState()

            val darkTheme = when (mode) {
                ThemeMode.SYSTEM -> isSystemInDarkTheme()
                ThemeMode.LIGHT -> false
                ThemeMode.DARK -> true
            }

            SideEffect {
                // 課程帳本風格：狀態列配合 Ink header，系統導覽列配合 card 色底欄。
                val scheme = appColorScheme(theme, darkTheme, accent)
                window.statusBarColor = LedgerInk.toArgb()
                window.navigationBarColor = scheme.surface.toArgb()
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = false
                controller.isAppearanceLightNavigationBars = !darkTheme
            }

            KomugiTheme(appTheme = theme, darkTheme = darkTheme, accentColor = accent) {
                AppRoot(
                    repository = app.repository,
                    themeManager = themeManager
                )
            }
        }
    }
}
