package com.filepocket.app

import java.io.*
import java.util.Locale
import java.util.zip.CRC32
import java.util.zip.ZipFile

internal data class ZipItem(val path: String, val directory: Boolean, val size: Long)
internal class ZipArchive(val file: File, val entries: List<ZipItem>) {
    companion object {
        const val MAX_ARCHIVE = 256L * 1024 * 1024
        const val MAX_EXPANDED = 1024L * 1024 * 1024
        const val MAX_FILE = 512L * 1024 * 1024
        fun supports(name: String) = name.endsWith(".zip", true)
        fun copy(input: InputStream, output: OutputStream, check: () -> Unit) {
            val buffer = ByteArray(65536); var total = 0L
            while (true) { check(); val count = input.read(buffer); if (count < 0) break
                total += count; if (total > MAX_ARCHIVE) throw IOException(appText("ZIP 파일은 256 MiB까지 지원합니다."))
                output.write(buffer, 0, count)
            }
        }
        fun path(name: String): String {
            if (name.length > 4096 || name.isEmpty() || name.startsWith('/') || '\\' in name || ':' in name || name.any { Character.isISOControl(it) })
                throw IOException(appText("안전하지 않은 ZIP 경로입니다."))
            val parts = name.removeSuffix("/").split('/')
            if (parts.size > 64 || parts.any { it.isBlank() || it == "." || it == ".." || it.length > 255 })
                throw IOException(appText("지원하지 않는 ZIP 경로입니다."))
            return parts.joinToString("/")
        }
        fun read(file: File, check: () -> Unit = {}): ZipArchive {
            if (file.length() > MAX_ARCHIVE) throw IOException(appText("ZIP 파일은 256 MiB까지 지원합니다."))
            val items = mutableListOf<ZipItem>(); val paths = mutableMapOf<String, Boolean>(); var total = 0L; var nameCharacters = 0
            ZipFile(file).use { zip ->
                val iterator = zip.entries()
                while (iterator.hasMoreElements()) {
                    check(); if (items.size >= 20000) throw IOException(appText("ZIP 항목은 20,000개까지 지원합니다."))
                    val e = iterator.nextElement(); val path = path(e.name)
                    nameCharacters += path.length
                    if (nameCharacters > 4 * 1024 * 1024) throw IOException(appText("ZIP 경로 정보가 너무 큽니다."))
                    if (e.method !in setOf(0, 8)) throw IOException(appText("지원하지 않는 ZIP 압축 방식입니다."))
                    if (e.size < 0 || e.size > MAX_FILE) throw IOException(appText("압축 해제 파일은 각각 512 MiB까지 지원합니다."))
                    total += e.size
                    if (total > MAX_EXPANDED) throw IOException(appText("압축 해제 전체 크기는 1 GiB까지 지원합니다."))
                    val key = path.lowercase(Locale.ROOT)
                    if (paths.put(key, e.isDirectory) != null) throw IOException(appText("ZIP 안에 중복된 이름이 있습니다: {0}", path))
                    items += ZipItem(path, e.isDirectory, e.size)
                }
            }
            for (item in items) {
                var parent = item.path.substringBeforeLast('/', "")
                while (parent.isNotEmpty()) {
                    if (paths[parent.lowercase(Locale.ROOT)] == false) throw IOException(appText("ZIP 파일과 폴더의 경로가 충돌합니다."))
                    parent = parent.substringBeforeLast('/', "")
                }
            }
            // Include implicit directories in the browser and extraction plan.
            val all = linkedMapOf<String, ZipItem>()
            var treeCharacters = 0
            for (item in items) {
                val parts = item.path.split('/')
                for (i in 1 until parts.size) {
                    val parent = parts.take(i).joinToString("/")
                    val key = parent.lowercase(Locale.ROOT)
                    val previous = all[key]
                    if (previous != null && previous.path != parent) throw IOException(appText("ZIP 폴더 이름의 대소문자가 충돌합니다."))
                    if (all.putIfAbsent(key, ZipItem(parent, true, 0)) == null) treeCharacters += parent.length
                    if (treeCharacters > 8 * 1024 * 1024) throw IOException(appText("ZIP 폴더 정보가 너무 큽니다."))
                    if (all.size > 20000) throw IOException(appText("ZIP 항목은 폴더를 포함해 20,000개까지 지원합니다."))
                }
                val key = item.path.lowercase(Locale.ROOT)
                val previous = all[key]
                if (previous != null && previous.path != item.path) throw IOException(appText("ZIP 폴더 이름이 충돌합니다."))
                if (previous == null) treeCharacters += item.path.length
                if (treeCharacters > 8 * 1024 * 1024) throw IOException(appText("ZIP 폴더 정보가 너무 큽니다."))
                all[key] = item
            }
            if (all.size > 20000) throw IOException(appText("ZIP 항목은 폴더를 포함해 20,000개까지 지원합니다."))
            return ZipArchive(file, all.values.toList())
        }
    }
    /** The target is a newly-created folder. Never follows or creates archive symlinks. */
    fun extract(directory: (String) -> Unit, output: (String) -> OutputStream, check: () -> Unit = {}, progress: (Int) -> Unit = {}) {
        entries.filter { it.directory }.sortedBy { it.path.count { c -> c == '/' } }.forEach { check(); directory(it.path) }
        var total = 0L; var completed = 0
        ZipFile(file).use { zip ->
            for (item in entries.filter { !it.directory }) {
                check(); val e = zip.getEntry(item.path) ?: throw IOException(appText("ZIP 항목을 찾을 수 없습니다."))
                val crc = CRC32(); var size = 0L
                zip.getInputStream(e).use { input -> output(item.path).use { target ->
                    val buffer = ByteArray(65536)
                    while (true) {
                        check(); val count = input.read(buffer); if (count < 0) break
                        size += count; total += count
                        if (size > MAX_FILE || total > MAX_EXPANDED || size > item.size) throw IOException(appText("압축 해제 크기 제한을 초과했습니다."))
                        crc.update(buffer, 0, count); target.write(buffer, 0, count)
                    }
                } }
                if (size != item.size || crc.value != e.crc) throw IOException(appText("ZIP 파일이 손상되었습니다: {0}", item.path))
                completed++; progress(completed)
            }
        }
    }
}
