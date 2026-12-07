package com.filepocket.app

import okhttp3.HttpUrl
import org.apache.commons.net.ftp.*
import java.io.*
import java.util.UUID

internal class FtpNetworkClient(root: HttpUrl, private val protocol: NetworkProtocol,
    private val username: String, private val password: String) : NativeNetworkClient(root) {
    private fun <T> session(block: (FTPClient) -> T): T {
        val ftp = if (protocol == NetworkProtocol.FTP) FTPClient() else FTPSClient(protocol == NetworkProtocol.FTPS_IMPLICIT).apply {
            isEndpointCheckingEnabled = true
            setTrustManager(javax.net.ssl.TrustManagerFactory.getInstance(javax.net.ssl.TrustManagerFactory.getDefaultAlgorithm()).apply {
                init(null as java.security.KeyStore?)
            }.trustManagers.filterIsInstance<javax.net.ssl.X509TrustManager>().first())
        }
        ftp.connectTimeout = 15000; ftp.defaultTimeout = 30000; ftp.controlEncoding = "UTF-8"
        return cancellable({ if (ftp.isConnected) ftp.disconnect() }) {
            ftp.connect(root.host, root.port)
            if (!FTPReply.isPositiveCompletion(ftp.replyCode) || !ftp.login(username.ifBlank { "anonymous" }, password))
                throw IOException(appText("인증에 실패했습니다. 사용자 이름과 비밀번호를 확인해 주세요."))
            ftp.soTimeout = 30000
            if (ftp is FTPSClient) { ftp.execPBSZ(0); ftp.execPROT("P") }
            ftp.enterLocalPassiveMode()
            if (!ftp.setFileType(FTP.BINARY_FILE_TYPE)) throw IOException(appText("서버가 이 작업을 지원하지 않습니다."))
            block(ftp)
        }
    }
    override fun list(folder: HttpUrl): List<DavItem> = session { ftp ->
        val location = path(folder)
        if (!ftp.changeWorkingDirectory(location)) throw IOException(appText("서버에서 파일 또는 폴더를 찾지 못했습니다."))
        var files = ftp.mlistDir()
        if (!FTPReply.isPositiveCompletion(ftp.replyCode)) files = ftp.listFiles()
        if (!FTPReply.isPositiveCompletion(ftp.replyCode)) throw IOException(appText("목록을 읽을 수 없습니다."))
        files.mapNotNull { file ->
            if (file.isSymbolicLink || !(file.isDirectory || file.isFile)) null
            else child(folder, file.name, file.isDirectory)?.let { DavItem(it, file.name, file.isDirectory, file.size.takeIf { !file.isDirectory }, file.timestamp?.timeInMillis?.toString()) }
        }
    }
    override fun download(item: DavItem, output: OutputStream, progress: (Long) -> Unit): Long = session { ftp ->
        val stream = ftp.retrieveFileStream(path(item.url)) ?: throw IOException(appText("파일 응답이 비어 있습니다."))
        val total = stream.use { copy(it, output, progress) }
        if (!ftp.completePendingCommand()) throw IOException(appText("다운로드를 완료하지 못했습니다."))
        checkLength(total, item.size); total
    }
    override fun upload(folder: HttpUrl, name: String, length: Long?, input: () -> InputStream, progress: (Long) -> Unit) {
        requireNew(folder, name)
        val target = child(folder, name, false) ?: throw IOException(appText("올바른 파일 이름을 입력해 주세요."))
        // A random staging name prevents partial transfers from appearing under the final name.
        val staging = child(folder, ".filepocket-" + UUID.randomUUID() + ".upload", false)!!
        session { ftp ->
            try {
                val output = ftp.storeFileStream(path(staging)) ?: throw IOException(appText("업로드를 시작하지 못했습니다."))
                val count = output.use { out -> input().use { copy(it, out, progress) } }
                if (!ftp.completePendingCommand()) throw IOException(appText("업로드를 완료하지 못했습니다."))
                checkLength(count, length)
                requireNew(folder, name)
                if (!ftp.rename(path(staging), path(target))) throw IOException(appText("업로드한 파일 이름을 확정하지 못했습니다."))
            } catch (e: Exception) { runCatching { ftp.deleteFile(path(staging)) }; throw e }
        }
    }
    override fun createFolder(folder: HttpUrl, name: String) {
        requireNew(folder, name)
        session { ftp -> if (!ftp.makeDirectory(path(child(folder, name, true)!!))) throw IOException(appText("폴더를 만들지 못했습니다.")) }
    }
    override fun readRange(item: DavItem, offset: Long, count: Int): ByteArray = session { ftp ->
        ftp.restartOffset = offset
        val stream = ftp.retrieveFileStream(path(item.url)) ?: throw IOException(appText("스트리밍을 시작할 수 없습니다. 파일을 다운로드한 뒤 열어 주세요."))
        stream.use { input ->
            val bytes = ByteArray(count); var total = 0
            while (total < count) { val n = input.read(bytes, total, count - total); if (n < 0) throw EOFException(); total += n }
            bytes
        }
        // Closing the session aborts the remaining RETR data without buffering the whole file.
    }
}
