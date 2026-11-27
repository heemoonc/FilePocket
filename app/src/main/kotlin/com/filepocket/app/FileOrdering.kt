package com.filepocket.app

/** Directory precedence is independent of direction; names break equal-value ties. */
internal fun <T> fileComparator(
    criterion: Int, ascending: Boolean,
    directory: (T) -> Boolean, name: (T) -> String,
    size: (T) -> Long, modified: (T) -> Long,
): Comparator<T> = Comparator { a, b ->
    val folders = directory(b).compareTo(directory(a))
    if (folders != 0) folders else {
        fun compare(x: T, y: T): Int {
            val primary = when (criterion) {
                1 -> modified(x).compareTo(modified(y))
                2 -> size(x).compareTo(size(y))
                else -> name(x).compareTo(name(y), ignoreCase = true)
            }
            return if (primary != 0) primary else name(x).compareTo(name(y), ignoreCase = true)
        }
        if (ascending) compare(a, b) else compare(b, a)
    }
}
