package dev.aich30.ollama

import io.ktor.client.*
import io.ktor.client.engine.cio.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.http.content.*
import io.ktor.utils.io.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.serialization.json.Json

class OllamaClient(private val baseUrl: String) {

    private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

    private val client = HttpClient(CIO) {
        engine {
            requestTimeout = 300_000
        }
    }

    suspend fun chat(request: OllamaChatRequest): OllamaChatResponse {
        val body = json.encodeToString(OllamaChatRequest.serializer(), request.copy(stream = false))
        val response = client.post("$baseUrl/api/chat") {
            setBody(TextContent(body, ContentType.Application.Json))
        }
        return json.decodeFromString(response.bodyAsText())
    }

    fun chatStream(request: OllamaChatRequest): Flow<OllamaChatResponse> = flow {
        val body = json.encodeToString(OllamaChatRequest.serializer(), request.copy(stream = true))
        client.preparePost("$baseUrl/api/chat") {
            setBody(TextContent(body, ContentType.Application.Json))
        }.execute { response ->
            val channel = response.bodyAsChannel()
            while (!channel.isClosedForRead) {
                val line = channel.readUTF8Line() ?: break
                if (line.isBlank()) continue
                val chunk = json.decodeFromString<OllamaChatResponse>(line)
                emit(chunk)
                if (chunk.done) break
            }
        }
    }

    suspend fun listModels(): OllamaTagsResponse {
        val response = client.get("$baseUrl/api/tags")
        return json.decodeFromString(response.bodyAsText())
    }

    suspend fun isHealthy(): Boolean {
        return try {
            client.get(baseUrl)
            true
        } catch (_: Exception) {
            false
        }
    }
}
