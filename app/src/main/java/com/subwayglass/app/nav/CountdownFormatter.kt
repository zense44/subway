package com.subwayglass.app.nav

import java.util.Locale

/** 카운트다운 표시 포맷 (예: 3:30, 03:30) — 순수 Kotlin. */
object CountdownFormatter {

    /** 큰 카운트다운 표시: `3:30`, `0:07`. */
    fun format(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        return String.format(Locale.US, "%d:%02d", s / 60, s % 60)
    }

    /** 고정폭 표시: `03:30`. */
    fun formatPadded(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        return String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
    }

    /** 음성용 어림: `40초`, `약 4분`. */
    fun formatKoreanApprox(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        return if (s < 60) "${s}초" else "약 ${(s + 59) / 60}분"
    }

    /** 정밀 한국어: `4분 30초`, `45초`. */
    fun formatKoreanExact(totalSeconds: Int): String {
        val s = totalSeconds.coerceAtLeast(0)
        val min = s / 60
        val sec = s % 60
        return when {
            min == 0 -> "${sec}초"
            sec == 0 -> "${min}분"
            else -> "${min}분 ${sec}초"
        }
    }

    /** 도착 시각 표시: `07:35`. */
    fun formatClock(epochMs: Long): String {
        val cal = java.util.Calendar.getInstance().apply { timeInMillis = epochMs }
        return String.format(
            Locale.US,
            "%02d:%02d",
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE),
        )
    }
}
