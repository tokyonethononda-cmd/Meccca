package com.example.jarvis

import android.content.Context
import com.google.ai.edge.litertlm.*
import java.io.File

class Brain(private val context: Context) {
    val modelFile = File(context.filesDir, "model.litertlm")
    private var engine: Engine? = null

    fun load() {
        if (engine != null) return
        engine = try {
            start(Backend.GPU())
        } catch (e: Exception) {
            start(Backend.CPU())
        }
    }

    private fun start(backend: Backend): Engine {
        val config = EngineConfig(
            modelPath = modelFile.absolutePath,
            backend = backend,
            cacheDir = context.cacheDir.path
        )
        return Engine(config).also { it.initialize() }
    }

    fun ask(question: String): String {
        val current = engine ?: return "My brain isn't loaded yet."
        val setup = ConversationConfig(
            systemInstruction = Contents.of(
                "You are Jarvis. Answer in one or two short sentences, no markdown."
            )
        )
        return current.createConversation(setup).use { chat ->
            chat.sendMessage("$question /no_think").toString()
                .replace(Regex("(?s)<think>.*?</think>"), "")
                .trim()
        }
    }

    fun close() {
        engine?.close()
        engine = null
    }
}
