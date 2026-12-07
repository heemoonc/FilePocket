package com.filepocket.app

import org.apache.sshd.server.SshServer
import org.apache.sshd.server.keyprovider.SimpleGeneratorHostKeyProvider
import org.apache.sshd.common.file.virtualfs.VirtualFileSystemFactory
import org.apache.sshd.sftp.server.SftpSubsystemFactory
import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.nio.file.Files
import java.util.concurrent.atomic.AtomicInteger

class SftpNetworkClientTest {
    @Test fun sshUsesPlatformProviderSelectionAndDoesNotNegotiateSha1Fallbacks() {
        net.schmizz.sshj.common.SecurityUtils.setSecurityProvider("MissingProvider")
        val config = NetworkSshConfig.create()
        assertNull(net.schmizz.sshj.common.SecurityUtils.getSecurityProvider())
        assertTrue(config.keyExchangeFactories.isNotEmpty())
        assertFalse(config.keyExchangeFactories.any { it.name.contains("sha1", true) })
        assertFalse(config.keyAlgorithms.any { it.name in listOf("ssh-rsa", "ssh-dss") })
    }

    @Test fun serverKeyIsVerifiedBeforePasswordAndPinnedTransfersSupportSeekAndNoClobber() {
        val dir = Files.createTempDirectory("filepocket-sftp-")
        val key = Files.createTempFile("filepocket-hostkey-", ".key"); Files.delete(key)
        val auth = AtomicInteger()
        val server = SshServer.setUpDefaultServer().apply {
            host = "127.0.0.1"; port = 0
            keyPairProvider = SimpleGeneratorHostKeyProvider(key)
            setPasswordAuthenticator { user, password, _ -> auth.incrementAndGet(); user=="test" && password=="fixture" }
            subsystemFactories = listOf(SftpSubsystemFactory.Builder().build())
            fileSystemFactory = VirtualFileSystemFactory(dir)
        }
        try {
            val data = ByteArray(600000) { (it % 251).toByte() }; Files.write(dir.resolve("한글 file.bin"),data)
            server.start()
            val raw = "sftp://127.0.0.1:${server.port}/"
            val untrusted = NetworkEndpoint.create(raw,"test","fixture")
            val problem = try { untrusted.list(untrusted.root); fail("Untrusted key accepted"); error("unreachable") } catch (e:SshHostKeyRequired) { e }
            assertEquals(0,auth.get()); assertFalse(problem.changed)
            val client = NetworkEndpoint.create(raw,"test","fixture",mapOf("hostKey" to problem.fingerprint))
            val item=client.list(client.root).single { it.name=="한글 file.bin" }
            val out=ByteArrayOutputStream(); client.download(item,out); assertArrayEquals(data,out.toByteArray())
            val media=client.prepareMedia(item,"video/mp4"); assertArrayEquals(data.copyOfRange(500000,500173),media.read(500000,173))
            client.createFolder(client.root,"new folder")
            client.upload(client.root,"copy.bin",data.size.toLong(),{ByteArrayInputStream(data)})
            assertArrayEquals(data, Files.readAllBytes(dir.resolve("copy.bin")))
            assertTrue(runCatching { client.upload(client.root,"copy.bin",0,{ByteArrayInputStream(byteArrayOf())}) }.exceptionOrNull() is DavNameConflictException)
            val changed=NetworkEndpoint.create(raw,"test","fixture",mapOf("hostKey" to "SHA256:wrong"))
            assertTrue(runCatching { changed.list(changed.root) }.exceptionOrNull() is SshHostKeyRequired)
            assertArrayEquals(data, Files.readAllBytes(dir.resolve("copy.bin")))
        } finally { server.stop(true); dir.toFile().deleteRecursively(); Files.deleteIfExists(key) }
    }
}
