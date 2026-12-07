package com.filepocket.app

import androidx.compose.runtime.mutableStateOf

/** Process-memory draft owned by the pane ViewModel, never a Bundle or persisted credential. */
internal class DavConnectionDraft {
    val protocol = mutableStateOf(NetworkProtocol.WEBDAV)
    val domain = mutableStateOf("")
    val hostKey = mutableStateOf("")
    fun options() = mapOf("domain" to domain.value.trim(), "hostKey" to hostKey.value)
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
        protocol.value = profile?.let { NetworkProtocol.of(it.url) } ?: NetworkProtocol.WEBDAV
        domain.value = profile?.options?.get("domain").orEmpty()
        hostKey.value = profile?.options?.get("hostKey").orEmpty()
        profileId.value = profile?.id
        connectionName.value = profile?.name.orEmpty()
        address.value = profile?.url.orEmpty()
        port.value = profile?.let { NetworkEndpoint.root(it.url).port.toString() }.orEmpty()
        username.value = profile?.username.orEmpty()
        password.value = profile?.password.orEmpty()
        saveConnection.value = true
        savePassword.value = profile?.password != null
        nameError.value = null; addressError.value = null; portError.value = null
        loadedRequest = request
    }
}
