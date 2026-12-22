package com.subwayglass.app.data

import com.subwayglass.app.util.MiniJson
import com.subwayglass.app.util.jsonArray
import com.subwayglass.app.util.jsonString

/**
 * 내장 수도권 전철 그래프(assets/seoul_subway_graph.json)의 파싱 결과.
 *
 * - `lines`: 노선별 역 목록(표시 순서)과 구간(무방향, 초) 목록. 1호선 지선·2호선 지선·5호선 지선·
 *   6호선 응암 순환·경의중앙선 서울역 지선·경춘선 광운대 지선·GTX-A 두 분리 구간까지 모두 담는다.
 * - `transfers`: 같은 역(환승역)에서 두 노선 사이를 걸어가는 시간(초). 공식 환승역거리 자료가
 *   없는 조합은 좌표 기반 추정값이며, UI/README 에 정직하게 표시한다.
 * - `restricted`: 하루 몇 회만 다니는 구간(경춘선 광운대, 수인분당선 청량리 등) — 노선 소속은
 *   유지하되 경로 탐색에서는 큰 대기 페널티를 준다.
 */
internal data class SubwayEdge(
    val a: String,
    val b: String,
    val seconds: Int,
)

internal data class TransferEdge(
    val station: String,
    val lineA: SubwayLine,
    val lineB: SubwayLine,
    val seconds: Int,
)

internal data class RestrictedEdge(
    val line: SubwayLine,
    val a: String,
    val b: String,
    val penaltySeconds: Int,
    val note: String,
)

internal data class SubwayLineGraph(
    val line: SubwayLine,
    val label: String,
    val shortLabel: String,
    val colorArgb: Long,
    val stations: List<String>,
    val edges: List<SubwayEdge>,
)

internal data class SubwayGraph(
    val version: String,
    val dataDate: String,
    val lines: List<SubwayLineGraph>,
    val transfers: List<TransferEdge>,
    val doorHints: Map<SubwayLine, Map<String, DoorSide>>,
    val restricted: List<RestrictedEdge>,
)

internal object SubwayGraphParser {

    private fun lineFromId(id: String): SubwayLine? =
        SubwayLine.entries.firstOrNull { it.name == id }

    private fun parseColor(hex: String): Long {
        val cleaned = hex.trim().removePrefix("#")
        val rgb = cleaned.toLongOrNull(16) ?: 0xFFFFFFL
        return 0xFF000000L or (rgb and 0xFFFFFFL)
    }

    fun parse(json: String): SubwayGraph {
        val root = MiniJson.parse(json) as? Map<*, *>
            ?: error("지하철 그래프 JSON 최상위가 객체가 아니에요")
        val linesRaw = root.jsonArray("lines") ?: error("지하철 그래프에 lines 가 없어요")

        val lines = linesRaw.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val line = lineFromId(m.jsonString("id")) ?: return@mapNotNull null
            val stations = m.jsonArray("stations")
                ?.mapNotNull { it as? String }
                ?.filter { it.isNotBlank() }
                ?: emptyList()
            val edges = m.jsonArray("edges")?.mapNotNull { e ->
                val arr = e as? List<*> ?: return@mapNotNull null
                val a = arr.getOrNull(0) as? String ?: return@mapNotNull null
                val b = arr.getOrNull(1) as? String ?: return@mapNotNull null
                val sec = (arr.getOrNull(2) as? Number)?.toInt() ?: return@mapNotNull null
                if (sec <= 0) return@mapNotNull null
                SubwayEdge(a, b, sec)
            } ?: emptyList()
            SubwayLineGraph(
                line = line,
                label = m.jsonString("name", line.label),
                shortLabel = m.jsonString("short", line.shortLabel),
                colorArgb = parseColor(m.jsonString("color", "#FFFFFF")),
                stations = stations,
                edges = edges,
            )
        }

        val transfers = root.jsonArray("transfers")?.mapNotNull { item ->
            val arr = item as? List<*> ?: return@mapNotNull null
            val station = arr.getOrNull(0) as? String ?: return@mapNotNull null
            val a = lineFromId(arr.getOrNull(1) as? String ?: return@mapNotNull null) ?: return@mapNotNull null
            val b = lineFromId(arr.getOrNull(2) as? String ?: return@mapNotNull null) ?: return@mapNotNull null
            val sec = (arr.getOrNull(3) as? Number)?.toInt() ?: return@mapNotNull null
            if (a == b || sec < 0) return@mapNotNull null
            TransferEdge(station, a, b, sec)
        } ?: emptyList()

        val doorHints = HashMap<SubwayLine, HashMap<String, DoorSide>>()
        root.jsonArray("doorHints")?.forEach { item ->
            val arr = item as? List<*> ?: return@forEach
            val line = lineFromId(arr.getOrNull(0) as? String ?: return@forEach) ?: return@forEach
            val station = arr.getOrNull(1) as? String ?: return@forEach
            val side = DoorSide.fromName(arr.getOrNull(2) as? String) ?: return@forEach
            doorHints.getOrPut(line) { HashMap() }[station] = side
        }

        val restricted = root.jsonArray("restrictedEdges")?.mapNotNull { item ->
            val arr = item as? List<*> ?: return@mapNotNull null
            val line = lineFromId(arr.getOrNull(0) as? String ?: return@mapNotNull null) ?: return@mapNotNull null
            val a = arr.getOrNull(1) as? String ?: return@mapNotNull null
            val b = arr.getOrNull(2) as? String ?: return@mapNotNull null
            val penalty = (arr.getOrNull(3) as? Number)?.toInt() ?: 0
            val note = arr.getOrNull(4) as? String ?: ""
            RestrictedEdge(line, a, b, penalty, note)
        } ?: emptyList()

        return SubwayGraph(
            version = root.jsonString("version", ""),
            dataDate = root.jsonString("dataDate", ""),
            lines = lines,
            transfers = transfers,
            doorHints = doorHints,
            restricted = restricted,
        )
    }
}
