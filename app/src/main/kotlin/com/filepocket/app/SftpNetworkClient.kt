package com.filepocket.app

import okhttp3.HttpUrl
import net.schmizz.sshj.SSHClient
import net.schmizz.sshj.common.Buffer
import net.schmizz.sshj.sftp.*
import net.schmizz.sshj.transport.verification.HostKeyVerifier
import java.io.*
import java.security.MessageDigest
import java.security.PublicKey
import java.util.Base64
import java.util.EnumSet

internal class SshHostKeyRequired(val host: String, val fingerprint: String, val changed: Boolean) : IOException("SSH host key verification required")

internal class SftpNetworkClient(root: HttpUrl, private val username: String, private val password: String,
    private val trustedKey: String) : NativeNetworkClient(root) {
    private fun <T> session(block: (SFTPClient) -> T): T {
        val ssh = SSHClient(NetworkSshConfig.create())
        var challenge: SshHostKeyRequired? = null
        ssh.addHostKeyVerifier(object : HostKeyVerifier {
            override fun verify(hostname: String, port: Int, key: PublicKey): Boolean {
                val encoded = Buffer.PlainBuffer().putPublicKey(key).compactData
                val fingerprint = "SHA256:" + Base64.getEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256").digest(encoded))
                if (trustedKey == fingerprint) return true
                challenge = SshHostKeyRequired("${root.host}:${root.port}", fingerprint, trustedKey.isNotBlank())
                return false
            }
            override fun findExistingAlgorithms(hostname: String, port: Int): List<String> = emptyList()
        })
        ssh.connectTimeout = 15000; ssh.timeout = 30000
        return cancellable({ ssh.close() }) {
            try { ssh.connect(root.host, root.port) } catch (e: Exception) { throw challenge ?: e }
            ssh.authPassword(username, password)
            ssh.newSFTPClient().use(block)
        }
    }
    override fun list(folder: HttpUrl): List<DavItem> = session { sftp ->
        sftp.ls(path(folder)).mapNotNull { file ->
            if (file.attributes.type !in listOf(FileMode.Type.DIRECTORY, FileMode.Type.REGULAR)) null
            else child(folder, file.name, file.isDirectory)?.let { DavItem(it, file.name, file.isDirectory, file.attributes.size.takeIf { !file.isDirectory }, "${file.attributes.mtime}:${file.attributes.size}") }
        }
    }
    override fun download(item: DavItem, output: OutputStream, progress: (Long) -> Unit): Long = session { sftp ->
        sftp.open(path(item.url)).use { file ->
            file.RemoteFileInputStream().use { input -> copy(input, output, progress).also { checkLength(it, item.size) } }
        }
    }
    override fun upload(folder: HttpUrl, name: String, length: Long?, input: () -> InputStream, progress: (Long) -> Unit) {
        requireNew(folder, name)
        session { sftp ->
            val target = path(child(folder, name, false)!!)
            // SSH_FXF_EXCL refuses an existing target atomically, including another client's race.
            sftp.open(target, EnumSet.of(OpenMode.WRITE, OpenMode.CREAT, OpenMode.EXCL)).use { file ->
                file.RemoteFileOutputStream().use { output -> input().use { copy(it, output, progress).also { n -> checkLength(n, length) } } }
            }
        }
    }
    override fun createFolder(folder: HttpUrl, name: String) { requireNew(folder, name); session { it.mkdir(path(child(folder, name, true)!!)) } }
    override fun readRange(item: DavItem, offset: Long, count: Int): ByteArray = session { sftp ->
        sftp.open(path(item.url)).use { file ->
            checkLength(file.length(), item.size)
            val bytes = ByteArray(count); var n = 0
            while (n < count) { val got = file.read(offset + n, bytes, n, count - n); if (got < 0) throw EOFException(); n += got }
            bytes
        }
    }
}
