
package com.jarvis.mobile

import android.content.Context
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import com.google.ai.edge.litertlm.Conversation
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.withContext
import java.io.File
import java.util.concurrent.Executors

class AIEngine(context: Context) {

    private val appContext = context.applicationContext

    private val modelFile = File(
        appContext.filesDir,
        "jarvis-model.litertlm"
    )

    private val executor = Executors.newSingleThreadExecutor()
    private val dispatcher = executor.asCoroutineDispatcher()

    private var engine: Engine? = null
    private var conversation: Conversation? = null

    @Volatile
    private var closeRequested = false

    suspend fun initialize(): Boolean =
        withContext(dispatcher) {

            if (closeRequested) {
                return@withContext false
            }

            if (engine != null && conversation != null) {
                return@withContext true
            }

            if (!modelFile.isFile) {
                return@withContext false
            }

            val newEngine = Engine(
                EngineConfig(
                    modelPath = modelFile.absolutePath,
                    cacheDir = appContext.cacheDir.absolutePath
                )
            )

            var initialized = false

            try {
                newEngine.initialize()
                initialized = true

                val newConversation =
                    newEngine.createConversation()

                engine = newEngine
                conversation = newConversation

                true

            } catch (e: Exception) {

                if (initialized) {
                    runCatching {
                        newEngine.close()
                    }
                }

                false
            }
        }

    suspend fun ask(question: String): String =
        withContext(dispatcher) {

            if (closeRequested) {
                return@withContext "JARVIS is shutting down, sir."
            }

            try {
                val currentConversation = conversation
                    ?: return@withContext "AI model is not loaded, sir."

                currentConversation.sendMessage(question).toString()

            } catch (e: Exception) {
                "I encountered an AI processing error, sir."
            }
        }

    fun close() {
        if (closeRequested) return

        closeRequested = true

        executor.execute {

            conversation?.close()
            conversation = null

            engine?.close()
            engine = null

            dispatcher.close()
        }
    }

    fun isModelAvailable(): Boolean {
        return modelFile.isFile
    }
}
