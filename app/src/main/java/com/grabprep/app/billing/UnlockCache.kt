package com.grabprep.app.billing

import android.content.Context
import androidx.core.content.edit

/** Remembers the unlock on the phone, so the app stays unlocked without a connection. */
class UnlockCache(context: Context) {
    private val prefs = context.getSharedPreferences("unlock", Context.MODE_PRIVATE)

    var unlocked: Boolean
        get() = prefs.getBoolean(KEY_UNLOCKED, false)
        set(value) = prefs.edit { putBoolean(KEY_UNLOCKED, value) }

    /** Debug builds only: a pretend unlock for trying the app without Google Play. */
    var testUnlocked: Boolean
        get() = prefs.getBoolean(KEY_TEST_UNLOCKED, false)
        set(value) = prefs.edit { putBoolean(KEY_TEST_UNLOCKED, value) }

    private companion object {
        const val KEY_UNLOCKED = "unlocked"
        const val KEY_TEST_UNLOCKED = "test_unlocked"
    }
}
