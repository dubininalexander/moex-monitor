package com.moexmonitor.app.testing

import com.moexmonitor.app.data.api.moex.MoexApiInterface
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Before

/**
 * Base class for deterministic MOEX API tests.
 *
 * Every test gets a local MockWebServer and a Retrofit client pointed at it,
 * so no real network access or Ministry TLS certificates are required.
 */
abstract class MoexMockWebServerTest {
    protected lateinit var server: MockWebServer
    protected lateinit var apiService: MoexApiInterface

    @Before
    fun startMockServer() {
        server = MockWebServer()
        server.start()
        apiService = MoexTestApiFactory.createApiService(server.url("/").toString())
    }

    @After
    fun stopMockServer() {
        if (::server.isInitialized) {
            server.shutdown()
        }
    }

    protected fun enqueueFixture(name: String, responseCode: Int = 200) {
        val fixture = checkNotNull(
            javaClass.classLoader?.getResourceAsStream("fixtures/moex/$name"),
        ) {
            "MOEX fixture not found in test resources: fixtures/moex/$name"
        }.bufferedReader().use { it.readText() }

        enqueueJson(fixture, responseCode)
    }

    protected fun enqueueJson(body: String, responseCode: Int = 200) {
        server.enqueue(
            MockResponse()
                .setResponseCode(responseCode)
                .setHeader("Content-Type", "application/json; charset=utf-8")
                .setBody(body),
        )
    }

    protected fun takeRequestPath(): String {
        val request = checkNotNull(server.takeRequest()) {
            "Expected a request to the mock server, but none was recorded"
        }
        return checkNotNull(request.path) { "Recorded request has no path" }
    }
}
