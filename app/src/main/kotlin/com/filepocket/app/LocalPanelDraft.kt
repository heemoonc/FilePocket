package com.filepocket.app

import androidx.compose.runtime.mutableStateOf

/** Keep a pending name dialog with its document in the same pane across window recreation. */
internal class LocalPanelDraft {
    val dialog = mutableStateOf<String?>(null)
    val name = mutableStateOf("")
    val nameError = mutableStateOf(false)
    val contextDoc = mutableStateOf<Doc?>(null)
}
