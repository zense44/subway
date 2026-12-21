package com.subwayglass.app.audio

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AmbientVolumeMathTest {

    @Test
    fun quietAmbientMapsToLowBoundAndLoudToHighBound() {
        val quiet = AmbientVolumeMath.computeTargetVolume(-60f, 0.2f, 0.85f, 0.5f)
        assertEquals(0.42f, quiet, 0.0001f) // max step 0.08 toward 0.2

        val loud = AmbientVolumeMath.computeTargetVolume(-10f, 0.2f, 0.85f, 0.5f)
        assertEquals(0.58f, loud, 0.0001f) // max step 0.08 toward 0.85

        // 이미 범위 끝이면 그대로
        assertEquals(0.85f, AmbientVolumeMath.computeTargetVolume(-10f, 0.2f, 0.85f, 0.85f), 0.0001f)
        assertEquals(0.2f, AmbientVolumeMath.computeTargetVolume(-60f, 0.2f, 0.85f, 0.2f), 0.0001f)
    }

    @Test
    fun deadbandPreventsJitter() {
        // -35dB → 정규화 0.5 → 목표 0.525. 현재 0.51 과 차이 0.015 < deadband 0.025 → 유지
        val held = AmbientVolumeMath.computeTargetVolume(-35f, 0.2f, 0.85f, 0.51f)
        assertEquals(0.51f, held, 0.0001f)

        // 차이가 deadband 이상이면 움직인다
        val moved = AmbientVolumeMath.computeTargetVolume(-35f, 0.2f, 0.85f, 0.49f)
        assertTrue(moved > 0.49f)
    }

    @Test
    fun invalidAmbientValueKeepsCurrentLevel() {
        assertEquals(0.5f, AmbientVolumeMath.computeTargetVolume(Float.NaN, 0.2f, 0.85f, 0.5f), 0.0001f)
        assertEquals(0.5f, AmbientVolumeMath.computeTargetVolume(Float.NEGATIVE_INFINITY, 0.2f, 0.85f, 0.5f), 0.0001f)
    }

    @Test
    fun rmsComputesDbFromPcm16() {
        assertEquals(AmbientVolumeMath.QUIET_DB, AmbientVolumeMath.rmsDbFromPcm16(ShortArray(0)), 0.001f)
        assertEquals(AmbientVolumeMath.QUIET_DB, AmbientVolumeMath.rmsDbFromPcm16(ShortArray(100)), 0.001f)

        val halfScale = ShortArray(100) { 16384 }
        val db = AmbientVolumeMath.rmsDbFromPcm16(halfScale)
        assertEquals(-6.02f, db, 0.1f)

        // count 로 일부만 계산할 수 있다
        val mixed = ShortArray(100) { index -> if (index < 50) 16384 else 0 }
        assertEquals(-6.02f, AmbientVolumeMath.rmsDbFromPcm16(mixed, 50), 0.1f)
    }

    @Test
    fun percentConversionClamps() {
        assertEquals(52, AmbientVolumeMath.percent(0.525f))
        assertEquals(0, AmbientVolumeMath.percent(-1f))
        assertEquals(100, AmbientVolumeMath.percent(2f))
    }
}
