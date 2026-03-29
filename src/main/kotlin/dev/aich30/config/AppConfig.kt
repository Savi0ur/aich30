package dev.aich30.config

data class AppConfig(
    val port: Int = System.getenv("PORT")?.toIntOrNull() ?: 8080,
    val ollamaUrl: String = System.getenv("OLLAMA_URL") ?: "http://localhost:11434",
    val defaultModel: String = System.getenv("MODEL") ?: "qwen2.5:1.5b",
)
