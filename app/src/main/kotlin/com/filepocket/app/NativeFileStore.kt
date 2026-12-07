package com.filepocket.app

import java.io.*
import java.nio.file.*
import java.nio.file.attribute.BasicFileAttributes

internal class NativeAccessException(message: String) : IOException(message)

internal data class NativeEntry(val file: File, val directory: Boolean, val size: Long, val modified: Long,
    val readable: Boolean, val writable: Boolean, val mutable: Boolean)

/** All direct operations stay inside discovered shared volumes and never follow symlinks. */
internal class NativeFileStore(private val roots: () -> List<File>, private val authorized: () -> Boolean) {
    fun root(file: File): File? {
        val path = file.absoluteFile.toPath().normalize()
        return roots().map { it.absoluteFile }.filter { path.startsWith(it.toPath().normalize()) }.maxByOrNull { it.path.length }
    }
    private fun checked(file: File): Pair<File, File> {
        if (!authorized()) throw NativeAccessException(appText("전체 파일 접근을 허용해 주세요."))
        val base = root(file) ?: throw NativeAccessException(appText("공유 저장소 밖에는 접근할 수 없습니다."))
        val path = file.absoluteFile.toPath().normalize()
        var cursor = base.toPath().normalize()
        if (Files.isSymbolicLink(cursor)) throw NativeAccessException(appText("심볼릭 링크에는 접근할 수 없습니다."))
        for (part in cursor.relativize(path)) {
            cursor = cursor.resolve(part)
            if (Files.isSymbolicLink(cursor)) throw NativeAccessException(appText("심볼릭 링크에는 접근할 수 없습니다."))
        }
        val canonical = file.canonicalFile
        if (!canonical.toPath().startsWith(base.canonicalFile.toPath())) throw NativeAccessException(appText("저장소 범위를 벗어났습니다."))
        return canonical to base.canonicalFile
    }
    private fun protected(file: File, root: File): Boolean {
        val relative = root.toPath().relativize(file.toPath()).map { it.toString() }
        return relative.size >= 2 && relative[0].equals("Android", true) && relative[1].lowercase(java.util.Locale.ROOT) in setOf("data", "obb")
    }
    fun read(file: File): NativeEntry {
        val (target, base) = checked(file)
        if (!target.exists()) throw FileNotFoundException()
        val readable = !protected(target, base) && target.canRead()
        val isRoot = target == base
        val androidRoot = base.toPath().relativize(target.toPath()).toString().equals("Android", true)
        return NativeEntry(target, target.isDirectory, if (target.isFile) target.length() else 0L, target.lastModified(),
            readable, readable && target.canWrite() && !androidRoot,
            readable && !isRoot && !androidRoot && target.parentFile?.canWrite() == true)
    }
    private fun readable(file: File): NativeEntry = read(file).also {
        if (!it.readable) throw NativeAccessException(appText("보호된 폴더이거나 읽기 권한이 없습니다."))
    }
    fun list(file: File): List<NativeEntry> {
        // Validate the shared ancestry once, rather than once for every child.
        // Individual operations still use checked() before accessing an item.
        val (folder, base) = checked(file)
        val folderAttrs = try { Files.readAttributes(folder.toPath(), BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS) }
            catch (_: NoSuchFileException) { throw FileNotFoundException() }
        if (protected(folder, base) || !folder.canRead()) throw NativeAccessException(appText("보호된 폴더이거나 읽기 권한이 없습니다."))
        if (!folderAttrs.isDirectory) throw IOException(appText("폴더가 아닙니다."))
        val parentWritable = folder.canWrite()
        val rootPaths = roots().map { it.absoluteFile.toPath().normalize() }.toSet()
        val entries = mutableListOf<NativeEntry>()
        Files.newDirectoryStream(folder.toPath()).use { stream ->
            for (path in stream) {
                val attrs = try { Files.readAttributes(path, BasicFileAttributes::class.java, LinkOption.NOFOLLOW_LINKS) }
                    catch (_: NoSuchFileException) { continue } // removed by another app during enumeration
                if (attrs.isSymbolicLink) continue
                val child = path.toFile()
                val isRoot = path.normalize() in rootPaths
                val childBase = if (isRoot) child else base
                val readable = !protected(child, childBase) && child.canRead()
                val androidRoot = childBase.toPath().relativize(path).toString().equals("Android", true)
                entries += NativeEntry(child, attrs.isDirectory, if (attrs.isRegularFile) attrs.size() else 0L,
                    attrs.lastModifiedTime().toMillis(), readable,
                    readable && !androidRoot && child.canWrite(), readable && !isRoot && !androidRoot && parentWritable)
            }
        }
        // Also reject a permission revocation or ancestry substitution while reading.
        checked(folder)
        return entries
    }
    fun input(file: File): InputStream = readable(file).also { if (it.directory) throw IOException(appText("폴더는 파일로 열 수 없습니다.")) }.file.inputStream()
    fun output(file: File): OutputStream {
        val entry = readable(file)
        if (entry.directory || !entry.writable) throw IOException(appText("파일 쓰기 권한이 없습니다."))
        return Files.newOutputStream(entry.file.toPath(), StandardOpenOption.WRITE, StandardOpenOption.TRUNCATE_EXISTING, LinkOption.NOFOLLOW_LINKS)
    }
    fun create(parent: File, name: String, directory: Boolean): File {
        if (!FileRules.validName(name)) throw IOException(appText("올바른 파일 이름을 입력해 주세요."))
        val folder = readable(parent)
        if (!folder.directory || !folder.writable) throw IOException(appText("이 폴더에는 새 항목을 만들 수 없습니다."))
        if (folder.file.list()?.any { it.equals(name, true) } == true) throw IOException(appText("같은 이름이 이미 있습니다: {0}", name))
        val target = File(folder.file, name)
        checked(target)
        if (directory) {
            if (!target.mkdir()) throw IOException(appText("폴더를 만들지 못했습니다."))
        } else if (!target.createNewFile()) throw IOException(appText("같은 이름이 이미 있습니다: {0}", name))
        return target
    }
    fun rename(file: File, name: String): File {
        if (!FileRules.validName(name)) throw IOException(appText("올바른 파일 이름을 입력해 주세요."))
        val source = readable(file)
        if (!source.mutable) throw IOException(appText("이 위치는 이름을 변경할 수 없습니다."))
        val target = File(source.file.parentFile, name)
        checked(target)
        if (target.exists() || source.file.parentFile?.list()?.any { it.equals(name, true) && it != source.file.name } == true)
            throw IOException(appText("같은 이름이 이미 있습니다: {0}", name))
        Files.move(source.file.toPath(), target.toPath())
        return target
    }
    fun delete(file: File): Boolean {
        val source = readable(file)
        if (!source.mutable) throw IOException(appText("이 위치는 삭제할 수 없습니다."))
        Files.walkFileTree(source.file.toPath(), object : SimpleFileVisitor<Path>() {
            override fun preVisitDirectory(dir: Path, attrs: BasicFileAttributes): FileVisitResult {
                readable(dir.toFile())
                return FileVisitResult.CONTINUE
            }
            override fun visitFile(path: Path, attrs: BasicFileAttributes): FileVisitResult {
                // walkFileTree does not follow links: remove the entry, never its target.
                if (!attrs.isSymbolicLink) readable(path.toFile())
                Files.delete(path)
                return FileVisitResult.CONTINUE
            }
            override fun postVisitDirectory(dir: Path, error: IOException?): FileVisitResult {
                if (error != null) throw error
                Files.delete(dir)
                return FileVisitResult.CONTINUE
            }
        })
        return true
    }
    fun contains(parent: File, child: File): Boolean {
        val a = checked(parent).first.toPath(); val b = checked(child).first.toPath()
        return b.startsWith(a)
    }
}
