package com.grabprep.app.data

import android.content.Context
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Whether the first-time tutorial has been finished or skipped, kept on the phone. */
class Tutorial(context: Context) {
    private val prefs = context.getSharedPreferences("tutorial", Context.MODE_PRIVATE)
    private val _seen = MutableStateFlow(prefs.getBoolean(KEY, false))
    val seen: StateFlow<Boolean> = _seen.asStateFlow()

    fun markSeen() {
        prefs.edit().putBoolean(KEY, true).apply()
        _seen.value = true
    }

    /** Plays the tutorial again (from Settings). Not saved: the app counts it as seen after it. */
    fun show() {
        _seen.value = false
    }

    private companion object {
        const val KEY = "seen"
    }
}
