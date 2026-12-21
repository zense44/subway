package com.subwayglass.app.tts

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * 오픈이어 스피커 음성 안내 (한국어 TTS).
 *
 * 안경이 블루투스 A2DP 미디어 기기로 연결되면 폰의 미디어 스트림 TTS 가 안경의
 * 오픈이어 스피커로 들린다.
 */
class SpeechAnnouncer(context: Context) {
    private var tts: TextToSpeech? = null

    @Volatile
    private var isReady = false

    @Volatile
    private var enabled = true

    @Volatile
    private var speechRate = 1.0f

    private var pendingText: String? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.let { engine ->
                    runCatching {
                        val result = engine.setLanguage(Locale.KOREAN)
                        if (result == TextToSpeech.LANG_MISSING_DATA ||
                            result == TextToSpeech.LANG_NOT_SUPPORTED
                        ) {
                            engine.language = Locale.US
                        }
                        engine.setSpeechRate(speechRate)
                    }
                }
                isReady = true
                val queued = pendingText
                pendingText = null
                if (queued != null && enabled) speak(queued)
            }
        }
    }

    fun setEnabled(value: Boolean) {
        enabled = value
        if (!value) stop()
    }

    fun setSpeechRate(rate: Float) {
        speechRate = rate.coerceIn(0.5f, 2.0f)
        runCatching { tts?.setSpeechRate(speechRate) }
    }

    fun speak(text: String, flush: Boolean = true) {
        if (!enabled || text.isBlank()) return
        val engine = tts ?: return
        if (!isReady) {
            pendingText = text
            return
        }
        runCatching {
            engine.setSpeechRate(speechRate)
            val mode = if (flush) TextToSpeech.QUEUE_FLUSH else TextToSpeech.QUEUE_ADD
            engine.speak(text, mode, null, UTTERANCE_ID)
        }
    }

    /** 설정의 음성 켜기 여부와 관계없이 '음성 테스트' 버튼에서 한 번 읽어 준다. */
    fun speakTest(text: String) {
        if (text.isBlank()) return
        val engine = tts ?: return
        if (!isReady) {
            pendingText = text
            return
        }
        runCatching {
            engine.setSpeechRate(speechRate)
            engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, UTTERANCE_ID)
        }
    }

    fun stop() {
        runCatching { tts?.stop() }
    }

    fun shutdown() {
        isReady = false
        pendingText = null
        runCatching { tts?.shutdown() }
        tts = null
    }

    companion object {
        private const val UTTERANCE_ID = "subway-glass"
    }
}
