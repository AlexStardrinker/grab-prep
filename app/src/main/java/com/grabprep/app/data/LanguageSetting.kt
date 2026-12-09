package com.grabprep.app.data

import android.content.Context
import android.content.res.Configuration
import android.os.LocaleList
import java.util.Locale

/** The app language the user picked, kept on the phone. Nothing saved means "Phone language". */
object LanguageSetting {
    /** The languages on offer, as language tags. Each is shown under its own name. */
    val TAGS = listOf("en", "pt-BR", "es", "de", "fr", "it", "ja")

    private const val PREFS = "language"
    private const val KEY = "tag"

    /** The saved tag, or null to follow the phone. */
    fun saved(context: Context): String? =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)?.takeIf { it in TAGS }

    fun save(context: Context, tag: String?) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (tag == null) remove(KEY) else putString(KEY, tag)
        }.apply()
    }

    /** [base] with the chosen language applied; [base] itself when following the phone. */
    fun wrap(base: Context): Context {
        val tag = saved(base) ?: return base
        val locale = Locale.forLanguageTag(tag)
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocales(LocaleList(locale))
        return base.createConfigurationContext(config)
    }

    /** The language's own name, e.g. "Deutsch". */
    fun nativeName(tag: String): String {
        val locale = Locale.forLanguageTag(tag)
        return locale.getDisplayName(locale).replaceFirstChar { it.titlecase(locale) }
    }
}
