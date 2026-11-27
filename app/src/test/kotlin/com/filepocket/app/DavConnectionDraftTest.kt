package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class DavConnectionDraftTest {
    private val profile = DavProfile("test-id", "Test server", "https://files.example:8443/dav/", "test-user", "test-only-password")

    @Test fun recomposingSameRequestKeepsAllUnsavedEdits() {
        val draft = DavConnectionDraft()
        draft.load(1, profile)
        draft.connectionName.value = "Unsaved name"
        draft.address.value = "https://other.example/new/"
        draft.port.value = "9443"
        draft.username.value = "unsaved-user"
        draft.password.value = "unsaved-test-secret"
        draft.saveConnection.value = false; draft.savePassword.value = false
        draft.portError.value = "Keep validation feedback"
        draft.load(1, profile)
        assertEquals("Unsaved name", draft.connectionName.value)
        assertEquals("https://other.example/new/", draft.address.value)
        assertEquals("9443", draft.port.value)
        assertEquals("unsaved-user", draft.username.value)
        assertEquals("unsaved-test-secret", draft.password.value)
        assertFalse(draft.saveConnection.value); assertFalse(draft.savePassword.value)
        assertEquals("Keep validation feedback", draft.portError.value)
    }

    @Test fun explicitNewRequestReloadsProfileAndClearsErrors() {
        val draft = DavConnectionDraft()
        draft.load(1, profile)
        draft.connectionName.value = "Unsaved"; draft.nameError.value = "Error"
        draft.load(2, profile)
        assertEquals(profile.name, draft.connectionName.value)
        assertEquals("8443", draft.port.value)
        assertTrue(draft.saveConnection.value); assertTrue(draft.savePassword.value)
        assertNull(draft.nameError.value)
    }

    @Test fun newConnectionClearsPreviousCredentials() {
        val draft = DavConnectionDraft()
        draft.load(1, profile); draft.load(2, null)
        assertNull(draft.profileId.value)
        assertEquals("", draft.connectionName.value)
        assertEquals("", draft.address.value); assertEquals("", draft.port.value)
        assertEquals("", draft.username.value); assertEquals("", draft.password.value)
        assertFalse(draft.savePassword.value)
    }

    @Test fun paneDraftsAreIndependentAndDoNotPrintCredentials() {
        val left = DavConnectionDraft(); val right = DavConnectionDraft()
        left.load(1, profile); right.load(1, null)
        left.connectionName.value = "Left edit"
        assertEquals("", right.connectionName.value)
        assertFalse(left.toString().contains(profile.username))
        assertFalse(left.toString().contains(profile.password!!))
    }
}
