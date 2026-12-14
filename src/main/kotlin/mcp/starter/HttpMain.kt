/**
 * MCP Kotlin Starter - HTTP transport
 *
 * This entry point runs the MCP server using Streamable HTTP, suitable for remote/web deployment.
 *
 * @see https://modelcontextprotocol.io/
 */
package mcp.starter

import io.ktor.http.HttpMethod
import io.ktor.server.application.Application
import io.ktor.server.application.install
import io.ktor.server.cio.CIO
import io.ktor.server.engine.embeddedServer
import io.ktor.server.plugins.cors.routing.CORS
import io.modelcontextprotocol.kotlin.sdk.server.mcpStreamableHttp

const val MCP_HTTP_PATH = "/mcp"

/** Installs CORS and the MCP Streamable HTTP endpoint at [MCP_HTTP_PATH]. */
fun Application.mcpHttpModule() {
    install(CORS) {
        allowMethod(HttpMethod.Options)
        allowMethod(HttpMethod.Get)
        allowMethod(HttpMethod.Post)
        allowMethod(HttpMethod.Delete)
        allowHeader("Mcp-Session-Id")
        allowHeader("Mcp-Protocol-Version")
        allowHeader("Last-Event-ID")
        exposeHeader("Mcp-Session-Id")
        allowNonSimpleContentTypes = true
        anyHost()
    }
    mcpStreamableHttp(path = MCP_HTTP_PATH) { createServer() }
}

/** Main entry point for HTTP transport. */
fun main() {
    val port = System.getenv("PORT")?.toIntOrNull() ?: 3000

    println("Starting MCP HTTP server on port $port...")
    println("Streamable HTTP endpoint: http://localhost:$port$MCP_HTTP_PATH")

    embeddedServer(CIO, host = "0.0.0.0", port = port) { mcpHttpModule() }.start(wait = true)
}
