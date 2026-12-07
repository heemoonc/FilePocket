package com.filepocket.app

/** Each pane owns its view mode; advancing never changes sorting or selection. */
internal enum class FileViewMode(val label: String) {
    LIST("리스트"), GRID("큰 아이콘 · 썸네일"), DETAILS("자세히");

    /** Narrow windows show details as a list without overwriting the saved wide-window choice. */
    fun displayed(compactPhone: Boolean): FileViewMode = if (compactPhone && this == DETAILS) LIST else this

    fun next(compactPhone: Boolean = false): FileViewMode = if (compactPhone) {
        if (displayed(true) == LIST) GRID else LIST
    } else entries[(ordinal + 1) % entries.size]
}
