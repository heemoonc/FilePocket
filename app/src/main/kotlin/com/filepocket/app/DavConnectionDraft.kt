package com.filepocket.app

import androidx.compose.runtime.mutableStateOf

/** Process-memory draft owned by the pane ViewModel, never a Bundle or persisted credential. */
internal class DavConnectionDraft {
    val profileId = mutableStateOf<String?>(null)
    val connectionName = mutableStateOf("")
    val address = mutableStateOf("")
    val port = mutableStateOf("")
    val username = mutableStateOf("")
    val password = mutableStateOf("")
    val saveConnection = mutableStateOf(true)
    val savePassword = mutableStateOf(false)
    val nameError = mutableStateOf<String?>(null)
    val addressError = mutableStateOf<String?>(null)
    val portError = mutableStateOf<String?>(null)
    private var loadedRequest: Int? = null

    /** A newly composed screen must not reload the same profile over unsaved edits. */
    fun load(request: Int, profile: DavProfile?) {
        if (loadedRequest == request) return
        profileId.value = profile?.id
        connectionName.value = profile?.name.orEmpty()
        address.value = profile?.url.orEmpty()
        port.value = profile?.let { DavAddress.root(it.url).port.toString() }.orEmpty()
        username.value = profile?.username.orEmpty()
        password.value = profile?.password.orEmpty()
        saveConnection.value = true
        savePassword.value = profile?.password != null
        nameError.value = null; addressError.value = null; portError.value = null
        loadedRequest = request
    }
}
