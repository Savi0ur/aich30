package dev.aich30.service

import dev.aich30.api.*
import dev.aich30.ollama.*
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.util.UUID

class ChatService(
    private val ollamaClient: OllamaClient,
    private val defaultModel: String,
) {

    suspend fun complete(request: ChatCompletionRequest): ChatCompletionResponse {
        val ollamaRequest = toOllamaRequest(request)
        val ollamaResponse = ollamaClient.chat(ollamaRequest)
        val id = generateId()
        return ChatCompletionResponse(
            id = id,
            created = System.currentTimeMillis() / 1000,
            model = ollamaRequest.model,
            choices = listOf(
                Choice(
                    message = ChatMessage(
                        role = ollamaResponse.message.role,
                        content = ollamaResponse.message.content,
                    ),
                    finishReason = "stop",
                )
            ),
            usage = Usage(
                promptTokens = ollamaResponse.promptEvalCount ?: 0,
                completionTokens = ollamaResponse.evalCount ?: 0,
                totalTokens = (ollamaResponse.promptEvalCount ?: 0) + (ollamaResponse.evalCount ?: 0),
            ),
        )
    }

    fun completeStream(request: ChatCompletionRequest): Flow<ChatCompletionChunkWrapper> {
        val ollamaRequest = toOllamaRequest(request)
        val id = generateId()
        val model = ollamaRequest.model

        return ollamaClient.chatStream(ollamaRequest).map { chunk ->
            ChatCompletionChunkWrapper(
                id = id,
                model = model,
                content = chunk.message.content,
                done = chunk.done,
                finishReason = if (chunk.done) "stop" else null,
            )
        }
    }

    private fun toOllamaRequest(request: ChatCompletionRequest): OllamaChatRequest {
        return OllamaChatRequest(
            model = request.model ?: defaultModel,
            messages = request.messages.map { OllamaMessage(it.role, it.content) },
            options = OllamaOptions(
                temperature = request.temperature,
                numPredict = request.maxTokens,
            ),
        )
    }

    private fun generateId(): String = "chatcmpl-${UUID.randomUUID()}"
}

data class ChatCompletionChunkWrapper(
    val id: String,
    val model: String,
    val content: String,
    val done: Boolean,
    val finishReason: String?,
)
