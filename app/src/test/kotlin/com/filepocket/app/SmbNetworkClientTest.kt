package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import java.net.ServerSocket
import java.net.InetAddress
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

class SmbNetworkClientTest {
    @Test fun smbNegotiatesSmb2OrNewerWithSigningRequiredBeforeAuthentication() {
        ServerSocket(0,1,InetAddress.getByName("127.0.0.1")).use { server ->
            val executor=Executors.newSingleThreadExecutor()
            try {
                val captured=executor.submit<ByteArray> {
                    server.accept().use { socket ->
                        socket.soTimeout=5000
                        val input=java.io.DataInputStream(socket.getInputStream())
                        val type=input.readUnsignedByte();assertEquals(0,type)
                        val size=(input.readUnsignedByte() shl 16) or (input.readUnsignedByte() shl 8) or input.readUnsignedByte()
                        require(size in 100..65536)
                        ByteArray(size).also { input.readFully(it) }
                    }
                }
                val client=NetworkEndpoint.create("smb://127.0.0.1:${server.localPort}/share/","test","fixture")
                assertTrue(runCatching { client.list(client.root) }.isFailure)
                val packet=captured.get(10,TimeUnit.SECONDS)
                assertArrayEquals(byteArrayOf(0xfe.toByte(),0x53,0x4d,0x42),packet.copyOfRange(0,4))
                fun u16(index:Int)=(packet[index].toInt() and 255) or ((packet[index+1].toInt() and 255) shl 8)
                assertEquals(0,u16(12)) // SMB2 NEGOTIATE command
                assertEquals(2,u16(68) and 2) // SMB2_NEGOTIATE_SIGNING_REQUIRED
                val count=u16(66)
                assertTrue(count>0)
                for(i in 0 until count) assertTrue(u16(100+i*2)>=0x0202)
                assertFalse(packet.toString(Charsets.ISO_8859_1).contains("fixture"))
            } finally { executor.shutdownNow() }
        }
    }
}
