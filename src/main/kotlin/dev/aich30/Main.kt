package dev.aich30

import dev.aich30.api.chatRoutes
import dev.aich30.config.AppConfig
import dev.aich30.ollama.OllamaClient
import dev.aich30.service.ChatService
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.application.*
import io.ktor.server.engine.*
import io.ktor.server.netty.*
import io.ktor.server.plugins.contentnegotiation.*
import io.ktor.server.plugins.cors.routing.*
import io.ktor.server.plugins.statuspages.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import kotlinx.serialization.json.Json

fun main() {
    val config = AppConfig()
    val ollamaClient = OllamaClient(config.ollamaUrl)
    val chatService = ChatService(ollamaClient, config.defaultModel)

    println("Starting aich30 on port ${config.port}")
    println("Ollama URL: ${config.ollamaUrl}")
    println("Default model: ${config.defaultModel}")

    embeddedServer(Netty, port = config.port) {
        install(ContentNegotiation) {
            json(Json {
                ignoreUnknownKeys = true
                encodeDefaults = true
            })
        }
        install(CORS) {
            anyHost()
            allowMethod(HttpMethod.Post)
            allowMethod(HttpMethod.Get)
            allowMethod(HttpMethod.Options)
            allowHeader(HttpHeaders.ContentType)
            allowHeader(HttpHeaders.Authorization)
        }
        install(StatusPages) {
            exception<Throwable> { call, cause ->
                call.respond(
                    HttpStatusCode.InternalServerError,
                    mapOf("error" to (cause.message ?: "Internal server error"))
                )
            }
        }
        routing {
            chatRoutes(chatService, ollamaClient)
        }
    }.start(wait = true)
}
