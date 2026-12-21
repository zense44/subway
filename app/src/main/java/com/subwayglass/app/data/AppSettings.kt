package com.subwayglass.app.data

import com.subwayglass.app.nav.FontScale
import com.subwayglass.app.util.KeyValueStore
import com.subwayglass.app.util.MiniJson
import com.subwayglass.app.util.jsonBool
import com.subwayglass.app.util.jsonString
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** 화면 글자 크기·음성·적응형 볼륨·실시간 API 키 설정. */
data class AppSettings(
    val fontScale: FontScale = FontScale.NORMAL,
    val ttsEnabled: Boolean = true,
    val speechRate: Float = 1.0f,
    val adaptiveVolumeEnabled: Boolean = false,
    val keepScreenOn: Boolean = true,
    val accessibilityElevatorFirst: Boolean = false,
    val apiKey: String = "",
) {
    fun normalized(): AppSettings = copy(
        speechRate = speechRate.coerceIn(MIN_SPEECH_RATE, MAX_SPEECH_RATE),
        apiKey = apiKey.trim(),
    )

    companion object {
        const val MIN_SPEECH_RATE = 0.7f
        const val MAX_SPEECH_RATE = 1.5f
        val SPEECH_RATE_OPTIONS = listOf(0.8f, 1.0f, 1.2f, 1.4f)
    }
}

class SettingsRepository(private val store: KeyValueStore) {

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<AppSettings> = _settings.asStateFlow()

    fun load(): AppSettings {
        val raw = store.getString(KEY) ?: return AppSettings()
        val map = MiniJson.parseOrNull(raw) as? Map<*, *> ?: return AppSettings()
        return AppSettings(
            fontScale = FontScale.fromName(map["fontScale"] as? String),
            ttsEnabled = map.jsonBool("ttsEnabled", true),
            speechRate = ((map["speechRate"] as? Number)?.toFloat() ?: 1.0f)
                .coerceIn(AppSettings.MIN_SPEECH_RATE, AppSettings.MAX_SPEECH_RATE),
            adaptiveVolumeEnabled = map.jsonBool("adaptiveVolumeEnabled", false),
            keepScreenOn = map.jsonBool("keepScreenOn", true),
            accessibilityElevatorFirst = map.jsonBool("accessibilityElevatorFirst", false),
            apiKey = map.jsonString("apiKey", ""),
        ).normalized()
    }

    fun update(transform: (AppSettings) -> AppSettings) {
        val next = transform(_settings.value).normalized()
        _settings.value = next
        persist(next)
    }

    fun setApiKey(key: String) {
        update { it.copy(apiKey = key) }
    }

    fun clearApiKey() {
        update { it.copy(apiKey = "") }
    }

    private fun persist(settings: AppSettings) {
        val json = MiniJson.stringify(
            mapOf(
                "fontScale" to settings.fontScale.name,
                "ttsEnabled" to settings.ttsEnabled,
                "speechRate" to settings.speechRate.toDouble(),
                "adaptiveVolumeEnabled" to settings.adaptiveVolumeEnabled,
                "keepScreenOn" to settings.keepScreenOn,
                "accessibilityElevatorFirst" to settings.accessibilityElevatorFirst,
                "apiKey" to settings.apiKey,
            ),
        )
        store.putString(KEY, json)
    }

    companion object {
        const val KEY = "app_settings_json"
    }
}
