package com.subwayglass.app.data

/**
 * 길잡이 탭 한 줄 입력이 무엇을 뜻하는지 해석한 결과.
 * - [ArrivalLookup]: 역 하나 → 실시간 도착 조회
 * - [RouteSearch]: 서로 다른 두 역 → 길찾기
 * - [Unknown]: 내장 그래프에서 역을 찾지 못함
 */
sealed interface QueryIntent {
    data class ArrivalLookup(val station: String) : QueryIntent
    data class RouteSearch(val fromStation: String, val toStation: String) : QueryIntent
    data class Unknown(val raw: String) : QueryIntent
}

/**
 * 길잡이 탭 상단 입력창('실시간 도착 조회') 한 줄 입력 해석기 (v2.1.0).
 *
 * 지원 형식:
 *  - 한 역: `도봉산`, `서울역`, `서울`, `이수`, `인천공항1터미널`, `디지털미디어시티`, `ㅊㄷ` → [QueryIntent.ArrivalLookup]
 *  - 두 역: 공백(`도봉산 가산디지털단지`), 화살표·구분자(`도봉산→강남`, `창동->잠실`, `도봉산-강남`,
 *    `도봉산,강남`, `도봉산/강남`, `도봉산~강남`), 조사(`도봉산에서 서울역`, `창동부터 잠실까지`),
 *    초성 쌍(`ㅊㄷ ㄱㄴ`) → [QueryIntent.RouteSearch]
 *  - 그 외 → [QueryIntent.Unknown]
 *
 * 순수 Kotlin + 내장 그래프([SeoulSubwayDataset])만 사용해서 JVM 단위 테스트가 가능하다.
 */
object QueryIntentParser {

    /** 명시적 구분자 — 긴 것부터 검사한다(`->` 를 `-` 보다 먼저). */
    private val EXPLICIT_SEPARATORS: List<String> = listOf(
        "->", "→", "=>", "➡", ">", "~", "-", ",", "/", "에서", "부터", "까지",
    )

    /** 역 이름 뒤에 붙는 조사 — 떼고 나면 역 이름이 된다. */
    private val TRAILING_PARTICLES: List<String> = listOf("에서", "부터", "까지")

    private val WHITESPACE = Regex("\\s+")

    fun parse(raw: String): QueryIntent {
        val query = raw.trim()
        if (query.isEmpty()) return QueryIntent.Unknown(raw)

        // 1) 입력 전체가 역 하나로 정확히 해석되면 도착 조회.
        //    "디지털미디어시티", "인천공항1터미널", "서울 역" 처럼 공백·역 접미사가 있어도 하나의 역이다.
        resolveStation(query)?.let { return QueryIntent.ArrivalLookup(it) }

        // 2) 명시적 구분자로 나눠 본다: "도봉산→강남", "창동->잠실", "도봉산에서 서울역"
        for (separator in EXPLICIT_SEPARATORS) {
            val index = query.indexOf(separator)
            if (index < 0) continue
            val left = query.substring(0, index)
            val right = query.substring(index + separator.length)
            routeOrNull(left, right)?.let { return it }
        }

        // 3) 공백이 있는 모든 분할 지점을 시도한다: "도봉산 가산디지털단지", "서울역 인천공항1터미널"
        val tokens = query.split(WHITESPACE)
        if (tokens.size >= 2) {
            for (cut in 0 until tokens.size - 1) {
                val left = tokens.subList(0, cut + 1).joinToString(" ")
                val right = tokens.subList(cut + 1, tokens.size).joinToString(" ")
                routeOrNull(left, right)?.let { return it }
            }
        }

        // 4) 끝에 붙은 조사(에서·부터·까지)만 떼면 역 하나인 경우: "창동에서", "잠실까지"
        val stripped = stripTrailingParticles(query)
        if (stripped != query) {
            resolveStation(stripped)?.let { return QueryIntent.ArrivalLookup(it) }
        }

        return QueryIntent.Unknown(raw)
    }

    private fun routeOrNull(left: String, right: String): QueryIntent.RouteSearch? {
        val from = resolveStation(left) ?: return null
        val to = resolveStation(right) ?: return null
        if (from == to) return null
        return QueryIntent.RouteSearch(from, to)
    }

    /**
     * 입력 토큰 하나를 내장 그래프의 정식 역 이름으로 바꾼다. 못 찾으면 null.
     * - 정식 역 이름 · 공백 제거 · 끝의 "역" 유무 · "서울"→"서울역", "이수"→"총신대입구(이수)" 정규화
     * - "이수역"처럼 "역"을 떼면 풀리는 이름
     * - 정확한 한글 초성 일치(ㅊㄷ→창동, ㄱㄴ→강남)만 허용 — 부분·근사 일치는 받지 않는다.
     */
    fun resolveStation(token: String): String? {
        val cleaned = stripTrailingParticles(token)
        if (cleaned.isEmpty()) return null

        SeoulSubwayDataset.resolveStationId(cleaned)?.let { return it }

        val compact = cleaned.replace(" ", "")
        if (compact.endsWith("역") && compact.length > 1) {
            SeoulSubwayDataset.resolveStationId(compact.dropLast(1))?.let { return it }
        }
        if (compact.length >= 2 && StationSearch.isConsonantOnly(compact)) {
            val top = SeoulSubwayDataset.searchStations(compact, limit = 5).firstOrNull() ?: return null
            // 점수 = 등급*10 - (환승역이면 1). 등급 0(이름 초성 정확)·1(전체 초성 정확)만 채택한다.
            if (tierOf(top.score) <= 1) return top.stationId
        }
        return null
    }

    private fun tierOf(score: Int): Int = (score + 1) / 10

    private fun stripTrailingParticles(text: String): String {
        var current = text.trim()
        var stripped = true
        while (stripped) {
            stripped = false
            for (particle in TRAILING_PARTICLES) {
                if (current.length > particle.length && current.endsWith(particle)) {
                    current = current.dropLast(particle.length).trim()
                    stripped = true
                }
            }
        }
        return current
    }
}
