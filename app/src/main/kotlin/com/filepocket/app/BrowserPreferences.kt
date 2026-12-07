package com.filepocket.app

internal data class PaneDisplaySettings(
    val sort: Int = 1,
    val ascending: Boolean = false,
    val viewMode: FileViewMode = FileViewMode.LIST,
)

/** Stable, validated disk representation; pane identity is independent of screen width. */
internal class BrowserPreferences(
    private val read: (String) -> String?,
    private val write: (Map<String, String>) -> Unit,
) {
    fun display(pane: String): PaneDisplaySettings {
        val defaults = PaneDisplaySettings()
        return PaneDisplaySettings(
            read("$pane.sort")?.toIntOrNull()?.takeIf { it in 0..2 } ?: defaults.sort,
            read("$pane.ascending")?.toBooleanStrictOrNull() ?: defaults.ascending,
            FileViewMode.entries.firstOrNull { it.name == read("$pane.view") } ?: defaults.viewMode,
        )
    }
    fun saveDisplay(pane: String, value: PaneDisplaySettings) {
        require(value.sort in 0..2)
        save(mapOf("$pane.sort" to value.sort.toString(), "$pane.ascending" to value.ascending.toString(), "$pane.view" to value.viewMode.name))
    }
    fun layout(): PaneLayout = PaneLayout.restore(listOf(
        read("pane.active")?.toIntOrNull() ?: 0,
        read("pane.collapsed")?.toIntOrNull() ?: -1,
    ))
    fun saveLayout(value: PaneLayout) = save(mapOf("pane.active" to value.active.toString(), "pane.collapsed" to (value.collapsed ?: -1).toString()))
    private fun save(values: Map<String, String>) {
        if (values.any { (key, value) -> read(key) != value }) write(values)
    }
}
