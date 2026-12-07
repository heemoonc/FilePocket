package com.filepocket.app

/** Width is the actual pane content, after rail and pane gutters are removed. */
internal object FileGridLayout {
    const val GAP_DP = 4
    const val MIN_CELL_DP = 104 // Two 48dp controls and 4dp padding on each side.
    private const val TARGET_CELL_DP = 144

    fun columns(contentWidthDp: Float): Int {
        if (contentWidthDp < MIN_CELL_DP * 2 + GAP_DP) return 1
        return maxOf(2, ((contentWidthDp + GAP_DP) / (TARGET_CELL_DP + GAP_DP)).toInt())
    }
}
