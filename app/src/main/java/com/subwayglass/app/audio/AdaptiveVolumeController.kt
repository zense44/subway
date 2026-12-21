package com.subwayglass.app.audio

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioRecord
import android.media.MediaRecorder
import androidx.core.content.ContextCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class AdaptiveVolumeUiState(
    val enabled: Boolean = false,
    val minPercent: Int = 20,
    val maxPercent: Int = 85,
    val currentPercent: Int = 0,
    val lastAmbientDb: Float? = null,
    val permissionGranted: Boolean = true,
    val message: String = "꺼짐 (기본) — 켜야 주변 소음에 맞춰 미디어 볼륨을 조절해요",
)

/**
 * 적응형 주변 소음 볼륨 (기본 OFF).
 *
 * 켜면 마이크로 100ms 단위 주변 RMS 를 재어 `STREAM_MUSIC` 볼륨을 사용자가 정한
 * 20%–85% 범위 안에서 조금씩 조절한다. 끄면 켜기 전 볼륨으로 되돌린다.
 */
class AdaptiveVolumeController(context: Context) {
    private val appContext: Context = context.applicationContext
    private val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val audioManager: AudioManager? =
        runCatching { appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager }.getOrNull()

    private val _state = MutableStateFlow(readInitialState())
    val state: StateFlow<AdaptiveVolumeUiState> = _state.asStateFlow()

    @Volatile
    private var previousVolumeIndex: Int = prefs.getInt(KEY_PREV_VOLUME, -1)
    @Volatile
    private var lastAppliedAtMs: Long = 0L
    private var job: Job? = null

    private fun readInitialState(): AdaptiveVolumeUiState = AdaptiveVolumeUiState(
        enabled = false,
        minPercent = MIN_PERCENT,
        maxPercent = MAX_PERCENT,
        currentPercent = currentStreamPercent(),
        permissionGranted = hasMicPermission(),
    )

    private fun hasMicPermission(): Boolean =
        ContextCompat.checkSelfPermission(appContext, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED

    private fun currentStreamPercent(): Int {
        val am = audioManager ?: return 0
        val max = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        if (max <= 0) return 0
        val cur = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        return (cur * 100 / max).coerceIn(0, 100)
    }

    /** 설정 값·권한 상태가 바뀔 때마다 호출한다. 같은 값이어도 권한 재확인 후 루프를 시작/중지한다. */
    fun applyEnabled(enabled: Boolean, scope: CoroutineScope) {
        val granted = hasMicPermission()
        if (!enabled) {
            val wasEnabled = _state.value.enabled
            stopJob()
            if (wasEnabled) restorePreviousVolume()
            _state.update {
                it.copy(
                    enabled = false,
                    permissionGranted = granted,
                    currentPercent = currentStreamPercent(),
                    lastAmbientDb = null,
                    message = "꺼짐 (기본) — 미디어 볼륨을 조절하지 않아요",
                )
            }
            return
        }
        _state.update {
            it.copy(
                enabled = true,
                permissionGranted = granted,
                currentPercent = currentStreamPercent(),
                message = if (granted) {
                    "켜짐 · 주변이 시끄러우면 볼륨을 올리고, 조용하면 내려요"
                } else {
                    "마이크 권한을 허용해야 주변 소음 볼륨이 동작해요"
                },
            )
        }
        if (granted) {
            if (job?.isActive != true) startJob(scope)
        } else {
            stopJob()
        }
    }

    private fun startJob(scope: CoroutineScope) {
        lastAppliedAtMs = 0L
        job = scope.launch(Dispatchers.IO) {
            captureLoop()
        }
    }

    private fun stopJob() {
        runCatching { job?.cancel() }
        job = null
    }

    @SuppressLint("MissingPermission")
    private suspend fun captureLoop() {
        val sampleRate = 16000
        val minBuffer = runCatching {
            AudioRecord.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            )
        }.getOrDefault(0)
        if (minBuffer <= 0) {
            _state.update { it.copy(message = "이 기기에서는 주변 소음 측정을 지원하지 않아요") }
            return
        }
        val bufferSize = maxOf(minBuffer, sampleRate / 5 * 2)
        val record = try {
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                sampleRate,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                bufferSize,
            )
        } catch (t: Throwable) {
            _state.update { it.copy(message = "마이크를 열지 못했어요: ${t.message ?: t.javaClass.simpleName}") }
            return
        }
        try {
            if (record.state != AudioRecord.STATE_INITIALIZED) {
                _state.update { it.copy(message = "마이크를 초기화하지 못했어요") }
                return
            }
            record.startRecording()
            val samples = ShortArray(sampleRate / 10)
            while (currentCoroutineContext().isActive && _state.value.enabled) {
                val read = record.read(samples, 0, samples.size)
                if (read > 0) {
                    onAmbientRmsDb(AmbientVolumeMath.rmsDbFromPcm16(samples, read))
                }
                delay(150L)
            }
        } catch (t: Throwable) {
            _state.update { it.copy(message = "주변 소음 측정 오류: ${t.message ?: t.javaClass.simpleName}") }
        } finally {
            runCatching { record.stop() }
            runCatching { record.release() }
        }
    }

    private fun onAmbientRmsDb(ambientRmsDb: Float) {
        val snapshot = _state.value
        if (!snapshot.enabled) return
        val am = audioManager ?: return
        val now = System.currentTimeMillis()
        if (lastAppliedAtMs != 0L && now - lastAppliedAtMs < APPLY_THROTTLE_MS) return
        val max = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        if (max <= 0) return
        val currentIndex = runCatching { am.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
        if (previousVolumeIndex < 0) {
            previousVolumeIndex = currentIndex
            prefs.edit().putInt(KEY_PREV_VOLUME, currentIndex).apply()
        }
        val currentLevel = currentIndex.toFloat() / max
        val target = AmbientVolumeMath.computeTargetVolume(
            ambientRmsDb = ambientRmsDb,
            minLevel = snapshot.minPercent / 100f,
            maxLevel = snapshot.maxPercent / 100f,
            currentLevel = currentLevel,
        )
        val targetIndex = (target * max).toInt().coerceIn(0, max)
        lastAppliedAtMs = now
        if (targetIndex != currentIndex) {
            runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, targetIndex, 0) }
        }
        _state.update {
            it.copy(
                currentPercent = AmbientVolumeMath.percent(target),
                lastAmbientDb = ambientRmsDb,
            )
        }
    }

    private fun restorePreviousVolume() {
        val am = audioManager ?: return
        val saved = previousVolumeIndex.takeIf { it >= 0 } ?: prefs.getInt(KEY_PREV_VOLUME, -1)
        if (saved >= 0) {
            val max = runCatching { am.getStreamMaxVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(0)
            if (max > 0) {
                runCatching { am.setStreamVolume(AudioManager.STREAM_MUSIC, saved.coerceIn(0, max), 0) }
            }
        }
        previousVolumeIndex = -1
        prefs.edit().remove(KEY_PREV_VOLUME).apply()
    }

    fun shutdown() {
        stopJob()
        if (_state.value.enabled) restorePreviousVolume()
    }

    companion object {
        private const val PREFS_NAME = "subway_adaptive_volume_prefs"
        private const val KEY_PREV_VOLUME = "previous_volume_index"
        private const val APPLY_THROTTLE_MS = 500L
        const val MIN_PERCENT = 20
        const val MAX_PERCENT = 85
    }
}
