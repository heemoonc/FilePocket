package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream

class NetworkEndpointTest {
    @Test fun nativeProtocolsKeepPortsEscapedPathsAndNeverUseHttpForTransport() {
        for ((raw, port) in listOf("smb://nas/share/한글%20폴더" to 445, "sftp://host/" to 22, "ftp://host/" to 21, "ftps://host/" to 21, "ftpsi://host/" to 990)) {
            val target = NetworkEndpoint.address(raw)
            assertEquals(port, NetworkEndpoint.root(target).port)
            assertEquals(NetworkProtocol.of(raw), NetworkProtocol.of(target))
        }
        assertEquals(2222, NetworkEndpoint.root(NetworkEndpoint.address("sftp://host:2200/path", "2222")).port)
        assertTrue(NetworkEndpoint.root("smb://host/share/한글%20폴더").pathSegments.contains("한글 폴더"))
    }
    @Test fun credentialsTraversalEncodedSeparatorsAndMissingShareAreRejected() {
        for (raw in listOf("ftp://user:password@host/", "sftp://host/a/../b", "sftp://host/a/%2e%2e/b", "smb://host/", "smb://host/share/a%2fb", "ftp://host/?token=secret", "ftp://host/#secret", "http://host/")) {
            assertTrue(raw, runCatching { NetworkEndpoint.address(raw) }.isFailure)
        }
        for (port in listOf("0", "65536", "-1", "abc")) assertTrue(runCatching { NetworkEndpoint.address("ftp://host/", port) }.isFailure)
    }
    @Test fun v1WebdavProfilesMigrateAndV2KeepsProtocolDomainAndPinnedKey() {
        val legacy = ByteArrayOutputStream()
        DataOutputStream(legacy).use { out ->
            out.writeInt(1); out.writeInt(1)
            for (s in listOf("id", "NAS", "https://host/dav/", "user")) { val b=s.toByteArray();out.writeInt(b.size);out.write(b) }
            out.writeBoolean(false)
        }
        val old = DavProfileCodec.decode(legacy.toByteArray()).single()
        assertEquals(emptyMap<String,String>(), old.options)
        val entries = listOf(old, old.copy(id="sftp",url="sftp://host:22/",options=mapOf("hostKey" to "SHA256:sample")), old.copy(id="smb",url="smb://nas/share/", options=mapOf("domain" to "OFFICE")))
        assertEquals(entries, DavProfileCodec.decode(DavProfileCodec.encode(entries)))
    }
}
