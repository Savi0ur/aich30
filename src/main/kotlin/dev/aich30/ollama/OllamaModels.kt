package dev.aich30.ollama

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class OllamaChatRequest(
    val model: String,
    val messages: List<OllamaMessage>,
    val stream: Boolean = false,
    val options: OllamaOptions? = null,
)

@Serializable
data class OllamaMessage(
    val role: String,
    val content: String,
)

@Serializable
data class OllamaOptions(
    val temperature: Double? = null,
    @SerialName("num_predict") val numPredict: Int? = null,
)

@Serializable
data class OllamaChatResponse(
    val model: String = "",
    val message: OllamaMessage = OllamaMessage("assistant", ""),
    val done: Boolean = false,
    @SerialName("prompt_eval_count") val promptEvalCount: Int? = null,
    @SerialName("eval_count") val evalCount: Int? = null,
)

@Serializable
data class OllamaTagsResponse(
    val models: List<OllamaModelInfo> = emptyList(),
)

@Serializable
data class OllamaModelInfo(
    val name: String,
    val model: String = "",
)
