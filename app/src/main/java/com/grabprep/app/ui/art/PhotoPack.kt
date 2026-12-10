package com.grabprep.app.ui.art

import android.content.Context
import android.graphics.BitmapFactory
import android.util.LruCache
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.FileInputStream
import java.nio.ByteBuffer

/**
 * The generated food photos (tools/photos): one file in assets with every dish and ingredient picture,
 * plus a text index of "key, offset, length". Read in place, so nothing is copied to app storage.
 * A dish is found by its recipe title and a food by its canonical name; anything missing (or no pack
 * at all, as in previews) returns null and the drawn picture is used instead.
 */
object PhotoPack {
    private const val PACK = "photos.pack"
    private const val INDEX = "photos.idx"

    private class Entry(val offset: Long, val length: Int)

    @Volatile private var index: Map<String, Entry>? = null
    private val cache = object : LruCache<String, ImageBitmap>(24 * 1024 * 1024) {
        override fun sizeOf(key: String, value: ImageBitmap) = value.width * value.height * 4
    }
    private val missing = ImageBitmap(1, 1)

    /** The result of a lookup: still being read, no photo for it, or the photo. */
    sealed interface Result {
        data object Loading : Result
        data object None : Result
        class Photo(val image: ImageBitmap) : Result
    }

    fun dishKey(title: String) = "d:" + title.trim().lowercase()

    fun foodKey(name: String) = "f:" + name.trim().lowercase()

    /** What is already in memory for [key], without touching storage (safe on the main thread). */
    fun peek(key: String): Result {
        val hit = synchronized(cache) { cache.get(key) } ?: return Result.Loading
        return if (hit === missing) Result.None else Result.Photo(hit)
    }

    /** Reads [key] from the pack (call off the main thread). */
    fun load(context: Context, key: String): Result {
        val bitmap = index(context)[key]?.let { read(context, it) }
        synchronized(cache) { cache.put(key, bitmap ?: missing) }
        return if (bitmap == null) Result.None else Result.Photo(bitmap)
    }

    private fun index(context: Context): Map<String, Entry> = index ?: synchronized(this) {
        index ?: load(context).also { index = it }
    }

    private fun load(context: Context): Map<String, Entry> = try {
        val map = HashMap<String, Entry>(12_000)
        context.applicationContext.assets.open(INDEX).bufferedReader().useLines { lines ->
            lines.forEach { line ->
                val p = line.split('\t')
                if (p.size == 3) map[p[0]] = Entry(p[1].toLong(), p[2].toInt())
            }
        }
        map
    } catch (_: java.io.IOException) {
        emptyMap()
    }

    private fun read(context: Context, e: Entry): ImageBitmap? = try {
        context.applicationContext.assets.openFd(PACK).use { fd ->
            val buf = ByteBuffer.allocate(e.length)
            val channel = FileInputStream(fd.fileDescriptor).channel
            var position = fd.startOffset + e.offset
            while (buf.hasRemaining()) {
                val n = channel.read(buf, position)  // may return fewer bytes than asked: keep reading until full
                if (n < 0) return@use null
                position += n
            }
            BitmapFactory.decodeByteArray(buf.array(), 0, e.length)?.asImageBitmap()
        }
    } catch (_: java.io.IOException) {
        null
    }
}
