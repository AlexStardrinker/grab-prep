package com.grabprep.app.ui.theme

/** The look the user picked: the phone's setting (the default), or always light or dark. */
enum class ThemeMode {
    System, Light, Dark;

    fun isDark(systemDark: Boolean): Boolean = when (this) {
        System -> systemDark
        Light -> false
        Dark -> true
    }

    companion object {
        /** The mode saved under [name]; the phone's setting when nothing usable is saved. */
        fun fromName(name: String?): ThemeMode = entries.firstOrNull { it.name == name } ?: System
    }
}
