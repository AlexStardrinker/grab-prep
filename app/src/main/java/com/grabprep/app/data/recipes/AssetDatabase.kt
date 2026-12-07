package com.grabprep.app.data.recipes

import android.content.Context
import android.content.pm.PackageManager
import android.database.sqlite.SQLiteDatabase
import android.os.Build
import java.io.File

/**
 * Opens a read-only SQLite database shipped in assets. SQLite can't read a file inside the APK,
 * so [asset] is copied to app storage the first time it's needed and again after each app update.
 * [prefs] names the preferences file that remembers which app version the copy came from.
 */
internal fun openAssetDatabase(context: Context, asset: String, prefs: String): SQLiteDatabase {
    val name = asset.replace('/', '-')
    val file = File(context.noBackupFilesDir, name)
    val store = context.getSharedPreferences(prefs, Context.MODE_PRIVATE)
    val installedAt = appUpdateTime(context)
    if (!file.exists() || store.getLong(KEY_COPIED_FOR, -1L) != installedAt) {
        val tmp = File(context.noBackupFilesDir, "$name.tmp")
        context.assets.open(asset).use { input -> tmp.outputStream().use { input.copyTo(it) } }
        if (!tmp.renameTo(file)) {
            file.delete()
            check(tmp.renameTo(file)) { "Could not install $asset" }
        }
        store.edit().putLong(KEY_COPIED_FOR, installedAt).apply()
    }
    return SQLiteDatabase.openDatabase(file.path, null, SQLiteDatabase.OPEN_READONLY)
}

private const val KEY_COPIED_FOR = "copied_for_update_time"

private fun appUpdateTime(context: Context): Long {
    val pm = context.packageManager
    val info = if (Build.VERSION.SDK_INT >= 33) {
        pm.getPackageInfo(context.packageName, PackageManager.PackageInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.getPackageInfo(context.packageName, 0)
    }
    return info.lastUpdateTime
}
