package com.tini.ai

import com.sun.net.httpserver.HttpServer
import kotlinx.serialization.json.JsonPrimitive
import java.net.InetSocketAddress

/** Sahte zihin: gelen istekleri saklar, sıradaki cevabı akıtır. */
class SahteSunucu(vararg cevaplar: String) : AutoCloseable {
    val gelen = java.util.Collections.synchronizedList(ArrayList<String>())
    private val sira = java.util.concurrent.LinkedBlockingQueue(cevaplar.toList())
    private val s = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0).apply {
        createContext("/v1/chat/completions") { x ->
            gelen += x.requestBody.readBytes().decodeToString()
            val c = sira.poll() ?: "?"
            x.sendResponseHeaders(200, 0)
            x.responseBody.use { y ->
                for (p in c.chunked(7)) y.write("data: {\"choices\":[{\"delta\":{\"content\":${JsonPrimitive(p)}}}]}\n\n".toByteArray())
                y.write("data: [DONE]\n\n".toByteArray())
            }
        }
        start()
    }
    fun adres(goz: Boolean) = MotorAdresi("http://127.0.0.1:${s.address.port}", "x", "gemma", goz)
    override fun close() = s.stop(0)
}
