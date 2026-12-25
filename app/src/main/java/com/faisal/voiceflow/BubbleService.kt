package com.faisal.voiceflow

import android.app.*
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
import android.view.*
import android.widget.ImageView
import android.widget.Toast
import kotlin.math.abs

class BubbleService : Service() {
    private var bubble: ImageView? = null
    private var recognizer: SpeechRecognizer? = null
    private var language = "bn-BD"
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent == null || intent.action == "stop") { stopSelf(); return START_NOT_STICKY }
        language = intent.getStringExtra("lang") ?: language
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel("vf", "Voice Flow", NotificationManager.IMPORTANCE_LOW))
        val stop = PendingIntent.getService(this, 0,
            Intent(this, BubbleService::class.java).setAction("stop"), PendingIntent.FLAG_IMMUTABLE)
        val note = Notification.Builder(this, "vf")
            .setSmallIcon(android.R.drawable.ic_btn_speak_now)
            .setContentTitle("VOICE FLOW চালু আছে")
            .addAction(Notification.Action.Builder(null, "বন্ধ করুন", stop).build())
            .build()
        startForeground(1, note, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        if (bubble == null) showBubble()
        return START_NOT_STICKY
    }

    private fun showBubble() {
        val wm = getSystemService(WindowManager::class.java)
        val size = (60 * resources.displayMetrics.density).toInt()
        val params = WindowManager.LayoutParams(size, size,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP or Gravity.START; y = 400 }
        val view = ImageView(this).apply {
            setImageResource(android.R.drawable.ic_btn_speak_now)
            setPadding(size / 5, size / 5, size / 5, size / 5)
        }
        var downX = 0f; var downY = 0f; var x = 0; var y = 0; var moved = false
        view.setOnTouchListener { _, e ->
            when (e.action) {
                MotionEvent.ACTION_DOWN -> { downX = e.rawX; downY = e.rawY; x = params.x; y = params.y; moved = false }
                MotionEvent.ACTION_MOVE -> {
                    val dx = e.rawX - downX; val dy = e.rawY - downY
                    if (abs(dx) > 16 || abs(dy) > 16) moved = true
                    if (moved) { params.x = x + dx.toInt(); params.y = y + dy.toInt(); wm.updateViewLayout(view, params) }
                }
                MotionEvent.ACTION_UP -> if (!moved) toggle()
            }
            true
        }
        bubble = view
        paint(Color.BLACK)
        wm.addView(view, params)
    }

    private fun paint(color: Int) {
        bubble?.background = GradientDrawable().apply {
            shape = GradientDrawable.OVAL; setColor(color); setStroke(6, Color.parseColor("#39FF14"))
        }
    }

    private fun toggle() {
        recognizer?.let { it.stopListening(); paint(Color.parseColor("#B8860B")); return }
        if (!SpeechRecognizer.isRecognitionAvailable(this)) return finishSession("স্পিচ রিকগনিশন পাওয়া যায়নি")
        val r = SpeechRecognizer.createSpeechRecognizer(this)
        recognizer = r
        r.setRecognitionListener(object : RecognitionListener {
            override fun onResults(results: Bundle) {
                if (recognizer !== r) return
                val spoken = results.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)?.firstOrNull()
                finishSession(if (spoken.isNullOrBlank()) "কিছু শোনা যায়নি"
                    else InsertService.instance?.insert(spoken) ?: "Accessibility চালু করুন")
            }
            override fun onError(error: Int) { if (recognizer === r) finishSession("শোনা যায়নি (কোড $error)") }
            override fun onReadyForSpeech(p: Bundle?) = paint(Color.RED)
            override fun onEndOfSpeech() = paint(Color.parseColor("#B8860B"))
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(v: Float) {}
            override fun onBufferReceived(b: ByteArray?) {}
            override fun onPartialResults(b: Bundle?) {}
            override fun onEvent(t: Int, b: Bundle?) {}
        })
        r.startListening(Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            .putExtra(RecognizerIntent.EXTRA_LANGUAGE, language))
    }

    private fun finishSession(message: String) {
        recognizer?.destroy(); recognizer = null
        paint(Color.BLACK)
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
    }

    override fun onDestroy() {
        recognizer?.destroy(); recognizer = null
        bubble?.let { getSystemService(WindowManager::class.java).removeView(it) }
        bubble = null
    }
}
