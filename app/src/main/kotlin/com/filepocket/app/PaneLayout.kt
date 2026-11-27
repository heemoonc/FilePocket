package com.filepocket.app

/** A restored pane becomes the destination of the next sidebar action. */
internal data class PaneLayout(val active: Int = 0, val collapsed: Int? = null) {
    init { require(active in 0..1 && (collapsed == null || collapsed in 0..1) && active != collapsed) }
    fun activate(index: Int): PaneLayout {
        require(index in 0..1)
        return if (index == collapsed) this else copy(active = index)
    }
    fun collapse(index: Int, busy: Boolean): PaneLayout {
        require(index in 0..1)
        if (collapsed != null || busy) return this
        return PaneLayout(active = 1 - index, collapsed = index)
    }
    fun restorePane(index: Int): PaneLayout {
        require(index in 0..1)
        return if (collapsed == index) PaneLayout(active = index) else this
    }
    fun saved() = listOf(active, collapsed ?: -1)
    companion object {
        fun restore(values: List<Int>): PaneLayout = runCatching {
            require(values.size == 2)
            val hidden = values[1]
            require(hidden in -1..1)
            PaneLayout(values[0], hidden.takeIf { it >= 0 })
        }.getOrDefault(PaneLayout())
    }
}
