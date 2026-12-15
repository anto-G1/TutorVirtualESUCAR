package cl.duoc.tutorvirtual.cloud

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.runBlocking
import org.junit.Assert.*
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class ManagementHttpTest {
    @Test fun calendarAndFaqAcceptMixedJsonBodies() {
        val server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        val calls = java.util.Collections.synchronizedList(mutableListOf<String>())
        server.createContext("/") { request ->
            val body = request.requestBody.bufferedReader().use { it.readText() }
            calls.add("${request.requestMethod} ${request.requestURI.path} $body")
            val response = (if (request.requestURI.path.endsWith("eft_manage_faq")) "true" else "[]").toByteArray()
            request.responseHeaders.add("Content-Type", "application/json")
            request.sendResponseHeaders(200, response.size.toLong())
            request.responseBody.use { it.write(response) }
        }
        server.start()
        try {
            val api = Retrofit.Builder().baseUrl("http://127.0.0.1:${server.address.port}/")
                .addConverterFactory(GsonConverterFactory.create()).build().create(EsucarApi::class.java)
            val event = mapOf("title" to "Ensayo", "academic_year" to 2026)
            runBlocking {
                api.createEvent("key", "Bearer test", event)
                api.updateEvent("key", "Bearer test", "eq.1", event)
                assertTrue(api.writeFaq("key", "Bearer test", mapOf("id" to 1, "active" to true)))
            }
            assertEquals(listOf("POST", "PATCH", "POST"), calls.map { it.substringBefore(" ") })
            assertTrue(calls.take(2).all { it.contains("\"academic_year\":2026") })
            assertTrue(calls.last().contains("\"active\":true"))
        } finally {
            server.stop(0)
        }
    }
}
