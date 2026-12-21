package com.subwayglass.app.audio

import kotlin.math.abs
import kotlin.math.log10
import kotlin.math.sqrt

/**
 * 적응형 주변 소음 볼륨 정책 — 순수 Kotlin (단위 테스트 대상).
 *
 *  - 주변 RMS dBFS(-60 조용 … -10 시끄러움)를 [minLevel, maxLevel] 범위로 매핑한다.
 *  - 히스테리시스 데드밴드: [deadband] 보다 작은 변화는 무시해 볼륨이 떨리지 않는다.
 *  - 한 번의 갱신은 전체 범위의 [maxStep] 만큼만 움직여 급격한 볼륨 점프를 막는다.
 */
object AmbientVolumeMath {
    const val QUIET_DB = -60f
    const val LOUD_DB = -10f
    const val DEFAULT_DEADBAND = 0.025f
    const val DEFAULT_MAX_STEP = 0.08f

    fun computeTargetVolume(
        ambientRmsDb: Float,
        minLevel: Float,
        maxLevel: Float,
        currentLevel: Float,
        deadband: Float = DEFAULT_DEADBAND,
        maxStep: Float = DEFAULT_MAX_STEP,
    ): Float {
        val low = minLevel.coerceIn(0f, 1f)
        val high = maxLevel.coerceIn(0f, 1f)
        val minBound = minOf(low, high)
        val maxBound = maxOf(low, high)
        val current = currentLevel.coerceIn(minBound, maxBound)
        if (ambientRmsDb.isNaN() || ambientRmsDb.isInfinite()) return current

        val span = LOUD_DB - QUIET_DB
        val normalized = ((ambientRmsDb - QUIET_DB) / span).coerceIn(0f, 1f)
        val desired = minBound + (maxBound - minBound) * normalized

        if (abs(desired - current) < deadband) return current
        val delta = (desired - current).coerceIn(-maxStep, maxStep)
        return (current + delta).coerceIn(minBound, maxBound)
    }

    /** 16-bit mono PCM 샘플에서 RMS 레벨(dBFS) 계산. */
    fun rmsDbFromPcm16(samples: ShortArray, count: Int = samples.size): Float {
        val n = count.coerceIn(0, samples.size)
        if (n == 0) return QUIET_DB
        var sumSquares = 0.0
        for (i in 0 until n) {
            val v = samples[i] / 32768.0
            sumSquares += v * v
        }
        val rms = sqrt(sumSquares / n)
        if (rms <= 1e-6) return QUIET_DB
        return (20.0 * log10(rms)).toFloat().coerceIn(QUIET_DB, 0f)
    }

    fun percent(level: Float): Int = (level.coerceIn(0f, 1f) * 100f).toInt()
}
