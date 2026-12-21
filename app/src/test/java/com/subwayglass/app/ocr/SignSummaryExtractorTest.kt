package com.subwayglass.app.ocr

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SignSummaryExtractorTest {

    @Test
    fun extractsExitLineTransferAndDirection() {
        val text = """
            3번 출구
            갈아타는 곳
            2호선 강남 방면 →
            7호선
        """.trimIndent()
        val summary = SignSummaryExtractor.extract(text)
        assertEquals(listOf("3번 출구"), summary.exits)
        assertTrue(summary.lines.contains("2호선"))
        assertTrue(summary.lines.contains("7호선"))
        assertTrue(summary.hasTransferHint)
        assertEquals(listOf("강남 방면"), summary.directions)
        assertTrue(summary.conciseKorean.contains("3번 출구"))
        assertTrue(summary.conciseKorean.contains("환승 안내"))
        assertTrue(summary.conciseKorean.contains("강남 방면"))
    }

    @Test
    fun handlesExitVariantsAndNamedLines() {
        val korean = SignSummaryExtractor.extract("출구 5  공항철도  인천공항1터미널 방면")
        assertEquals(listOf("5번 출구"), korean.exits)
        assertTrue(korean.lines.contains("공항철도"))
        assertTrue(korean.directions.contains("인천공항1터미널 방면"))

        val english = SignSummaryExtractor.extract("Exit 12\nTransfer\nLine 4")
        assertEquals(listOf("12번 출구"), english.exits)
        assertTrue(english.hasTransferHint)

        val multiple = SignSummaryExtractor.extract("1번 출구 2번 출구 3번출구")
        assertEquals(listOf("1번 출구", "2번 출구", "3번 출구"), multiple.exits)
    }

    @Test
    fun summarizeBuildsConciseKorean() {
        val summary = SignSummaryExtractor.summarize("7호선\n2번 출구\n환승")
        assertTrue(summary.endsWith("표지판이에요."))
        assertTrue(summary.contains("2번 출구"))
        assertTrue(summary.contains("7호선"))
    }

    @Test
    fun fallsBackToRawTextOrEmptyMessage() {
        val plain = SignSummaryExtractor.extract("안녕하세요 지하철 안내")
        assertTrue(plain.exits.isEmpty())
        assertTrue(plain.lines.isEmpty())
        assertFalse(plain.hasTransferHint)
        assertEquals("표지판 글자: 안녕하세요 지하철 안내", plain.conciseKorean)

        val empty = SignSummaryExtractor.extract("   \n  ")
        assertEquals("표지판에서 글자를 찾지 못했어요.", empty.conciseKorean)

        val longLine = SignSummaryExtractor.extract("가".repeat(80))
        assertTrue(longLine.conciseKorean.startsWith("표지판 글자: "))
        assertTrue(longLine.conciseKorean.length <= "표지판 글자: ".length + 40)
    }
}
