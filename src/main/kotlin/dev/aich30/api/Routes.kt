package dev.aich30.api

import dev.aich30.ollama.OllamaClient
import dev.aich30.service.ChatService
import io.ktor.http.*
import io.ktor.server.request.*
import io.ktor.server.response.*
import io.ktor.server.routing.*
import io.ktor.utils.io.*
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val json = Json { encodeDefaults = false }

fun Route.chatRoutes(chatService: ChatService, ollamaClient: OllamaClient) {

    get("/health") {
        val healthy = ollamaClient.isHealthy()
        if (healthy) {
            call.respond(mapOf("status" to "ok"))
        } else {
            call.respond(HttpStatusCode.ServiceUnavailable, mapOf("status" to "ollama unavailable"))
        }
    }

    get("/v1/models") {
        val tags = ollamaClient.listModels()
        val response = ModelListResponse(
            data = tags.models.map { ModelInfo(id = it.name) }
        )
        call.respond(response)
    }

    post("/v1/chat/completions") {
        val request = call.receive<ChatCompletionRequest>()

        if (request.stream) {
            call.respondBytesWriter(contentType = ContentType.Text.EventStream) {
                chatService.completeStream(request).collect { chunk ->
                    val chunkResponse = ChatCompletionResponse(
                        id = chunk.id,
                        `object` = "chat.completion.chunk",
                        created = System.currentTimeMillis() / 1000,
                        model = chunk.model,
                        choices = listOf(
                            Choice(
                                delta = DeltaContent(content = chunk.content),
                                finishReason = chunk.finishReason,
                            )
                        ),
                    )
                    val line = "data: ${json.encodeToString(chunkResponse)}\n\n"
                    val bytes = line.toByteArray(Charsets.UTF_8)
                    writeFully(bytes)
                    flush()
                }
                val doneBytes = "data: [DONE]\n\n".toByteArray(Charsets.UTF_8)
                writeFully(doneBytes)
                flush()
            }
        } else {
            val response = chatService.complete(request)
            call.respond(response)
        }
    }
}
