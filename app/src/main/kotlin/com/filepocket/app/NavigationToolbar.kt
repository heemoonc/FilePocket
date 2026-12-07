package com.filepocket.app

import kotlin.math.floor

internal enum class NavigationCommand(val label: String) {
    BACK("뒤로"), FORWARD("앞으로"), UP("상위 폴더"), SEARCH("검색"), REFRESH("새로고침")
}

/** Reserve a full-size overflow button before admitting any optional navigation action. */
internal data class NavigationToolbar(val visible: List<NavigationCommand>, val overflow: List<NavigationCommand>) {
    companion object {
        const val BUTTON_DP = 48
        fun forWidth(widthDp: Float, inFolder: Boolean): NavigationToolbar {
            val all = NavigationCommand.entries.filter { inFolder || it != NavigationCommand.SEARCH }
            val slots = (floor(widthDp.coerceAtLeast(0f) / BUTTON_DP).toInt() - 1).coerceAtLeast(0)
            val priority = listOf(NavigationCommand.BACK, NavigationCommand.SEARCH, NavigationCommand.UP,
                NavigationCommand.REFRESH, NavigationCommand.FORWARD)
            val admitted = priority.filter { it in all }.take(slots).toSet()
            return NavigationToolbar(all.filter { it in admitted }, all.filterNot { it in admitted })
        }
    }
}
