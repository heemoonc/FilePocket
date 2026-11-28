package com.filepocket.app

import java.io.File
import java.io.IOException
import java.io.OutputStream
import java.nio.file.Files

/** Downloaded copies only. Never exposes a server URL, password or incomplete file to another app. */
internal class RemoteOpenCache(
    private val root: File, private val now: () -> Long = System::currentTimeMillis,
    private val maxFile: Long = MAX_FILE, private val maxTotal: Long = MAX_TOTAL,
) {
    companion object {
        const val MAX_FILE = 256L * 1024 * 1024
        const val MAX_TOTAL = 512L * 1024 * 1024
        const val RETENTION = 24L * 60 * 60 * 1000
        private val lock = Any()
    }
    fun prepare(name: String, size: Long?, check: () -> Unit, download: (OutputStream) -> Unit): File = synchronized(lock) {
        check()
        if (!FileRules.validName(name) || name.toByteArray(Charsets.UTF_8).size > 240)
            throw IOException(appText("지원하지 않는 파일 이름입니다."))
        if (size != null && size > maxFile) throw IOException(appText("다른 앱으로 열기는 256 MiB 이하 파일을 지원합니다. 큰 파일은 다운로드한 뒤 열어 주세요."))
        if (!root.isDirectory && !root.mkdirs()) throw IOException(appText("임시 저장 공간을 준비하지 못했습니다."))
        root.listFiles()?.filter { now() - it.lastModified() > RETENTION }?.forEach { it.deleteRecursively() }
        val used = root.walkTopDown().filter { it.isFile }.sumOf { it.length() }
        val remaining = maxTotal - used
        if (remaining <= 0 || size != null && size > remaining) throw IOException(appText("파일 열기 임시 공간이 부족합니다. 파일을 다운로드한 뒤 열어 주세요."))
        val directory = Files.createTempDirectory(root.toPath(), "open-").toFile()
        val destination = File(directory, name)
        try {
            var total = 0L
            destination.outputStream().use { output ->
                download(object : OutputStream() {
                    override fun write(value: Int) { write(byteArrayOf(value.toByte()), 0, 1) }
                    override fun write(bytes: ByteArray, offset: Int, count: Int) {
                        check()
                        if (count.toLong() > maxFile - total) throw IOException(appText("다른 앱으로 열기는 256 MiB 이하 파일을 지원합니다. 큰 파일은 다운로드한 뒤 열어 주세요."))
                        if (count.toLong() > remaining - total) throw IOException(appText("파일 열기 임시 공간이 부족합니다. 파일을 다운로드한 뒤 열어 주세요."))
                        output.write(bytes, offset, count); total += count
                    }
                })
            }
            check()
            if (size != null && size >= 0 && destination.length() != size) throw IOException(appText("다운로드 크기가 일치하지 않습니다."))
            directory.setLastModified(now())
            destination
        } catch (failure: Exception) {
            directory.deleteRecursively()
            throw failure
        }
    }
}
