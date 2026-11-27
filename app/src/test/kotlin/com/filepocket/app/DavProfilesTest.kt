package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.io.DataOutputStream
import java.io.IOException
import javax.crypto.KeyGenerator

class DavProfilesTest {
    private fun key() = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
    private val profile = DavProfile("id-1", "테스트 서버", "https://files.example:8443/한글/", "test-user", "test-only-secret")

    @Test fun explicitPortOverridesAddressAndPreservesPath() {
        val url = DavAddress.root(DavEndpoint.address("https://files.example:9443/한글%20폴더", "8443"))
        assertEquals(8443, url.port)
        assertEquals(listOf("한글 폴더", ""), url.pathSegments)
    }
    @Test fun blankPortKeepsAddressPortOrHttpsDefault() {
        assertEquals(9443, DavAddress.root(DavEndpoint.address("https://files.example:9443/dav", "")).port)
        assertEquals(443, DavAddress.root(DavEndpoint.address("https://files.example/dav", " ")).port)
        assertEquals(65535, DavAddress.root(DavEndpoint.address("https://files.example/", "65535")).port)
    }
    @Test fun invalidPortAndUnsafeAddressAreRejected() {
        listOf("0", "65536", "-1", "1.5", "abc", "99999999999999", "+443").forEach { port ->
            try { DavEndpoint.address("https://files.example/", port); fail("Expected invalid port rejection") } catch (_: IOException) { }
        }
        listOf("http://files.example/", "https://user:secret@files.example/", "https://files.example/?key=secret").forEach { raw ->
            try { DavEndpoint.address(raw, "443"); fail("Expected unsafe address rejection") } catch (_: IOException) { }
        }
    }
    @Test fun codecPreservesMultipleConnectionsAndOptionalPassword() {
        val entries = listOf(profile, profile.copy(id = "id-2", name = "두 번째", password = null), profile.copy(id = "id-3", username = "", password = ""))
        assertEquals(entries, DavProfileCodec.decode(DavProfileCodec.encode(entries)))
        assertEquals(emptyList<DavProfile>(), DavProfileCodec.decode(DavProfileCodec.encode(emptyList())))
        assertFalse(profile.toString().contains(profile.password!!))
        assertFalse(profile.toString().contains(profile.username))
    }
    @Test fun codecRejectsBadCountsTruncationAndDuplicateIds() {
        val bad = ByteArrayOutputStream().also { DataOutputStream(it).apply { writeInt(1); writeInt(Int.MAX_VALUE) } }.toByteArray()
        val valid = DavProfileCodec.encode(listOf(profile))
        listOf(bad, valid.copyOf(valid.size - 1), valid + byteArrayOf(0), DavProfileCodec.encode(listOf(profile, profile))).forEach {
            try { DavProfileCodec.decode(it); fail("Expected malformed store rejection") } catch (_: Exception) { }
        }
    }
    @Test fun encryptedStoreRoundTripsAndHidesPlaintext() {
        val key = key(); val plain = DavProfileCodec.encode(listOf(profile))
        val encrypted = DavProfileCipher.encrypt(plain, key)
        assertArrayEquals(plain, DavProfileCipher.decrypt(encrypted, key))
        val visible = encrypted.toString(Charsets.ISO_8859_1)
        assertFalse(visible.contains(profile.password!!)); assertFalse(visible.contains(profile.username))
    }
    @Test fun everySaveUsesDifferentIv() {
        val key = key(); val data = DavProfileCodec.encode(listOf(profile))
        val a = DavProfileCipher.encrypt(data, key); val b = DavProfileCipher.encrypt(data, key)
        assertFalse(a.copyOfRange(1, 13).contentEquals(b.copyOfRange(1, 13)))
        assertArrayEquals(data, DavProfileCipher.decrypt(b, key))
    }
    @Test fun tamperingWrongKeyAndTruncationDoNotYieldCredentials() {
        val key = key(); val data = DavProfileCipher.encrypt(DavProfileCodec.encode(listOf(profile)), key)
        for (offset in listOf(0, 1, data.lastIndex)) {
            val changed = data.clone(); changed[offset] = (changed[offset].toInt() xor 1).toByte()
            var rejected = false
            try { DavProfileCipher.decrypt(changed, key) } catch (_: Exception) { rejected = true }
            assertTrue(rejected)
        }
        var rejected = false
        try { DavProfileCipher.decrypt(data, key()) } catch (_: Exception) { rejected = true }
        assertTrue(rejected)
        try { DavProfileCipher.decrypt(data.copyOf(20), key); fail("Expected truncation rejection") } catch (_: IllegalArgumentException) { }
    }
}
