package com.filepocket.app

import kotlinx.coroutines.*
import org.junit.Assert.*
import org.junit.Test

class NameConflictTest {
    @Test fun preservesExtensionAndFindsFirstFreeNumberIgnoringCase() {
        assertEquals("report(3).txt", ConflictNames.suggest("report.txt", false, listOf("report.txt", "REPORT(1).TXT", "report(2).txt")))
        assertEquals("archive.tar(1).gz", ConflictNames.suggest("archive.tar.gz", false, listOf("archive.tar.gz")))
    }
    @Test fun hiddenFilesAndDottedFoldersKeepTheirNames() {
        assertEquals(".env(1)", ConflictNames.suggest(".env", false, listOf(".env")))
        assertEquals("my.folder(1)", ConflictNames.suggest("my.folder", true, listOf("my.folder")))
        assertEquals("README(1)", ConflictNames.suggest("README", false, listOf("README")))
    }
    @Test fun alreadyNumberedNamesDoNotAccumulateSuffixes() {
        assertEquals("한글 #%(2).md", ConflictNames.suggest("한글 #%(1).md", false, listOf("한글 #%(1).md")))
    }
    @Test fun noCollisionDoesNotAskForConfirmation() = runBlocking {
        val state = NameConflictState(Dispatchers.Unconfined)
        assertEquals("one.txt", state.resolve("one.txt", false, "target") { emptyList() })
        assertNull(state.pending)
    }
    @Test fun waitsForExplicitAnswerAndUsesEditedName() = runBlocking {
        val state = NameConflictState(Dispatchers.Unconfined)
        val result = async(start = CoroutineStart.UNDISPATCHED) { state.resolve("one.txt", false, "target") { listOf("one.txt") } }
        val request = state.pending!!
        assertFalse(result.isCompleted)
        assertEquals("one(1).txt", request.suggestion)
        state.answer(request, "edited.txt")
        state.answer(request, "duplicate.txt")
        assertEquals("edited.txt", result.await())
        assertNull(state.pending)
    }
    @Test fun collisionCreatedWhileDialogOpenAsksAgain() = runBlocking {
        val state = NameConflictState(Dispatchers.Unconfined)
        val names = mutableListOf("one.txt")
        val result = async(start = CoroutineStart.UNDISPATCHED) { state.resolve("one.txt", false, "target") { names.toList() } }
        val first = state.pending!!
        names += "one(1).txt"
        state.answer(first, "one(1).txt")
        yield()
        val second = state.pending!!
        assertNotSame(first, second)
        assertEquals("one(2).txt", second.suggestion)
        state.answer(first, null)
        assertSame(second, state.pending)
        state.answer(second, second.suggestion)
        assertEquals("one(2).txt", result.await())
    }
    @Test fun invalidNameCannotCompleteTransfer() = runBlocking {
        val state = NameConflictState(Dispatchers.Unconfined)
        val result = async(start = CoroutineStart.UNDISPATCHED) { state.resolve("one.txt", false, "target") { listOf("one.txt") } }
        val request = state.pending!!
        listOf("", " ", "../one", "a/b", "a\\b", "..", "a\n").forEach { state.answer(request, it) }
        assertFalse(result.isCompleted)
        state.answer(request, request.suggestion)
        assertEquals("one(1).txt", result.await())
    }
    @Test fun dismissCancelsWithoutReturningAName() = runBlocking {
        val state = NameConflictState(Dispatchers.Unconfined)
        val result = async(start = CoroutineStart.UNDISPATCHED) {
            runCatching { state.resolve("one.txt", false, "target") { listOf("one.txt") } }
        }
        state.answer(state.pending!!, null)
        assertTrue(result.await().exceptionOrNull() is NameConflictCancelled)
        assertNull(state.pending)
    }
    @Test fun cancellingCoroutineClearsPendingDialog() = runBlocking {
        val state = NameConflictState(Dispatchers.Unconfined)
        val result = launch(start = CoroutineStart.UNDISPATCHED) { state.resolve("one.txt", false, "target") { listOf("one.txt") } }
        assertNotNull(state.pending)
        result.cancelAndJoin()
        assertNull(state.pending)
    }
}
