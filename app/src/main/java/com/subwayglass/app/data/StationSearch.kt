package com.subwayglass.app.data

/**
 * 역 검색 결과 한 건. `lines` 는 그 역을 지나는 모든 노선(배지 표시용, 노선 순서대로)이다.
 * 예: 서울역 → [1호선, 4호선, 경의중앙선, 공항철도, GTX-A].
 */
data class StationSearchHit(
    val stationId: String,
    val name: String,
    val lines: List<SubwayLine>,
    val score: Int,
)

/**
 * 역 이름 검색 — 완전 일치·부분 일치·한글 초성(예: `ㅊㄷ` → 창동, `ㄱㄴ` → 강남)을 모두 지원한다.
 * 순수 Kotlin(Android 의존 없음).
 */
object StationSearch {

    private const val CHO = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ"
    private val CONSONANTS: Set<Char> = "ㄱㄲㄴㄷㄸㄹㅁㅂㅃㅅㅆㅇㅈㅉㅊㅋㅌㅍㅎ".toSet()

    fun initialConsonants(text: String): String = buildString {
        for (ch in text) {
            val code = ch.code
            if (code in 0xAC00..0xD7A3) {
                append(CHO[(code - 0xAC00) / 588])
            } else {
                append(ch)
            }
        }
    }

    fun isConsonantOnly(query: String): Boolean =
        query.isNotEmpty() && query.all { it in CONSONANTS }

    fun search(
        stationLines: Map<String, List<SubwayLine>>,
        query: String,
        allowedLines: Set<SubwayLine>?,
        limit: Int = 80,
    ): List<StationSearchHit> {
        val candidates = stationLines.entries
            .filter { (_, lines) -> allowedLines == null || lines.any { it in allowedLines } }
            .map { (id, lines) -> StationSearchHit(stationId = id, name = id, lines = lines, score = 0) }
            .toList()

        val raw = query.trim().replace(" ", "")
        if (raw.isEmpty()) {
            return candidates.sortedBy { it.name }.take(limit)
        }
        val q = raw.lowercase()
        val qCore = if (q.endsWith("역")) q.dropLast(1) else q
        val consonantQuery = isConsonantOnly(qCore)

        val scored = ArrayList<StationSearchHit>()
        for (c in candidates) {
            val nameNoSpace = c.name.replace(" ", "")
            val lowerName = nameNoSpace.lowercase()
            val core = lowerName.removeSuffix("역")
            val tier: Int = if (consonantQuery) {
                val fullInitials = initialConsonants(nameNoSpace)
                val coreInitials = initialConsonants(core)
                when {
                    coreInitials == qCore -> 0
                    fullInitials == qCore -> 1
                    coreInitials.startsWith(qCore) -> 2
                    fullInitials.startsWith(qCore) -> 3
                    coreInitials.contains(qCore) -> 4
                    fullInitials.contains(qCore) -> 5
                    else -> -1
                }
            } else {
                when {
                    core == qCore -> 0
                    lowerName == q -> 0
                    core.startsWith(qCore) -> 1
                    lowerName.startsWith(q) -> 2
                    core.contains(qCore) -> 3
                    lowerName.contains(q) -> 4
                    else -> -1
                }
            }
            if (tier < 0) continue
            // 같은 등급이면 환승역(여러 노선)을 먼저 보여 줘서 대표 역이 위로 오게 한다.
            val score = tier * 10 - (if (c.lines.size > 1) 1 else 0)
            scored.add(c.copy(score = score))
        }
        return scored
            .sortedWith(compareBy({ it.score }, { it.name }))
            .take(limit)
    }
}
