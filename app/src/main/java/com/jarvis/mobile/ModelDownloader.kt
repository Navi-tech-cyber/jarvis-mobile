package com.jarvis.mobile

import android.content.Context
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

class ModelDownloader(context: Context) {

    private val appContext = context.applicationContext

    companion object {
        private const val MODEL_URL =
            "https://huggingface.co/litert-community/Qwen3-0.6B/resolve/main/Qwen3-0.6B.litertlm"

        private const val MODEL_SIZE = 613722264L

        private const val MODEL_SHA256 =
            "c5f39b4191926786c3e6668b62af4d6eb15248dfc7a5348252a9b406f33f2108"
    }

    fun download(onProgress: (Int) -> Unit): String? {

        val destination = File(
            appContext.filesDir,
            "jarvis-model.litertlm"
        )

        val temporary = File(
            appContext.filesDir,
            "jarvis-model.download"
        )

        var connection: HttpURLConnection? = null

        return try {

            temporary.delete()

            connection = URL(MODEL_URL)
                .openConnection() as HttpURLConnection

            connection.connectTimeout = 30000
            connection.readTimeout = 180000
            connection.instanceFollowRedirects = true
            connection.setRequestProperty(
                "User-Agent",
                "JARVIS-Android"
            )

            connection.connect()

            if (connection.responseCode != 200) {
                throw Exception("Download server error.")
            }

            val digest = MessageDigest.getInstance("SHA-256")
            var downloaded = 0L
            var lastProgress = -1

            connection.inputStream.use { input ->

                FileOutputStream(temporary).use { output ->

                    val buffer = ByteArray(65536)

                    while (true) {

                        val count = input.read(buffer)

                        if (count == -1) break

                        output.write(buffer, 0, count)
                        digest.update(buffer, 0, count)

                        downloaded += count

                        val progress =
                            ((downloaded * 100) / MODEL_SIZE)
                                .toInt()
                                .coerceIn(0, 100)

                        if (progress != lastProgress) {
                            lastProgress = progress
                            onProgress(progress)
                        }
                    }
                }
            }

            if (downloaded != MODEL_SIZE) {
                throw Exception("Downloaded file has an incorrect size.")
            }

            val actualHash = digest.digest()
                .joinToString("") {
                    "%02x".format(it)
                }

            if (actualHash != MODEL_SHA256) {
                throw Exception("Model integrity check failed.")
            }

            if (destination.exists() && !destination.delete()) {
                throw Exception("Could not replace the previous model.")
            }

            if (!temporary.renameTo(destination)) {
                throw Exception("Could not save the downloaded model.")
            }

            onProgress(100)
            null

        } catch (e: Exception) {

            temporary.delete()
            e.message ?: "Model download failed."

        } finally {
            connection?.disconnect()
        }
    }
}
