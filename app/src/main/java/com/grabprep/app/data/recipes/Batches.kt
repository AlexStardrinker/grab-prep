package com.grabprep.app.data.recipes

/**
 * Reads items from [next] until it returns null, handing [emit] the ones read so far: after the
 * first [first], then after every [batch] more, and once more with complete = true at the end.
 */
internal fun <T : Any> readInBatches(
    first: Int,
    batch: Int,
    next: () -> T?,
    emit: (soFar: List<T>, complete: Boolean) -> Unit,
) {
    val all = ArrayList<T>()
    var due = first
    while (true) {
        val item = next() ?: break
        // Hand out only once there is more to come, so the last hand-out is the complete one.
        if (all.size == due) {
            emit(ArrayList(all), false)
            due += batch
        }
        all += item
    }
    emit(all, true)
}
