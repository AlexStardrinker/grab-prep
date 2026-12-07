package com.grabprep.app.ui.theme

import org.junit.Assert.assertEquals
import org.junit.Test

class ThemeModeTest {
    @Test
    fun systemFollowsThePhone() {
        assertEquals(true, ThemeMode.System.isDark(systemDark = true))
        assertEquals(false, ThemeMode.System.isDark(systemDark = false))
    }

    @Test
    fun lightAndDarkIgnoreThePhone() {
        assertEquals(false, ThemeMode.Light.isDark(systemDark = true))
        assertEquals(true, ThemeMode.Dark.isDark(systemDark = false))
    }

    @Test
    fun savedChoiceIsReadBackAndAnythingElseFollowsThePhone() {
        ThemeMode.entries.forEach { assertEquals(it, ThemeMode.fromName(it.name)) }
        assertEquals(ThemeMode.System, ThemeMode.fromName(null))
        assertEquals(ThemeMode.System, ThemeMode.fromName("Sepia"))
    }
}
