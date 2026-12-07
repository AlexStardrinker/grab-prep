package com.grabprep.app.ui.recipes

/** Remembers the last answer of a slow calculation, and works it out again only when [K] changes. */
internal class LastResult<K : Any, V : Any> {
    private var last: Pair<K, V>? = null

    @Synchronized
    fun get(key: K, compute: () -> V): V {
        last?.let { (k, v) -> if (k == key) return v }
        // Let go of the old answer first: a ranked recipe list is too big to keep two of.
        last = null
        return compute().also { last = key to it }
    }
}
