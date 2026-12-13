package cl.duoc.tutorvirtual.cloud

import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.runBlocking
import org.junit.Test
import org.junit.Assert.*
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory

class AuthHttpTest {
    @Test fun registrationAndRecoveryUseTheCorrectHttpContract() {
        val server=HttpServer.create(InetSocketAddress("127.0.0.1",0),0)
        val calls=java.util.Collections.synchronizedList(mutableListOf<List<String>>())
        server.createContext("/") { request ->
            val body=request.requestBody.bufferedReader().use {it.readText()}
            calls.add(listOf(request.requestMethod,request.requestURI.path,body,
                request.requestHeaders.getFirst("Authorization").orEmpty(),request.requestHeaders.getFirst("apikey").orEmpty()))
            val answer=if(request.requestURI.path.endsWith("/verify"))
                """{"access_token":"test-token","refresh_token":"test-refresh","expires_in":3600,"user":{"id":"demo"}}"""
                else "{}"
            request.sendResponseHeaders(200,answer.length.toLong())
            request.responseBody.use {it.write(answer.toByteArray())}
        }
        server.start()
        try {
            val api=Retrofit.Builder().baseUrl("http://127.0.0.1:${server.address.port}/")
                .addConverterFactory(GsonConverterFactory.create()).build().create(EsucarApi::class.java)
            val store=object:SessionStore {
                override fun load():StoredSession?=null
                override fun save(session:StoredSession)=error("No debe persistir la sesión temporal")
                override fun clear()=Unit
            }
            val repo=EsucarRepository(store,api,"public-key")
            runBlocking {
                for(mode in listOf(Access.REGISTER,Access.CONFIRM,Access.RECOVER,Access.RESET))
                    repo.account(mode,"test@example.invalid","Test-example-99","123456")
            }
            assertEquals(listOf("signup","verify","recover","verify","user"),calls.map{it[1].substringAfterLast('/')})
            assertTrue(calls.all{it[4]=="public-key"})
            assertTrue(calls[1][2].contains("signup"))
            assertFalse(calls[2][2].contains("password"))
            assertTrue(calls[3][2].contains("recovery"))
            assertEquals("PUT",calls.last()[0])
            assertEquals("Bearer test-token",calls.last()[3])
            assertTrue(calls.last()[2].contains("password"))
        } finally { server.stop(0) }
    }
}
