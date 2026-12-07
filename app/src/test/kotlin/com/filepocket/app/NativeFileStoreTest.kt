package com.filepocket.app

import org.junit.Assert.*
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException
import java.nio.file.Files

class NativeFileStoreTest {
    @get:Rule val temporary = TemporaryFolder()
    private fun scenario(test: (File, NativeFileStore, (Boolean) -> Unit) -> Unit) {
        val root = temporary.newFolder("volume")
        var allowed = true
        test(root, NativeFileStore({ listOf(root) }, { allowed })) { allowed = it }
    }
    private fun rejected(action: () -> Unit) {
        try { action(); fail("Expected refused operation") } catch (_: IOException) {}
    }

    @Test fun createReadWriteListRenameAndDeleteFile() = scenario { root, store, _ ->
        val folder = store.create(root, "한글 폴더 #19%", true)
        val file = store.create(folder, "문서.txt", false)
        store.output(file).use { it.write("파일포켓".toByteArray()) }
        assertEquals("파일포켓", store.input(file).bufferedReader().use { it.readText() })
        assertEquals("파일포켓".toByteArray().size.toLong(), store.read(file).size)
        assertEquals(listOf("문서.txt"), store.list(folder).map { it.file.name })
        val renamed = store.rename(file, "변경.txt")
        assertFalse(file.exists()); assertTrue(renamed.exists())
        assertTrue(store.delete(renamed)); assertFalse(renamed.exists())
    }

    @Test fun createConflictNeverOverwritesExistingBytes() = scenario { root, store, _ ->
        val old = File(root, "Keep.txt").apply { writeText("original") }
        rejected { store.create(root, "keep.TXT", false) }
        rejected { store.create(root, "Keep.txt", true) }
        assertEquals("original", old.readText())
    }

    @Test fun renameConflictPreservesBothFiles() = scenario { root, store, _ ->
        val first = File(root, "first").apply { writeText("a") }
        val second = File(root, "second").apply { writeText("b") }
        rejected { store.rename(first, "second") }
        assertEquals("a", first.readText()); assertEquals("b", second.readText())
    }

    @Test fun invalidNamesCannotEscapeParent() = scenario { root, store, _ ->
        for (name in listOf("../escape", "..", ".", "a/b", "a\\b", "\u0000bad", "")) rejected { store.create(root, name, false) }
        assertEquals(0, root.list()!!.size)
    }

    @Test fun outsideRootAndSharedPrefixSiblingAreRejected() = scenario { root, store, _ ->
        val sibling = File(root.parentFile, root.name + "-other").apply { mkdir() }
        val privateFile = File(sibling, "private").apply { writeText("keep") }
        rejected { store.input(privateFile) }
        rejected { store.delete(privateFile) }
        rejected { store.create(sibling, "new", false) }
        assertEquals("keep", privateFile.readText())
    }

    @Test fun parentTraversalCannotReachOutsideRoot() = scenario { root, store, _ ->
        val outside = File(root.parentFile, "outside").apply { writeText("keep") }
        rejected { store.input(File(root, "../outside")) }
        assertEquals("keep", outside.readText())
    }

    @Test fun revokedPermissionStopsSubsequentOperations() = scenario { root, store, permission ->
        val file = store.create(root, "file", false)
        permission(false)
        rejected { store.list(root) }; rejected { store.input(file) }; rejected { store.output(file) }
        rejected { store.create(root, "other", false) }; rejected { store.rename(file, "other") }; rejected { store.delete(file) }
        permission(true)
        assertTrue(store.read(file).readable)
    }

    @Test fun rootsAndAndroidContainerCannotBeDeletedOrRenamed() = scenario { root, store, _ ->
        val android = File(root, "Android").apply { mkdir() }
        rejected { store.delete(root) }; rejected { store.rename(root, "new") }
        rejected { store.delete(android) }; rejected { store.rename(android, "new") }
        rejected { store.create(android, "new", true) }
        assertTrue(root.exists()); assertTrue(android.exists())
    }

    @Test fun protectedDataAndObbAreVisibleButInaccessibleWhileMediaWorks() = scenario { root, store, _ ->
        val android = File(root, "Android").apply { mkdir() }
        for (name in listOf("data", "obb", "media")) File(android, name).mkdir()
        val entries = store.list(android).associateBy { it.file.name }
        for (name in listOf("data", "obb")) {
            assertFalse(entries.getValue(name).readable)
            rejected { store.list(File(android, name)) }
            rejected { store.create(File(android, name), "new", false) }
            rejected { store.delete(File(android, name)) }
        }
        assertTrue(store.create(File(android, "media"), "media.txt", false).exists())
    }

    @Test fun protectedNamesAreCheckedWithoutCaseDependence() = scenario { root, store, _ ->
        val folder = File(root, "android/DATA").apply { mkdirs() }
        assertFalse(store.read(folder).readable)
        rejected { store.create(folder, "new", false) }
        rejected { store.delete(folder.parentFile!!) }
    }

    @Test fun ordinaryNestedFolderNamedAndroidIsNotSystemProtected() = scenario { root, store, _ ->
        val folder = File(root, "project/Android/data").apply { mkdirs() }
        assertTrue(store.create(folder, "normal.txt", false).exists())
    }

    @Test fun descendantDetectionUsesPathSegments() = scenario { root, store, _ ->
        val source = File(root, "source").apply { mkdir() }
        val child = File(source, "child").apply { mkdir() }
        val sibling = File(root, "source-other").apply { mkdir() }
        assertTrue(store.contains(source, source)); assertTrue(store.contains(source, child))
        assertFalse(store.contains(source, sibling)); assertFalse(store.contains(child, source))
    }

    @Test fun recursiveDeleteDoesNotFollowLinkToOutside() = scenario { root, store, _ ->
        val outside = temporary.newFolder("private")
        val keep = File(outside, "keep").apply { writeText("original") }
        val folder = File(root, "remove").apply { mkdir() }
        File(folder, "nested/file").apply { parentFile!!.mkdir(); writeText("test") }
        Files.createSymbolicLink(File(folder, "link").toPath(), outside.toPath())
        assertTrue(store.delete(folder))
        assertFalse(folder.exists()); assertEquals("original", keep.readText())
    }

    @Test fun symbolicLinksAreNotListedOrOpened() = scenario { root, store, _ ->
        val file = File(root, "real").apply { writeText("original") }
        val link = File(root, "link")
        Files.createSymbolicLink(link.toPath(), file.toPath())
        assertEquals(listOf("real"), store.list(root).map { it.file.name })
        rejected { store.input(link) }; rejected { store.output(link) }
        assertEquals("original", file.readText())
    }
    @Test fun bulkListingPreservesMetadataWithoutPerItemAuthorization() {
        val root = temporary.newFolder("bulk")
        val folder = File(root, "a/b/c/d/e/f/g/h").apply { mkdirs() }
        repeat(512) { File(folder, "file-$it.txt").writeText("payload-$it") }
        File(folder, "subfolder").mkdir()
        var checks = 0
        var rootQueries = 0
        val store = NativeFileStore({ rootQueries++; listOf(root) }, { checks++; true })
        // The old listing algorithm validates the same shared ancestry for every item.
        store.read(folder)
        val expected = folder.listFiles()!!.map { store.read(it) }.associateBy { it.file.name }
        val legacyChecks = checks
        val legacyRoots = rootQueries
        checks = 0; rootQueries = 0
        val actual = store.list(folder).associateBy { it.file.name }
        assertEquals(expected, actual)
        assertTrue("Authorization must not grow with item count: $checks", checks <= 3)
        assertTrue("Root discovery must not grow with item count: $rootQueries", rootQueries <= 3)
        println("514 entries incl. parent: legacy permission=$legacyChecks roots=$legacyRoots; bulk permission=$checks roots=$rootQueries")
    }

    @Test fun bulkListingDoesNotExposeOrTraverseDirectoryLinks() = scenario { root, store, _ ->
        val outside = temporary.newFolder("outside-links")
        File(outside, "private").writeText("keep")
        val link = File(root, "folder-link")
        Files.createSymbolicLink(link.toPath(), outside.toPath())
        assertTrue(store.list(root).isEmpty())
        rejected { store.list(link) }
        assertEquals("keep", File(outside, "private").readText())
    }

    @Test fun listingRechecksAuthorizationBeforeReturningSnapshot() {
        val root = temporary.newFolder("revoked-list")
        File(root, "file").writeText("keep")
        var checks = 0
        val store = NativeFileStore({ listOf(root) }, { ++checks == 1 })
        rejected { store.list(root) }
        assertTrue(checks >= 2)
    }

    @Test fun nestedVolumeRootRetainsItsNonMutableCapability() {
        val outer = temporary.newFolder("outer-volume")
        val nested = File(outer, "nested-volume").apply { mkdir() }
        val store = NativeFileStore({ listOf(outer, nested) }, { true })
        val entry = store.list(outer).single()
        assertEquals(store.read(nested), entry)
        assertFalse(entry.mutable)
    }

}
