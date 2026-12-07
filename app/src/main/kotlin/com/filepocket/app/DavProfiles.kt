package com.filepocket.app

import java.io.*
import javax.crypto.Cipher
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal data class DavProfile(val id: String, val name: String, val url: String, val username: String, val password: String?, val options: Map<String, String> = emptyMap()) {
    override fun toString() = "DavProfile(redacted)"
}

internal object DavEndpoint {
    fun address(raw: String, port: String): String {
        val url = DavAddress.root(raw)
        val value = port.trim()
        if (value.isEmpty()) return url.toString()
        val number = value.takeIf { it.all { c -> c in '0'..'9' } }?.toIntOrNull()
        if (number == null || number !in 1..65535) throw IOException(appText("포트는 1~65535 사이의 숫자로 입력해 주세요."))
        return url.newBuilder().port(number).build().toString()
    }
}

internal object DavProfileCodec {
    private const val LIMIT = 16384
    fun encode(profiles: List<DavProfile>): ByteArray {
        require(profiles.size <= 100) { appText("연결은 최대 100개까지 저장할 수 있습니다.") }
        val bytes = ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            out.writeInt(2); out.writeInt(profiles.size)
            fun field(value: String) { val raw = value.toByteArray(Charsets.UTF_8); require(raw.size <= LIMIT); out.writeInt(raw.size); out.write(raw) }
            profiles.forEach { p ->
                field(p.id); field(p.name); field(p.url); field(p.username)
                out.writeBoolean(p.password != null); p.password?.let { field(it) }
                require(p.options.size <= 8)
                out.writeInt(p.options.size); p.options.toSortedMap().forEach { (key, value) -> field(key); field(value) }
            }
        }
        return bytes.toByteArray()
    }
    fun decode(bytes: ByteArray): List<DavProfile> {
        require(bytes.size <= 8 * 1024 * 1024)
        return DataInputStream(ByteArrayInputStream(bytes)).use { input ->
            val version = input.readInt(); require(version in 1..2)
            val count = input.readInt(); require(count in 0..100)
            fun field(): String { val size = input.readInt(); require(size in 0..LIMIT); return ByteArray(size).also { input.readFully(it) }.toString(Charsets.UTF_8) }
            val profiles = List(count) {
                val id = field(); val name = field(); val url = field(); val user = field()
                val pass = if (input.readBoolean()) field() else null
                require(id.isNotBlank() && name.isNotBlank())
                val options = if (version == 2) {
                    val size = input.readInt(); require(size in 0..8)
                    buildMap { repeat(size) { val key = field(); val value = field(); require(key !in this); put(key, value) } }
                } else emptyMap()
                NetworkEndpoint.root(url)
                DavProfile(id, name, url, user, pass, options)
            }
            require(input.available() == 0 && profiles.map { it.id }.distinct().size == count)
            profiles
        }
    }
}

internal object DavProfileCipher {
    private val aad = "com.filepocket.app/webdav-profiles/v1".toByteArray(Charsets.UTF_8)
    fun encrypt(bytes: ByteArray, key: SecretKey): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, key) // Provider generates a fresh IV.
        cipher.updateAAD(aad)
        require(cipher.iv.size == 12)
        return byteArrayOf(1) + cipher.iv + cipher.doFinal(bytes)
    }
    fun decrypt(bytes: ByteArray, key: SecretKey): ByteArray {
        require(bytes.size in 30..(8 * 1024 * 1024) && bytes[0] == 1.toByte())
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, bytes.copyOfRange(1, 13)))
        cipher.updateAAD(aad)
        return cipher.doFinal(bytes, 13, bytes.size - 13)
    }
}
