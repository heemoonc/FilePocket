package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test

class FileOrderingTest {
    private data class Entry(val name: String, val dir: Boolean = false, val size: Long = 0, val time: Long = 0)
    private fun order(values: List<Entry>, field: Int, up: Boolean) = values.sortedWith(fileComparator(field, up, { it.dir }, { it.name }, { it.size }, { it.time })).map { it.name }
    @Test fun namesBothDirectionsKeepDirectoriesFirst() {
        val data = listOf(Entry("b"), Entry("a"), Entry("zFolder", true), Entry("aFolder", true))
        assertEquals(listOf("aFolder", "zFolder", "a", "b"), order(data, 0, true))
        assertEquals(listOf("zFolder", "aFolder", "b", "a"), order(data, 0, false))
    }
    @Test fun datesBothDirectionsWithNameTies() {
        val data = listOf(Entry("b", time = 10), Entry("a", time = 10), Entry("new", time = 20), Entry("folder", true, time = 99))
        assertEquals(listOf("folder", "a", "b", "new"), order(data, 1, true))
        assertEquals(listOf("folder", "new", "b", "a"), order(data, 1, false))
    }
    @Test fun sizesHandleZeroAndLongBoundsWithoutOverflow() {
        val data = listOf(Entry("max", size = Long.MAX_VALUE), Entry("zero", size = 0), Entry("small", size = 1))
        assertEquals(listOf("zero", "small", "max"), order(data, 2, true))
        assertEquals(listOf("max", "small", "zero"), order(data, 2, false))
    }
    @Test fun namesIgnoreCaseAndUnknownFieldFallsBackToNames() {
        val data = listOf(Entry("z"), Entry("A"), Entry("b"))
        assertEquals(listOf("A", "b", "z"), order(data, 99, true))
    }
}
