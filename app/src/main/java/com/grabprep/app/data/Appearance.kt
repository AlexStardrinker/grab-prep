package com.grabprep.app.data

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import com.grabprep.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The light or dark choice, kept on the phone. */
class Appearance(private val context: Context) {
    private val prefs = context.getSharedPreferences("appearance", Context.MODE_PRIVATE)
    private val _mode = MutableStateFlow(ThemeMode.fromName(prefs.getString(KEY, null)))
    val mode: StateFlow<ThemeMode> = _mode.asStateFlow()

    fun set(mode: ThemeMode) {
        prefs.edit().putString(KEY, mode.name).apply()
        _mode.value = mode
        // Android 12+ can be told too, so the launch screen matches before the app has started.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            context.getSystemService(UiModeManager::class.java).setApplicationNightMode(
                when (mode) {
                    ThemeMode.System -> UiModeManager.MODE_NIGHT_AUTO
                    ThemeMode.Light -> UiModeManager.MODE_NIGHT_NO
                    ThemeMode.Dark -> UiModeManager.MODE_NIGHT_YES
                },
            )
        }
    }

    private companion object {
        const val KEY = "theme"
    }
}
