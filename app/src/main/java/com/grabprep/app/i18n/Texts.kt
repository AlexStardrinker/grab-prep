package com.grabprep.app.i18n

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext

/**
 * The app's words in the phone's language. Text-building functions take a [Texts] instead of a
 * Context so the JVM unit tests can check them against the strings.xml files directly.
 */
interface Texts {
    fun get(@StringRes id: Int, vararg args: Any): String
    fun plural(@PluralsRes id: Int, count: Int, vararg args: Any): String
}

class ResourceTexts(private val resources: Resources) : Texts {
    override fun get(id: Int, vararg args: Any): String =
        if (args.isEmpty()) resources.getString(id) else resources.getString(id, *args)

    override fun plural(id: Int, count: Int, vararg args: Any): String =
        resources.getQuantityString(id, count, *(if (args.isEmpty()) arrayOf<Any>(count) else args))
}

/** [Texts] for the current screen; follows a change of app language. */
@Composable
fun rememberTexts(): Texts {
    val context = LocalContext.current
    val configuration = LocalConfiguration.current
    return remember(context, configuration) { ResourceTexts(context.resources) }
}
