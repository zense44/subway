package com.subwayglass.app.ocr

/** 표지판 OCR 결과 요약 — 순수 Kotlin. 출구 번호·노선·환승·방면을 뽑아 짧은 한국어로 만든다. */
data class SignSummary(
    val exits: List<String>,
    val lines: List<String>,
    val hasTransferHint: Boolean,
    val directions: List<String>,
    val conciseKorean: String,
)

object SignSummaryExtractor {

    private val EXIT_REGEX = Regex(
        """(?:(\d{1,2})\s*번\s*출구)|(?:출구\s*(\d{1,2}))|(?:Exit\s*(\d{1,2}))""",
        RegexOption.IGNORE_CASE,
    )
    private val LINE_REGEX = Regex("""([1-9])\s*호선""")
    private val TRANSFER_REGEX = Regex("""환승|갈아타는|갈아타|Transfer""", RegexOption.IGNORE_CASE)
    private val DIRECTION_REGEX = Regex("""([가-힣A-Za-z0-9()]{2,12})\s*방면""")
    private val NAMED_LINES = listOf("공항철도", "경의중앙선", "경의중앙", "수인분당선", "수인분당", "신분당선", "신분당", "경춘선")

    fun extract(rawText: String): SignSummary {
        val text = rawText.replace('\n', ' ').replace('\r', ' ')
        val exits = EXIT_REGEX.findAll(text)
            .mapNotNull { match -> match.groupValues.drop(1).firstOrNull { it.isNotEmpty() } }
            .map { "${it.toInt()}번 출구" }
            .distinct()
            .toList()
        val lines = buildList {
            LINE_REGEX.findAll(text).forEach { match ->
                add("${match.groupValues[1]}호선")
            }
            NAMED_LINES.forEach { name ->
                if (text.contains(name)) add(name.removeSuffix("선"))
            }
        }.distinct()
        val hasTransfer = TRANSFER_REGEX.containsMatchIn(text)
        val directions = DIRECTION_REGEX.findAll(text)
            .map { "${it.groupValues[1].trim()} 방면" }
            .distinct()
            .take(3)
            .toList()
        val summary = SignSummary(exits, lines, hasTransfer, directions, "")
        return summary.copy(conciseKorean = buildConcise(summary, rawText))
    }

    /** TTS·화면에 바로 쓰는 1~2문장 요약. */
    fun summarize(rawText: String): String = extract(rawText).conciseKorean

    private fun buildConcise(summary: SignSummary, rawText: String): String {
        val parts = mutableListOf<String>()
        if (summary.exits.isNotEmpty()) parts += summary.exits.joinToString(", ")
        if (summary.lines.isNotEmpty()) parts += summary.lines.joinToString(", ")
        if (summary.hasTransferHint) parts += "환승 안내"
        if (parts.isEmpty()) {
            val firstLine = rawText.lines().map { it.trim() }.firstOrNull { it.isNotEmpty() }
            return if (firstLine == null) {
                "표지판에서 글자를 찾지 못했어요."
            } else {
                "표지판 글자: ${firstLine.take(40)}"
            }
        }
        val head = parts.joinToString(", ") + " 표지판이에요."
        val tail = summary.directions.firstOrNull()?.let { " ${it}이에요." } ?: ""
        return head + tail
    }
}
