package com.filepocket.app

internal enum class ThemeMode(val storedValue: String, private val labelKey: String) {
    System("system", "시스템 설정"), Light("light", "라이트"), Dark("dark", "다크");
    val label get() = appText(labelKey)
    fun isDark(systemDark: Boolean): Boolean = when (this) { System -> systemDark; Light -> false; Dark -> true }
    companion object { fun parse(raw: String?): ThemeMode = entries.firstOrNull { it.storedValue == raw } ?: System }
}
