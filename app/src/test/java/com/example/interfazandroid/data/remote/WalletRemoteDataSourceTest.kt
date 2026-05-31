package com.example.interfazandroid.data.remote

import com.sun.net.httpserver.HttpExchange
import com.sun.net.httpserver.HttpServer
import java.net.InetSocketAddress
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class WalletRemoteDataSourceTest {
    private lateinit var server: HttpServer
    private lateinit var dataSource: WalletRemoteDataSource

    @Before
    fun setUp() {
        server = HttpServer.create(InetSocketAddress("127.0.0.1", 0), 0)
        server.createContext("/api/auth/login") { exchange ->
            exchange.respondJson(
                """
                {
                  "user": {
                    "id": 1,
                    "firstName": "Valentina",
                    "lastName": "Alvarez",
                    "email": "valentina@alke.cl"
                  },
                  "accessToken": "token-test"
                }
                """.trimIndent()
            )
        }
        server.createContext("/api/users/1/dashboard") { exchange ->
            val auth = exchange.requestHeaders.getFirst("Authorization").orEmpty()
            val status = if (auth == "Bearer token-test") 200 else 401
            exchange.respondJson(
                """
                {
                  "user": {
                    "id": 1,
                    "firstName": "Valentina",
                    "lastName": "Alvarez",
                    "email": "valentina@alke.cl",
                    "balance_clp": "124500.00"
                  },
                  "transactions": [
                    {
                      "id": 7,
                      "type": "DEPOSIT",
                      "amount_clp": "124500.00",
                      "note": "Saldo inicial",
                      "sender_name": "",
                      "receiver_name": "Valentina Alvarez",
                      "created_at": "2026-05-25T10:00:00.000Z"
                    }
                  ]
                }
                """.trimIndent(),
                status
            )
        }
        server.start()
        val baseUrl = "http://127.0.0.1:${server.address.port}/api/"
        dataSource = WalletRemoteDataSource(RetrofitWalletClient.createServices(listOf(baseUrl)))
    }

    @After
    fun tearDown() {
        server.stop(0)
    }

    @Test
    fun retrofitLoginMapsSessionResponse() = runTest {
        val session = dataSource.login("valentina@alke.cl", "123456")

        assertEquals(1, session.id)
        assertEquals("Valentina", session.firstName)
        assertEquals("token-test", session.accessToken)
    }

    @Test
    fun retrofitDashboardMapsBalanceAndTransactions() = runTest {
        val session = dataSource.login("valentina@alke.cl", "123456")
        val dashboard = dataSource.dashboard(session)

        assertEquals(124500L, dashboard.balance)
        assertEquals(1, dashboard.transactions.size)
        assertTrue(dashboard.transactions.first().amount > 0)
    }

    private fun HttpExchange.respondJson(body: String, status: Int = 200) {
        responseHeaders.add("Content-Type", "application/json")
        val bytes = body.toByteArray(Charsets.UTF_8)
        sendResponseHeaders(status, bytes.size.toLong())
        responseBody.use { it.write(bytes) }
    }
}
