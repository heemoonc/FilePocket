package com.filepocket.app

import androidx.compose.runtime.*

/** A proposed drop cannot perform any work until that exact request is confirmed once. */
internal class DropConfirmation<T : Any> {
    var pending by mutableStateOf<T?>(null, referentialEqualityPolicy()); private set
    fun propose(request: T) { pending = request }
    fun dismiss(request: T) { if (pending === request) pending = null }
    fun confirm(request: T, allowed: () -> Boolean, execute: (T) -> Unit): Boolean {
        if (pending !== request || !allowed()) return false
        pending = null
        execute(request)
        return true
    }
}
