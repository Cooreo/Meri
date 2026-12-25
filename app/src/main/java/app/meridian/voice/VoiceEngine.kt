package app.meridian.voice

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import java.util.Locale
import java.util.UUID

class VoiceEngine(context: Context) {
    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())
    private var tts: TextToSpeech? = null
    private var ready = false
    private var disposed = false
    private var pendingLine: String? = null
    private var pendingCallbacks: Callbacks? = null

    interface Callbacks {
        fun onSpeechState(speaking: Boolean, pulse: Float)
        fun onFinished()
    }

    fun speak(text: String, muted: Boolean, callbacks: Callbacks) {
        stop()
        if (muted) {
            callbacks.onSpeechState(speaking = true, pulse = 0.45f)
            return
        }
        pendingLine = text
        pendingCallbacks = callbacks
        if (tts == null) {
            try {
                tts = TextToSpeech(appContext) { status ->
                    if (disposed) return@TextToSpeech
                    if (status == TextToSpeech.SUCCESS) {
                        val engine = tts
                        val langResult = engine?.setLanguage(Locale.ENGLISH)
                        ready = langResult != TextToSpeech.LANG_MISSING_DATA &&
                            langResult != TextToSpeech.LANG_NOT_SUPPORTED
                        engine?.setSpeechRate(0.96f)
                        engine?.setPitch(1.0f)
                        attachListener(engine)
                        val queued = pendingLine
                        val cb = pendingCallbacks
                        if (ready && queued != null && cb != null) {
                            deliver(queued, cb)
                        } else {
                            mainHandler.post { cb?.onSpeechState(speaking = true, pulse = 0.42f) }
                        }
                    } else {
                        ready = false
                        val cb = pendingCallbacks
                        mainHandler.post { cb?.onSpeechState(speaking = true, pulse = 0.42f) }
                    }
                }
            } catch (_: Throwable) {
                ready = false
                callbacks.onSpeechState(speaking = true, pulse = 0.42f)
            }
        } else if (ready) {
            deliver(text, callbacks)
        } else {
            callbacks.onSpeechState(speaking = true, pulse = 0.42f)
        }
    }

    private fun attachListener(engine: TextToSpeech?) {
        engine?.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                val cb = pendingCallbacks ?: return
                mainHandler.post { cb.onSpeechState(speaking = true, pulse = 0.85f) }
            }

            override fun onDone(utteranceId: String?) {
                val cb = pendingCallbacks ?: return
                mainHandler.post {
                    cb.onSpeechState(speaking = false, pulse = 0f)
                    cb.onFinished()
                }
            }

            @Deprecated("Deprecated in Java")
            override fun onError(utteranceId: String?) {
                val cb = pendingCallbacks ?: return
                mainHandler.post {
                    cb.onSpeechState(speaking = false, pulse = 0f)
                    cb.onFinished()
                }
            }

            override fun onRangeStart(utteranceId: String?, start: Int, end: Int, frame: Int) {
                val cb = pendingCallbacks ?: return
                val energy = 0.55f + ((end - start).coerceIn(1, 10) / 10f) * 0.45f
                mainHandler.post { cb.onSpeechState(speaking = true, pulse = energy) }
            }
        })
    }

    private fun deliver(text: String, callbacks: Callbacks) {
        val utteranceId = UUID.randomUUID().toString()
        val result = try {
            tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
        } catch (_: Throwable) {
            TextToSpeech.ERROR
        }
        if (result == TextToSpeech.ERROR) {
            mainHandler.post { callbacks.onSpeechState(speaking = true, pulse = 0.42f) }
        }
    }

    fun stop() {
        pendingLine = null
        pendingCallbacks = null
        try {
            tts?.stop()
        } catch (_: Throwable) {
        }
    }

    fun release() {
        disposed = true
        stop()
        try {
            tts?.shutdown()
        } catch (_: Throwable) {
        }
        tts = null
    }
}
