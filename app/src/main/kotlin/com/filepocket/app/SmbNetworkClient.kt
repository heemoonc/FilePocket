package com.filepocket.app

import okhttp3.HttpUrl
import com.hierynomus.smbj.SMBClient
import com.hierynomus.smbj.SmbConfig
import com.hierynomus.smbj.auth.AuthenticationContext
import com.hierynomus.smbj.share.DiskShare
import com.hierynomus.msdtyp.AccessMask
import com.hierynomus.msfscc.FileAttributes
import com.hierynomus.mssmb2.SMB2CreateDisposition
import com.hierynomus.mssmb2.SMB2CreateOptions
import com.hierynomus.mssmb2.SMB2ShareAccess
import java.io.*
import java.util.EnumSet
import java.util.concurrent.TimeUnit

internal class SmbNetworkClient(root: HttpUrl, private val username: String, private val password: String,
    private val domain: String) : NativeNetworkClient(root) {
    private val shareName = root.pathSegments.first { it.isNotEmpty() }
    private fun relative(url: HttpUrl) = path(url).removePrefix("/$shareName").trim('/').replace('/', '\\')
    private fun <T> session(block: (DiskShare) -> T): T {
        val config = SmbConfig.builder().withTimeout(30, TimeUnit.SECONDS).withSoTimeout(30000).withSigningRequired(true).build()
        val client = SMBClient(config)
        return cancellable({ client.close() }) {
            client.connect(root.host, root.port).use { connection ->
                val auth = if (username.isBlank()) AuthenticationContext.anonymous() else AuthenticationContext(username, password.toCharArray(), domain)
                connection.authenticate(auth).use { session ->
                    (session.connectShare(shareName) as? DiskShare ?: throw IOException(appText("공유 폴더를 열 수 없습니다."))).use(block)
                }
            }
        }
    }
    override fun list(folder: HttpUrl): List<DavItem> = session { share ->
        share.list(relative(folder)).mapNotNull { file ->
            val directory = file.fileAttributes and FileAttributes.FILE_ATTRIBUTE_DIRECTORY.value != 0L
            val reparse = file.fileAttributes and FileAttributes.FILE_ATTRIBUTE_REPARSE_POINT.value != 0L
            if (reparse) null else child(folder, file.fileName, directory)?.let {
                DavItem(it, file.fileName, directory, file.endOfFile.takeIf { !directory }, "${file.lastWriteTime}:${file.endOfFile}")
            }
        }
    }
    override fun download(item: DavItem, output: OutputStream, progress: (Long) -> Unit): Long = session { share ->
        share.openFile(relative(item.url), EnumSet.of(AccessMask.GENERIC_READ), null, SMB2ShareAccess.ALL,
            SMB2CreateDisposition.FILE_OPEN, EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE)).use { file ->
            file.inputStream.use { copy(it, output, progress).also { n -> checkLength(n, item.size) } }
        }
    }
    override fun upload(folder: HttpUrl, name: String, length: Long?, input: () -> InputStream, progress: (Long) -> Unit) {
        requireNew(folder, name)
        session { share ->
            share.openFile(relative(child(folder, name, false)!!), EnumSet.of(AccessMask.GENERIC_WRITE),
                EnumSet.of(FileAttributes.FILE_ATTRIBUTE_NORMAL), SMB2ShareAccess.ALL,
                SMB2CreateDisposition.FILE_CREATE, EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE)).use { file ->
                file.outputStream.use { output -> input().use { copy(it, output, progress).also { n -> checkLength(n, length) } } }
            }
        }
    }
    override fun createFolder(folder: HttpUrl, name: String) { requireNew(folder, name); session { it.mkdir(relative(child(folder, name, true)!!)) } }
    override fun readRange(item: DavItem, offset: Long, count: Int): ByteArray = session { share ->
        share.openFile(relative(item.url), EnumSet.of(AccessMask.GENERIC_READ), null, SMB2ShareAccess.ALL,
            SMB2CreateDisposition.FILE_OPEN, EnumSet.of(SMB2CreateOptions.FILE_NON_DIRECTORY_FILE)).use { file ->
            val bytes = ByteArray(count); var n = 0
            while (n < count) { val got = file.read(bytes, offset + n, n, count - n); if (got <= 0) throw EOFException(); n += got }
            bytes
        }
    }
}
