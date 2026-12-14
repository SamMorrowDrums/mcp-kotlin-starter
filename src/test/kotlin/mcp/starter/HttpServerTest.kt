package mcp.starter

import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import java.net.URI
import java.net.http.HttpClient
import java.net.http.HttpRequest
import java.net.http.HttpResponse
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertTrue
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive

class HttpServerTest {
    @Test
    fun `streamable HTTP endpoint initializes a session and lists tools`() {
        val server = embeddedServer(CIO, host = "127.0.0.1", port = 0) { mcpHttpModule() }
        server.start(wait = false)
        try {
            val port = runBlocking { server.engine.resolvedConnectors().first().port }
            val endpoint = URI.create("http://localhost:$port$MCP_HTTP_PATH")
            val http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build()

            fun post(body: String, sessionId: String? = null): HttpResponse<String> {
                val request =
                    HttpRequest.newBuilder(endpoint)
                        .timeout(Duration.ofSeconds(10))
                        .header("Content-Type", "application/json")
                        .header("Accept", "application/json, text/event-stream")
                        .apply { sessionId?.let { header("Mcp-Session-Id", it) } }
                        .POST(HttpRequest.BodyPublishers.ofString(body))
                        .build()
                return http.send(request, HttpResponse.BodyHandlers.ofString())
            }

            val init =
                post(
                    """{"jsonrpc":"2.0","id":1,"method":"initialize","params":{"protocolVersion":"2025-11-25","capabilities":{},"clientInfo":{"name":"http-smoke","version":"1"}}}""",
                )
            assertEquals(200, init.statusCode(), init.body())
            val sessionId = assertNotNull(init.headers().firstValue("Mcp-Session-Id").orElse(null))
            val initResult = Json.parseToJsonElement(init.body()).jsonObject
            assertEquals(1, initResult.getValue("id").jsonPrimitive.int)
            assertTrue("result" in initResult, init.body())

            val initialized =
                post("""{"jsonrpc":"2.0","method":"notifications/initialized"}""", sessionId)
            assertEquals(202, initialized.statusCode(), initialized.body())

            val list = post("""{"jsonrpc":"2.0","id":2,"method":"tools/list"}""", sessionId)
            assertEquals(200, list.statusCode(), list.body())
            val tools =
                Json.parseToJsonElement(list.body())
                    .jsonObject
                    .getValue("result")
                    .jsonObject
                    .getValue("tools")
                    .jsonArray
                    .map { it.jsonObject.getValue("name").jsonPrimitive.content }
            assertTrue("hello" in tools, tools.toString())
        } finally {
            server.stop(gracePeriodMillis = 0, timeoutMillis = 2000)
        }
    }
}
