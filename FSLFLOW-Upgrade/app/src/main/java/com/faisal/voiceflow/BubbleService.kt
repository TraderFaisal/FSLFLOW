package com.faisal.voiceflow

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.IBinder
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.ImageView
import android.widget.Toast
import kotlin.math.abs

class BubbleService : Service() {
    private var bubble: ImageView? = null
    private var recognizer: SpeechRecognizer? = null
    private var language = "bn-BD"
    private var listening = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        language = intent?.getStringExtra(EXTRA_LANGUAGE) ?: language
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL, "FSL Flow", NotificationManager.IMPORTANCE_LOW))
        val stopIntent = PendingIntent.getService(
            this, 10, Intent(this, BubbleService::class.java).setAction(ACTION_STOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notification = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("FSL Flow is active")
            .setContentText("Tap the floating mic to dictate. Use Stop to close.")
            .setOngoing(true)
            .addAction(Notification.Action.Builder(null, "Stop", stopIntent).build())
            .build()
        startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        if (bubble == null) showBubble()
        return START_NOT_STICKY
    }

    private fun showBubble() {
        val wm = getSystemService(WindowManager::class.java)
        val size = (62 * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(
            size, size, WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; x = 18; y = 360 }
        val view = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_btn_speak_now)
            setPadding(size / 5, size / 5, size / 5, size / 5)
            contentDescription = "FSL Flow microphone. Tap to start or stop dictation."
        }
        var downX = 0f
        var downY = 0f
        var originX = 0
        var originY = 0
        var moved = false
        view.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    downX = event.rawX; downY = event.rawY
                    originX = params.x; originY = params.y; moved = false
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = event.rawX - downX
                    val dy = event.rawY - downY
                    if (abs(dx) > 10 || abs(dy) > 10) moved = true
                    if (moved) {
                        params.x = originX + dx.toInt()
                        params.y = originY + dy.toInt()
                        runCatching { wm.updateViewLayout(view, params) }
                    }
                }
                MotionEvent.ACTION_UP -> if (!moved) toggleListening()
            }
            true
        }
        bubble = view
        paintIdle()
        wm.addView(view, params)
    }

    private fun paint(color: Int) {
        bubble?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL
            setColor(color)
            setStroke((3 * resources.displayMetrics.density).toInt(), Color.parseColor("#53F28B"))
        }
    }

    private fun paintIdle() = paint(Color.rgb(12, 24, 30))
    private fun toggleListening() {
        if (listening) {
            paint(Color.rgb(155, 105, 20))
            recognizer?.stopListening()
            return
        }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) {
            Toast.makeText(this, "No speech recognition service is available.", Toast.LENGTH_LONG).show()
            return
        }
        val current = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = current
        listening = true
        paint(Color.RED)
        current.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) { paint(Color.RED) }
            override fun onBeginningOfSpeech() { paint(Color.RED) }
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() { paint(Color.rgb(155, 105, 20)) }
            override fun onError(error: Int) {
                if (recognizer === current) finish("Speech recognition error ($error). Tap to try again.")
            }
            override fun onResults(results: Bundle?) {
                if (recognizer !== current) return
                val spoken = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                if (spoken.isNullOrBlank()) {
                    finish("No speech detected.")
                } else {
                    val result = InsertService.instance?.insert(spoken) ?: "Enable FSL Flow Accessibility first."
                    finish(result)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {}
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })
        val request = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, language)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
        }
        runCatching { current.startListening(request) }.onFailure {
            finish("Could not start speech recognition.")
        }
    }

    private fun finish(message: String) {
        val old = recognizer
        recognizer = null
        listening = false
        runCatching { old?.cancel() }
        runCatching { old?.destroy() }
        paintIdle()
        Toast.makeText(this, message, Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        val old = recognizer
        recognizer = null
        listening = false
        runCatching { old?.cancel() }
        runCatching { old?.destroy() }
        bubble?.let { view -> runCatching { getSystemService(WindowManager::class.java).removeView(view) } }
        bubble = null
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL = "fsl_flow_voice"
        private const val NOTIFICATION_ID = 41
        private const val ACTION_STOP = "com.faisal.voiceflow.STOP"
        private const val EXTRA_LANGUAGE = "lang"
    }
}
