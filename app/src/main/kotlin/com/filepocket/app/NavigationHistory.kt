package com.filepocket.app

/** Immutable, bounded history. A destination is committed only after it has loaded. */
@ConsistentCopyVisibility
internal data class NavigationHistory<T : Any> private constructor(
    private val locations: List<T>, private val index: Int
) {
    constructor(initial: T) : this(listOf(initial), 0)
    val current: T get() = locations[index]
    val previous: T? get() = locations.getOrNull(index - 1)
    val next: T? get() = locations.getOrNull(index + 1)
    fun replaceCurrent(value: T): NavigationHistory<T> =
        copy(locations = locations.toMutableList().also { it[index] = value })
    fun visit(value: T): NavigationHistory<T> {
        if (value == current) return this
        val updated = (locations.take(index + 1) + value).takeLast(100)
        return NavigationHistory(updated, updated.lastIndex)
    }
    fun back(): NavigationHistory<T> = if (previous == null) this else copy(index = index - 1)
    fun forward(): NavigationHistory<T> = if (next == null) this else copy(index = index + 1)
}
