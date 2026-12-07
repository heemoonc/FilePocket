package com.filepocket.app

import org.junit.Assert.*
import org.junit.Test
import java.net.ServerSocket
import java.net.Socket
import java.io.*
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import javax.net.ssl.SSLSocket
import okhttp3.tls.HeldCertificate
import okhttp3.tls.HandshakeCertificates

class FtpNetworkClientTest {
    private class Fixture(private val tls: Boolean = false) : Closeable {
        val listener=ServerSocket(0,8,java.net.InetAddress.getByName("127.0.0.1"))
        val files=ConcurrentHashMap<String,ByteArray>()
        val dirs=ConcurrentHashMap.newKeySet<String>()
        val commands=java.util.Collections.synchronizedList(mutableListOf<String>())
        val executor=Executors.newCachedThreadPool()
        init { executor.execute { while(!listener.isClosed) try { val socket=listener.accept(); executor.execute { runCatching { serve(socket) }; socket.close() } } catch(_:IOException){} } }
        private fun serve(socket:Socket) {
            var control=socket
            var input=control.getInputStream().bufferedReader();var output=control.getOutputStream().bufferedWriter()
            fun reply(s:String){output.write(s+"\r\n");output.flush()}
            var data:ServerSocket?=null;var offset=0;var from=""
            reply("220 fixture")
            try { while(true) {
                val line=input.readLine()?:break;val cmd=line.substringBefore(' ');val arg=line.substringAfter(' ',"").trim().removePrefix("/")
                commands.add(cmd)
                when(cmd){
                    "AUTH" -> {
                        reply("234 Start TLS")
                        val held=HeldCertificate.Builder().commonName("localhost").addSubjectAlternativeName("localhost").build()
                        val ssl=HandshakeCertificates.Builder().heldCertificate(held).build().sslSocketFactory().createSocket(control,"127.0.0.1",control.port,true) as SSLSocket
                        ssl.useClientMode=false;ssl.startHandshake();control=ssl;input=ssl.inputStream.bufferedReader();output=ssl.outputStream.bufferedWriter()
                    }
                    "USER"->reply("331 Password");"PASS"->reply("230 Logged in");"SYST"->reply("215 UNIX Type: L8")
                    "TYPE","OPTS","PBSZ","PROT"->reply("200 OK")
                    "FEAT"->{reply("211-Features");reply(" UTF8");reply(" MLST type*;size*;modify*;");reply("211 End")}
                    "PWD"->reply("257 \"/\"");"CWD"->reply("250 Directory")
                    "PASV","EPSV"->{data?.close();data=ServerSocket(0,2,java.net.InetAddress.getByName("127.0.0.1"));val p=data.localPort;if(cmd=="EPSV")reply("229 Entering Extended Passive Mode (|||$p|)")else reply("227 Entering Passive Mode (127,0,0,1,${p/256},${p%256})")}
                    "MLSD","LIST"->{reply("150 Listing");data!!.accept().use { d -> d.getOutputStream().bufferedWriter().use { w -> files.forEach{(name,bytes)->w.write("type=file;size=${bytes.size};modify=20261208000000; $name\r\n")};dirs.forEach { w.write("type=dir;modify=20261208000000; $it\r\n") } } };reply("226 Complete")}
                    "RETR"->{val bytes=files[arg];if(bytes==null)reply("550 Missing")else{reply("150 Data");data!!.accept().use{d->runCatching{d.outputStream.write(bytes,offset,bytes.size-offset)}};offset=0;reply("226 Complete")}}
                    "REST"->{offset=arg.toInt();reply("350 Restart")}
                    "STOR"->{reply("150 Upload");data!!.accept().use{files[arg]=it.inputStream.readBytes()};reply("226 Complete")}
                    "RNFR"->{from=arg;reply("350 Rename")};"RNTO"->{files[arg]=files.remove(from)!!;reply("250 Renamed")}
                    "DELE"->{files.remove(arg);reply("250 Deleted")};"MKD"->{dirs.add(arg);reply("257 Created")}
                    "QUIT"->{reply("221 Bye");break};else->reply("502 Unsupported")
                }
            } } finally { data?.close();runCatching{control.close()} }
        }
        override fun close(){listener.close();executor.shutdownNow()}
    }
    @Test fun passiveFtpTransfersUnicodeNamesAndStreamsFromOffsetWithoutOverwritingExistingFiles() {
        Fixture().use { server ->
            val bytes=ByteArray(600000){(it%251).toByte()};server.files["한글 file.bin"]=bytes
            val client=NetworkEndpoint.create("ftp://127.0.0.1:${server.listener.localPort}/","test","fixture")
            val item=client.list(client.root).single()
            assertEquals("한글 file.bin",item.name)
            val output=ByteArrayOutputStream();client.download(item,output);assertArrayEquals(bytes,output.toByteArray())
            val media=client.prepareMedia(item,"video/mp4");assertArrayEquals(bytes.copyOfRange(500000,500100),media.read(500000,100))
            client.upload(client.root,"copy.bin",bytes.size.toLong(),{ByteArrayInputStream(bytes)})
            assertArrayEquals(bytes,server.files["copy.bin"])
            assertTrue(runCatching{client.upload(client.root,"copy.bin",0,{ByteArrayInputStream(byteArrayOf())})}.exceptionOrNull() is DavNameConflictException)
            client.createFolder(client.root,"new folder");assertTrue("new folder" in server.dirs)
            assertFalse(server.files.keys.any{it.startsWith(".filepocket-")})
        }
    }
    @Test fun explicitTlsRejectsAnUntrustedCertificateBeforeSendingCredentials() {
        Fixture(true).use { server ->
            val client=NetworkEndpoint.create("ftps://127.0.0.1:${server.listener.localPort}/","test","fixture")
            assertTrue(runCatching{client.list(client.root)}.isFailure)
            assertTrue(server.commands.contains("AUTH"));assertFalse(server.commands.contains("USER"));assertFalse(server.commands.contains("PASS"))
        }
    }
}
