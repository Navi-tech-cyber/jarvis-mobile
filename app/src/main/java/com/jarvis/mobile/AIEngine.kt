
package com.jarvis.mobile

import android.content.Context
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Conversation
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class AIEngine(context: Context) {

    private val modelFile = File(
        context.filesDir,
        "jarvis-model.litertlm"
    )

    private var engine: Engine? = null
    private var conversation: Conversation? = null

    suspend fun initialize(): Boolean =
        withContext(Dispatchers.IO) {
            try {
                if (!modelFile.exists()) {
                    return@withContext false
                }

                val config = EngineConfig(
                    modelPath = modelFile.absolutePath
                )

                val newEngine = Engine(config)
                newEngine.initialize()

                engine = newEngine
                conversation = newEngine.createConversation()

                true
            } catch (e: Exception) {
                false
            }
        }

    suspend fun ask(question: String): String =
        withContext(Dispatchers.IO) {
            try {
                val currentConversation = conversation
                    ?: return@withContext "AI model is not loaded, sir."

                currentConversation.sendMessage(question).toString()
            } catch (e: Exception) {
                "I encountered an AI processing error, sir."
            }
        }

    fun close() {
        conversation?.close()
        conversation = null

        engine?.close()
        engine = null
    }

    fun isModelAvailable(): Boolean {
        return modelFile.exists()
    }
}
