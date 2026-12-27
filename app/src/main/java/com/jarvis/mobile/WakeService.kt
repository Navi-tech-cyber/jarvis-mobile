
package com.jarvis.mobile

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class WakeService : Service() {

    companion object {
        const val CHANNEL_ID = "jarvis_voice_channel"
        const val NOTIFICATION_ID = 101
        const val ACTION_START = "com.jarvis.mobile.START"
        const val ACTION_STOP = "com.jarvis.mobile.STOP"
    }

    private lateinit var voiceEngine: VoiceEngine
    private lateinit var speechEngine: SpeechEngine
    private lateinit var commandEngine: CommandEngine

    private val handler = Handler(Looper.getMainLooper())

    private var active = false
    private var errorRetries = 0

    override fun onCreate() {
        super.onCreate()

        createNotificationChannel()

        speechEngine = SpeechEngine(this)
        commandEngine = CommandEngine(this)

        voiceEngine = VoiceEngine(
            this,
            { result ->
                if (!active) return@VoiceEngine

                errorRetries = 0

                val response = commandEngine.execute(result)

                speechEngine.speak(response)

                updateNotification("Responding to your command")

                handler.postDelayed({
                    if (active) {
                        updateNotification("Listening for your command")
                        voiceEngine.listenAgain()
                    }
                }, 3500)
            },
            { error ->
                if (!active) return@VoiceEngine

                updateNotification(error)

                val temporaryError =
                    error.contains("did not catch", true) ||
                    error.contains("did not hear", true) ||
                    error.contains("disconnected", true)

                if (temporaryError && errorRetries < 3) {
                    errorRetries++

                    handler.postDelayed({
                        if (active) {
                            updateNotification("Listening again...")
                            voiceEngine.listenAgain()
                        }
                    }, 2000)
                }
            }
        )
    }

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int
    ): Int {

        when (intent?.action) {

            ACTION_STOP -> {
                stopAssistant()
                return START_NOT_STICKY
            }

            ACTION_START -> {
                startForeground(
                    NOTIFICATION_ID,
                    createNotification("Starting JARVIS...")
                )

                if (!active) {
                    active = true
                    errorRetries = 0

                    updateNotification("Listening for your command")
                    voiceEngine.startListening()
                }
            }

            else -> return START_NOT_STICKY
        }

        return START_NOT_STICKY
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "JARVIS Voice Assistant",
                NotificationManager.IMPORTANCE_LOW
            )

            channel.description =
                "Shows when JARVIS voice listening is active"

            val manager =
                getSystemService(NotificationManager::class.java)

            manager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(message: String): Notification {

        val stopIntent = Intent(this, WakeService::class.java).apply {
            action = ACTION_STOP
        }

        val pendingStop = PendingIntent.getService(
            this,
            1,
            stopIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or
                PendingIntent.FLAG_IMMUTABLE
        )

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        return builder
            .setContentTitle("J.A.R.V.I.S.")
            .setContentText(message)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setOngoing(true)
            .addAction(
                android.R.drawable.ic_media_pause,
                "STOP",
                pendingStop
            )
            .build()
    }

    private fun updateNotification(message: String) {
        if (!active) return

        val manager =
            getSystemService(NotificationManager::class.java)

        manager.notify(
            NOTIFICATION_ID,
            createNotification(message)
        )
    }

    private fun stopAssistant() {
        active = false

        handler.removeCallbacksAndMessages(null)

        if (::voiceEngine.isInitialized) {
            voiceEngine.stopListening()
        }

        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        active = false

        handler.removeCallbacksAndMessages(null)

        if (::voiceEngine.isInitialized) {
            voiceEngine.destroy()
        }

        if (::speechEngine.isInitialized) {
            speechEngine.destroy()
        }

        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }
}
