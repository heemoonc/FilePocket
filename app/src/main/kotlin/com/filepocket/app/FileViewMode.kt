package com.filepocket.app

/** Each pane owns its view mode; advancing never changes sorting or selection. */
internal enum class FileViewMode(val label: String) {
    LIST("리스트"), GRID("큰 아이콘 · 썸네일"), DETAILS("자세히");

    fun next(): FileViewMode = entries[(ordinal + 1) % entries.size]
}
