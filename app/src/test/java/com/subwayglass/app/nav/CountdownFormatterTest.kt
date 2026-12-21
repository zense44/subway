package com.subwayglass.app.nav

import org.junit.Assert.assertEquals
import org.junit.Test

class CountdownFormatterTest {

    @Test
    fun formatShowsMinutesAndSeconds() {
        assertEquals("3:30", CountdownFormatter.format(210))
        assertEquals("0:07", CountdownFormatter.format(7))
        assertEquals("0:00", CountdownFormatter.format(0))
        assertEquals("0:00", CountdownFormatter.format(-25))
        assertEquals("12:05", CountdownFormatter.format(725))
    }

    @Test
    fun formatPaddedKeepsTwoDigitMinutes() {
        assertEquals("03:30", CountdownFormatter.formatPadded(210))
        assertEquals("00:00", CountdownFormatter.formatPadded(-1))
        assertEquals("105:00", CountdownFormatter.formatPadded(105 * 60))
    }

    @Test
    fun koreanApproxRoundsUpToMinutes() {
        assertEquals("40초", CountdownFormatter.formatKoreanApprox(40))
        assertEquals("약 1분", CountdownFormatter.formatKoreanApprox(60))
        assertEquals("약 4분", CountdownFormatter.formatKoreanApprox(240))
        assertEquals("약 5분", CountdownFormatter.formatKoreanApprox(241))
        assertEquals("0초", CountdownFormatter.formatKoreanApprox(-5))
    }

    @Test
    fun koreanExactCombinesMinutesAndSeconds() {
        assertEquals("45초", CountdownFormatter.formatKoreanExact(45))
        assertEquals("4분", CountdownFormatter.formatKoreanExact(240))
        assertEquals("4분 30초", CountdownFormatter.formatKoreanExact(270))
    }
}
