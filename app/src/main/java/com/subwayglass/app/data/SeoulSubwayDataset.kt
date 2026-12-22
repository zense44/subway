package com.subwayglass.app.data

import android.content.Context
import java.io.File

/**
 * 내장 수도권 전철 전체 네트워크(v2.0.0).
 *
 * 데이터는 `assets/seoul_subway_graph.json` 에 있고, 앱 시작 시 [loadFromAssets] 로 한 번 읽어
 * 24개 노선·655개 역·구간 시간·환승 도보 시간을 구성한다. 단위 테스트(JVM)에서는 같은 파일을
 * 작업 디렉터리 기준으로 읽어 [loadFromJson] 으로 주입한다.
 *
 * 데이터 출처(2026-12 기준):
 *  - 공공데이터포털 전국도시철도 역사/노선정보 표준데이터
 *  - 서울교통공사 도시철도 열차운행시각표(2026-06-16) + 서울 열린데이터광장 역간/환승 소요시간
 *  - makka.co.kr 노선도(국토교통부 시간표, 2026-12-15) 로 노선별 역 집합 교차검증
 *  - 노선 색상: 코레일 「철도 사인류 설치 기준 매뉴얼」 (위키백과 틀:한국 철도 노선색)
 *
 * v1.0.0 에서 수기로 넣었던 구간 시간(도봉산~서울역 등)과 출구·빠른 환승·엘리베이터·문 방향
 * 힌트는 그대로 유지한다. 새로 추가된 역의 출구/엘리베이터/문 방향은 기본값(1번 출구·왼쪽)이며
 * 샘플 수준임을 UI 와 README 에 표시한다.
 */
object SeoulSubwayDataset {

    const val DEFAULT_TRANSFER_WALK_MINUTES = 4
    const val ASSET_NAME = "seoul_subway_graph.json"

    // ---------------------------------------------------------------- curated hints (v1.0.0 유지)

    /** 주요 역 출구·엘리베이터 안내. */
    private val stationAccess: Map<String, StationAccess> = listOf(
        StationAccess("도봉산", listOf(SubwayLine.LINE1, SubwayLine.LINE7), "2번 출구", true, "1번 출구 엘리베이터", "7호선 3-2"),
        StationAccess("도봉", listOf(SubwayLine.LINE1), "1번 출구", true, "1번 출구 엘리베이터", null),
        StationAccess("방학", listOf(SubwayLine.LINE1), "1번 출구", false, null, null),
        StationAccess("창동", listOf(SubwayLine.LINE1, SubwayLine.LINE4), "2번 출구", true, "1번 출구 엘리베이터", "4호선 2-4"),
        StationAccess("노원", listOf(SubwayLine.LINE4, SubwayLine.LINE7), "5번 출구", true, "2번 출구 엘리베이터", "7호선 4-2"),
        StationAccess("태릉입구", listOf(SubwayLine.LINE6, SubwayLine.LINE7), "2번 출구", true, "2번 출구 엘리베이터", "7호선 4-2"),
        StationAccess("건대입구", listOf(SubwayLine.LINE2, SubwayLine.LINE7), "4번 출구", true, "6번 출구 엘리베이터", "2호선 3-1"),
        StationAccess("성수", listOf(SubwayLine.LINE2), "1번 출구", true, "1번 출구 엘리베이터", null),
        StationAccess("동대문", listOf(SubwayLine.LINE1, SubwayLine.LINE4), "6번 출구", true, "5번 출구 엘리베이터", "4호선 2-4"),
        StationAccess("종로3가", listOf(SubwayLine.LINE1, SubwayLine.LINE3, SubwayLine.LINE5), "12번 출구", true, "11번 출구 엘리베이터", null),
        StationAccess("서울역", listOf(SubwayLine.LINE1, SubwayLine.LINE4, SubwayLine.AREX), "1번 출구", true, "3번 출구 엘리베이터", "공항철도 1-3"),
        StationAccess("강남", listOf(SubwayLine.LINE2, SubwayLine.SHINBUNDANG), "11번 출구", true, "8번 출구 엘리베이터", "2호선 4-1"),
        StationAccess("잠실", listOf(SubwayLine.LINE2, SubwayLine.LINE8), "3번 출구", true, "5번 출구 엘리베이터", "2호선 4-1"),
        StationAccess("사당", listOf(SubwayLine.LINE2, SubwayLine.LINE4), "10번 출구", true, "11번 출구 엘리베이터", "4호선 2-3"),
        StationAccess("총신대입구(이수)", listOf(SubwayLine.LINE4, SubwayLine.LINE7), "3번 출구", true, "3번 출구 엘리베이터", "4호선 2-3"),
        StationAccess("고속터미널", listOf(SubwayLine.LINE3, SubwayLine.LINE7, SubwayLine.LINE9), "3번 출구", true, "2번 출구 엘리베이터", "9호선 4-3"),
        StationAccess("김포공항", listOf(SubwayLine.LINE5, SubwayLine.LINE9, SubwayLine.AREX), "4번 출구", true, "1번 출구 엘리베이터", "공항철도 1-3"),
        StationAccess("인천공항1터미널", listOf(SubwayLine.AREX), "1번 출구", true, "1번 출구 엘리베이터", null),
        StationAccess("인천공항2터미널", listOf(SubwayLine.AREX), "1번 출구", true, "1번 출구 엘리베이터", null),
    ).associateBy { it.name }

    /** 환승 힌트: 역 + 이전 노선 + 다음 노선. */
    private val transferHints: List<TransferHint> = listOf(
        TransferHint("도봉산", SubwayLine.LINE7, SubwayLine.LINE1, 3, "1-4", "7호선 3-2 칸 하차 후 엘리베이터"),
        TransferHint("도봉산", SubwayLine.LINE1, SubwayLine.LINE7, 3, "3-2", "1호선 1-4 칸 하차 후 엘리베이터"),
        TransferHint("노원", SubwayLine.LINE7, SubwayLine.LINE4, 2, "4-2", "7호선 4-2 칸 하차 후 엘리베이터"),
        TransferHint("노원", SubwayLine.LINE4, SubwayLine.LINE7, 2, "2-4", "4호선 2-4 칸 하차 후 엘리베이터"),
        TransferHint("창동", SubwayLine.LINE1, SubwayLine.LINE4, 4, "3-4", "1호선 3-4 칸 하차 후 엘리베이터"),
        TransferHint("창동", SubwayLine.LINE4, SubwayLine.LINE1, 4, "2-4", "4호선 2-4 칸 하차 후 엘리베이터"),
        TransferHint("건대입구", SubwayLine.LINE7, SubwayLine.LINE2, 4, "3-1", "7호선 3-1 칸 하차 후 엘리베이터"),
        TransferHint("건대입구", SubwayLine.LINE2, SubwayLine.LINE7, 4, "1-3", "2호선 3-1 칸 하차 후 엘리베이터"),
        TransferHint("사당", SubwayLine.LINE2, SubwayLine.LINE4, 3, "1-4", "2호선 1-4 칸 하차 후 엘리베이터"),
        TransferHint("사당", SubwayLine.LINE4, SubwayLine.LINE2, 3, "4-1", "4호선 4-1 칸 하차 후 엘리베이터"),
        TransferHint("총신대입구(이수)", SubwayLine.LINE7, SubwayLine.LINE4, 3, "2-3", "7호선 2-3 칸 하차 후 엘리베이터"),
        TransferHint("총신대입구(이수)", SubwayLine.LINE4, SubwayLine.LINE7, 3, "3-2", "4호선 2-3 칸 하차 후 엘리베이터"),
        TransferHint("고속터미널", SubwayLine.LINE7, SubwayLine.LINE9, 5, "4-3", "7호선 4-3 칸 하차 후 엘리베이터"),
        TransferHint("고속터미널", SubwayLine.LINE9, SubwayLine.LINE7, 5, "3-4", "9호선 4-3 칸 하차 후 엘리베이터"),
        TransferHint("동대문", SubwayLine.LINE1, SubwayLine.LINE4, 3, "2-4", "1호선 2-4 칸 하차 후 엘리베이터"),
        TransferHint("동대문", SubwayLine.LINE4, SubwayLine.LINE1, 3, "4-2", "4호선 2-4 칸 하차 후 엘리베이터"),
        TransferHint("서울역", SubwayLine.LINE1, SubwayLine.LINE4, 4, "1-3", "1호선 1-3 칸 하차 후 엘리베이터"),
        TransferHint("서울역", SubwayLine.LINE4, SubwayLine.LINE1, 4, "3-1", "4호선 1-3 칸 하차 후 엘리베이터"),
        TransferHint("서울역", SubwayLine.LINE1, SubwayLine.AREX, 6, "1-3", "1호선 1-3 칸 하차 후 공항철도 엘리베이터"),
        TransferHint("서울역", SubwayLine.LINE4, SubwayLine.AREX, 7, "3-1", "4호선 1-3 칸 하차 후 공항철도 엘리베이터"),
        TransferHint("서울역", SubwayLine.AREX, SubwayLine.LINE1, 6, "1-3", "공항철도 1-3 칸 하차 후 엘리베이터"),
        TransferHint("서울역", SubwayLine.AREX, SubwayLine.LINE4, 7, "1-3", "공항철도 1-3 칸 하차 후 엘리베이터"),
        TransferHint("김포공항", SubwayLine.LINE9, SubwayLine.AREX, 5, "4-2", "9호선 4-2 칸 하차 후 엘리베이터"),
        TransferHint("김포공항", SubwayLine.AREX, SubwayLine.LINE9, 5, "4-2", "공항철도 4-2 칸 하차 후 엘리베이터"),
        TransferHint("종합운동장", SubwayLine.LINE2, SubwayLine.LINE9, 4, "3-4", "2호선 3-4 칸 하차 후 엘리베이터"),
        TransferHint("종합운동장", SubwayLine.LINE9, SubwayLine.LINE2, 4, "4-3", "9호선 3-4 칸 하차 후 엘리베이터"),
        TransferHint("동대문역사문화공원", SubwayLine.LINE2, SubwayLine.LINE4, 4, "2-4", "2호선 2-4 칸 하차 후 엘리베이터"),
        TransferHint("동대문역사문화공원", SubwayLine.LINE4, SubwayLine.LINE2, 4, "4-2", "4호선 2-4 칸 하차 후 엘리베이터"),
    )

    // ---------------------------------------------------------------- graph loading

    @Volatile
    private var cached: DatasetIndex? = null

    private class DatasetIndex(
        val graph: SubwayGraph,
        val lineById: Map<SubwayLine, SubwayLineGraph>,
        val stationLines: Map<String, List<SubwayLine>>,
        /** 노선별 인접 역 목록: 역 id → (이웃 역 id, 초) 목록 (삽입 순서 유지). */
        val adjacency: Map<SubwayLine, Map<String, List<Pair<String, Int>>>>,
        /** 노선별 정식 표시 순서에서 역의 위치(양방향 문 방향 판정용). */
        val orderIndex: Map<SubwayLine, Map<String, Int>>,
        /** 환승 도보 초 — 키: transferKey(역, 노선A, 노선B). */
        val transferSeconds: Map<String, Int>,
        /** 제한 구간(하루 몇 회 운행) — 키: edgeKey(노선, A, B). */
        val restricted: Map<String, RestrictedEdge>,
    )

    private fun transferKey(station: String, a: SubwayLine, b: SubwayLine): String {
        val lo = if (a.ordinal <= b.ordinal) a else b
        val hi = if (a.ordinal <= b.ordinal) b else a
        return "$station|${lo.name}|${hi.name}"
    }

    private fun edgeKey(line: SubwayLine, a: String, b: String): String = "${line.name}|$a|$b"

    /** Android 앱 시작 시 assets 에서 내장 그래프를 읽는다. */
    fun loadFromAssets(context: Context) {
        val appContext = context.applicationContext
        val json = appContext.assets.open(ASSET_NAME).bufferedReader(Charsets.UTF_8).use { it.readText() }
        install(SubwayGraphParser.parse(json))
    }

    /** JSON 문자열로 직접 주입 (단위 테스트·검증용). */
    fun loadFromJson(json: String) {
        install(SubwayGraphParser.parse(json))
    }

    fun isLoaded(): Boolean = cached != null

    private fun install(graph: SubwayGraph): DatasetIndex {
        val stationLinesAcc = LinkedHashMap<String, MutableList<SubwayLine>>()
        val adjacency = HashMap<SubwayLine, Map<String, List<Pair<String, Int>>>>()
        val orderIndex = HashMap<SubwayLine, Map<String, Int>>()

        for (lg in graph.lines) {
            val neighborMap = LinkedHashMap<String, LinkedHashMap<String, Int>>()
            for (s in lg.stations) {
                neighborMap.getOrPut(s) { LinkedHashMap() }
                stationLinesAcc.getOrPut(s) { mutableListOf() }.add(lg.line)
            }
            for (e in lg.edges) {
                neighborMap.getOrPut(e.a) { LinkedHashMap() }[e.b] = e.seconds
                neighborMap.getOrPut(e.b) { LinkedHashMap() }[e.a] = e.seconds
            }
            adjacency[lg.line] = neighborMap.mapValues { entry -> entry.value.entries.map { it.key to it.value } }
            val order = HashMap<String, Int>()
            lg.stations.forEachIndexed { index, s -> order[s] = index }
            orderIndex[lg.line] = order
        }

        val stationLines = stationLinesAcc.mapValues { (_, v) -> v.sortedBy { it.ordinal } }
        val transferMap = HashMap<String, Int>()
        for (t in graph.transfers) {
            transferMap[transferKey(t.station, t.lineA, t.lineB)] = t.seconds
        }
        val restrictedMap = HashMap<String, RestrictedEdge>()
        for (r in graph.restricted) {
            restrictedMap[edgeKey(r.line, r.a, r.b)] = r
            restrictedMap[edgeKey(r.line, r.b, r.a)] = r
        }

        val index = DatasetIndex(
            graph = graph,
            lineById = graph.lines.associateBy { it.line },
            stationLines = stationLines,
            adjacency = adjacency,
            orderIndex = orderIndex,
            transferSeconds = transferMap,
            restricted = restrictedMap,
        )
        cached = index
        return index
    }

    private fun idx(): DatasetIndex {
        cached?.let { return it }
        synchronized(this) {
            cached?.let { return it }
            val file = findAssetOnDisk()
                ?: error("내장 지하철 데이터셋($ASSET_NAME)이 아직 로드되지 않았어요")
            return install(SubwayGraphParser.parse(file.readText(Charsets.UTF_8)))
        }
    }

    /** JVM 단위 테스트용: 작업 디렉터리에서 assets 파일을 찾는다(앱에서는 loadFromAssets 사용). */
    private fun findAssetOnDisk(): File? {
        val rel = "app/src/main/assets/$ASSET_NAME"
        var dir: File? = File(System.getProperty("user.dir") ?: ".").absoluteFile
        var depth = 0
        while (dir != null && depth < 8) {
            val direct = File(dir, "src/main/assets/$ASSET_NAME")
            if (direct.isFile) return direct
            val fromRoot = File(dir, rel)
            if (fromRoot.isFile) return fromRoot
            dir = dir.parentFile
            depth++
        }
        return null
    }

    // ---------------------------------------------------------------- queries

    fun lines(): List<SubwayLine> = SubwayLine.entries.filter { idx().lineById.containsKey(it) }

    fun stationNames(line: SubwayLine): List<String> = idx().lineById[line]?.stations.orEmpty()

    /** 역 이름(또는 id)을 정규화한다. "서울" → "서울역", "이수" → "총신대입구(이수)" 등. */
    fun resolveStationId(input: String?): String? {
        val raw = input?.trim().orEmpty()
        if (raw.isEmpty()) return null
        val names = idx().stationLines
        if (raw in names) return raw
        val noSpace = raw.replace(" ", "")
        if (noSpace in names) return noSpace
        if (noSpace.endsWith("역")) {
            val cut = noSpace.dropLast(1)
            if (cut in names) return cut
        }
        val withYeok = noSpace + "역"
        if (withYeok in names) return withYeok
        return when (noSpace) {
            "이수" -> "총신대입구(이수)"
            "서울" -> "서울역"
            else -> null
        }
    }

    fun lineNamesFor(stationName: String): List<SubwayLine> {
        val id = resolveStationId(stationName) ?: stationName
        return idx().stationLines[id].orEmpty()
    }

    fun accessFor(stationName: String): StationAccess {
        val id = resolveStationId(stationName) ?: stationName
        return stationAccess[id] ?: StationAccess(
            name = id,
            lines = lineNamesFor(id),
            recommendedExit = "1번 출구",
        )
    }

    /** 수기 큐레이션 환승 힌트(도보 분·빠른 환승 칸·엘리베이터 안내). 없으면 null. */
    fun transferHint(station: String, fromLine: SubwayLine, toLine: SubwayLine): TransferHint? {
        val id = resolveStationId(station) ?: station
        return transferHints.firstOrNull { it.station == id && it.fromLine == fromLine && it.toLine == toLine }
    }

    /** 환승 도보 시간(초). 큐레이션 힌트가 우선이고, 없으면 데이터셋의 환승 기록을 쓴다. */
    fun transferSeconds(station: String, fromLine: SubwayLine, toLine: SubwayLine): Int? {
        if (fromLine == toLine) return 0
        val id = resolveStationId(station) ?: station
        val hint = transferHints.firstOrNull { it.station == id && it.fromLine == fromLine && it.toLine == toLine }
        if (hint != null) return hint.walkMinutes * 60
        return idx().transferSeconds[transferKey(id, fromLine, toLine)]
    }

    fun allStationNames(): List<String> = idx().stationLines.keys.sorted()

    fun stationCount(): Int = idx().stationLines.size

    fun lineCount(): Int = idx().lineById.size

    /** 역 이름·초성 검색. `allowedLines` 를 주면 해당 노선이 지나는 역만 고른다. */
    fun searchStations(
        query: String,
        allowedLines: Collection<SubwayLine>? = null,
        limit: Int = 80,
    ): List<StationSearchHit> = StationSearch.search(
        stationLines = idx().stationLines,
        query = query,
        allowedLines = allowedLines?.toSet(),
        limit = limit,
    )

    // ---------------------------------------------------------------- route building

    /**
     * 한 노선의 from → to 구간을 실제 역 목록으로 만든다.
     * 지선·순환 구간도 노선 그래프 안에서 최단 정거장 경로를 찾는다. 양방향 지원.
     */
    fun buildLeg(line: SubwayLine, fromStation: String, toStation: String): TripLeg? {
        val index = idx()
        val from = resolveStationId(fromStation) ?: return null
        val to = resolveStationId(toStation) ?: return null
        if (from == to) return null
        val adj = index.adjacency[line] ?: return null
        if (adj[from] == null || adj[to] == null) return null

        // 같은 노선 안에서 정거장 수가 가장 적은 경로(BFS)
        val prev = HashMap<String, String>()
        val queue = ArrayDeque<String>()
        prev[from] = from
        queue.add(from)
        var found = false
        while (queue.isNotEmpty()) {
            val cur = queue.removeFirst()
            if (cur == to) {
                found = true
                break
            }
            for ((nb, _) in adj[cur].orEmpty()) {
                if (nb !in prev) {
                    prev[nb] = cur
                    queue.add(nb)
                }
            }
        }
        if (!found) return null

        val path = ArrayList<String>()
        var cur: String? = to
        while (cur != null) {
            path.add(cur)
            if (cur == from) break
            cur = prev[cur]
        }
        path.reverse()
        if (path.firstOrNull() != from || path.lastOrNull() != to) return null

        val order = index.orderIndex[line]
        val forward = (order?.get(from) ?: 0) <= (order?.get(to) ?: 0)

        val stops = path.mapIndexed { pos, station ->
            val secondsFromPrevious = if (pos == 0) 0 else {
                adj[path[pos - 1]]?.firstOrNull { it.first == station }?.second ?: 0
            }
            val baseDoor = index.graph.doorHints[line]?.get(station) ?: DoorSide.LEFT
            val doorSide = if (forward) baseDoor else baseDoor.flipped()
            val access = accessFor(station)
            StationStop(
                name = station,
                line = line,
                secondsFromPrevious = secondsFromPrevious,
                doorSide = doorSide,
                recommendedExit = access.recommendedExit,
                exitHasElevator = access.exitHasElevator,
                elevatorExit = access.elevatorExit,
                elevatorCarDoor = access.elevatorCarDoor,
            )
        }
        return TripLeg(
            line = line,
            stops = stops,
            directionLabel = "$to 방면",
        )
    }

    private fun secondsToWalkMinutes(seconds: Int?): Int? {
        if (seconds == null) return null
        return ((seconds + 30) / 60).coerceAtLeast(1)
    }

    /** LegSpec 목록을 환승 안내(도보 시간·빠른 환승 칸)까지 붙인 TripPlan 으로 만든다. */
    fun buildTrip(
        id: String,
        title: String,
        specs: List<LegSpec>,
        isPractice: Boolean = false,
        createdAtMs: Long = 0L,
    ): TripPlan? {
        if (specs.isEmpty()) return null
        val raw = specs.map { spec -> buildLeg(spec.line, spec.fromStation, spec.toStation) ?: return null }
        for (i in 0 until raw.size - 1) {
            if (raw[i].alightingStation.name != raw[i + 1].boardingStation.name) return null
        }
        val withTransfer = raw.mapIndexed { index, leg ->
            if (index == 0) {
                leg
            } else {
                val prev = raw[index - 1]
                val station = prev.alightingStation.name
                val hint = transferHint(station, prev.line, leg.line)
                val walkMinutes = hint?.walkMinutes
                    ?: secondsToWalkMinutes(transferSeconds(station, prev.line, leg.line))
                    ?: DEFAULT_TRANSFER_WALK_MINUTES
                leg.copy(
                    transferWalkMinutes = walkMinutes,
                    transferFastCarDoor = hint?.fastCarDoor,
                    transferElevatorGuide = hint?.elevatorGuide,
                )
            }
        }
        val finalLegs = withTransfer.mapIndexed { index, leg ->
            if (index < withTransfer.size - 1) {
                val next = withTransfer[index + 1]
                val hint = transferHint(leg.alightingStation.name, leg.line, next.line)
                val stop = leg.alightingStation.copy(
                    fastTransferCarDoor = hint?.fastCarDoor ?: leg.alightingStation.fastTransferCarDoor,
                )
                leg.copy(stops = leg.stops.dropLast(1) + stop)
            } else {
                leg
            }
        }
        return TripPlan(
            id = id,
            title = title,
            legs = finalLegs,
            isPractice = isPractice,
            createdAtMs = createdAtMs,
        )
    }

    // ---------------------------------------------------------------- internal accessors (router)

    internal fun lineGraph(line: SubwayLine): SubwayLineGraph? = idx().lineById[line]

    /** 노선 안에서 역의 이웃(이웃 역 id, 초) 목록. */
    fun neighborsOf(line: SubwayLine, station: String): List<Pair<String, Int>> =
        idx().adjacency[line]?.get(station).orEmpty()

    data class RestrictedInfo(val penaltySeconds: Int, val note: String)

    fun restrictedInfo(line: SubwayLine, a: String, b: String): RestrictedInfo? =
        idx().restricted[edgeKey(line, a, b)]?.let { RestrictedInfo(it.penaltySeconds, it.note) }

    internal fun doorHint(line: SubwayLine, station: String): DoorSide =
        idx().graph.doorHints[line]?.get(station) ?: DoorSide.LEFT

    // ---------------------------------------------------------------- sample routes

    private fun sample(
        id: String,
        title: String,
        specs: List<LegSpec>,
    ): TripPlan = buildTrip(id, title, specs, isPractice = true)
        ?: error("Invalid sample route: $id")

    /** 연습하기·바로 출발에 쓰는 대표 경로 (도봉산 출발 위주). */
    fun sampleRoutes(): List<TripPlan> = listOf(
        sample(
            "sample-dobongsan-geondae-jamsil",
            "도봉산 → 건대입구 → 잠실",
            listOf(
                LegSpec(SubwayLine.LINE7, "도봉산", "건대입구"),
                LegSpec(SubwayLine.LINE2, "건대입구", "잠실"),
            ),
        ),
        sample(
            "sample-dobongsan-changdong-seoul",
            "도봉산 → 창동 → 서울역",
            listOf(
                LegSpec(SubwayLine.LINE1, "도봉산", "창동"),
                LegSpec(SubwayLine.LINE4, "창동", "서울역"),
            ),
        ),
        sample(
            "sample-dobongsan-isu-sadang",
            "도봉산 → 이수 → 사당",
            listOf(
                LegSpec(SubwayLine.LINE7, "도봉산", "총신대입구(이수)"),
                LegSpec(SubwayLine.LINE4, "총신대입구(이수)", "사당"),
            ),
        ),
        sample(
            "sample-seoul-station-airport",
            "서울역 → 인천공항1터미널",
            listOf(LegSpec(SubwayLine.AREX, "서울역", "인천공항1터미널")),
        ),
        sample(
            "sample-gimpo-hightech",
            "김포공항 → 고속터미널",
            listOf(LegSpec(SubwayLine.LINE9, "김포공항", "고속터미널")),
        ),
    )

    fun sampleRoute(id: String): TripPlan? = sampleRoutes().firstOrNull { it.id == id }
}
