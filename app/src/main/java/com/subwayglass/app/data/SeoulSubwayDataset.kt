package com.subwayglass.app.data

/**
 * 내장 서울 지하철 샘플 데이터셋.
 *
 * 진우님의 생활권(도봉구 도봉산역)을 중심으로 1·2·4·7·9호선·공항철도의 주요 역과
 * 구간 소요 시간(초), 출구·내리는 문·빠른 환승·엘리베이터 힌트를 담았다.
 * API 키 없이도 연습하기와 오프라인 `예상` 안내가 바로 동작하도록 하는 용도다.
 * 실시간 도착 정보는 서울 열린데이터광장 API를 통해 별도로 조회한다.
 */
object SeoulSubwayDataset {

    const val DEFAULT_TRANSFER_WALK_MINUTES = 4

    private fun ls(name: String, secondsToNext: Int, doorSide: DoorSide = DoorSide.LEFT) =
        LineStation(name, secondsToNext, doorSide)

    private fun l1(): List<LineStation> = listOf(
        ls("도봉산", 120), ls("도봉", 110), ls("방학", 110), ls("창동", 120, DoorSide.RIGHT),
        ls("녹천", 120), ls("월계", 120), ls("광운대", 120), ls("석계", 120),
        ls("신이문", 110), ls("외대앞", 90), ls("회기", 100), ls("청량리", 110),
        ls("제기동", 100), ls("신설동", 100), ls("동묘앞", 90), ls("동대문", 90),
        ls("종로5가", 80), ls("종로3가", 90), ls("종각", 90), ls("시청", 90),
        ls("서울역", 0, DoorSide.RIGHT),
    )

    private fun l2(): List<LineStation> = listOf(
        ls("건대입구", 120, DoorSide.RIGHT), ls("구의", 110), ls("강변", 120), ls("잠실나루", 110),
        ls("잠실", 120, DoorSide.RIGHT), ls("신천", 100), ls("종합운동장", 110), ls("삼성", 110),
        ls("선릉", 120), ls("역삼", 110), ls("강남", 120, DoorSide.RIGHT), ls("교대", 110),
        ls("서초", 110), ls("방배", 120), ls("사당", 130, DoorSide.RIGHT), ls("낙성대", 120),
        ls("서울대입구", 110), ls("봉천", 110), ls("신림", 110), ls("신대방", 120),
        ls("구로디지털단지", 120), ls("대림", 120), ls("신도림", 120), ls("문래", 110),
        ls("영등포구청", 110), ls("당산", 130), ls("합정", 130), ls("홍대입구", 120),
        ls("신촌", 110), ls("이대", 100), ls("아현", 100), ls("충정로", 100),
        ls("시청", 100), ls("을지로입구", 90), ls("을지로3가", 90), ls("을지로4가", 90),
        ls("동대문역사문화공원", 110), ls("신당", 100), ls("상왕십리", 100), ls("왕십리", 110),
        ls("한양대", 100), ls("뚝섬", 100), ls("성수", 0),
    )

    private fun l4(): List<LineStation> = listOf(
        ls("창동", 110, DoorSide.RIGHT), ls("쌍문", 110), ls("수유", 110), ls("미아", 110),
        ls("미아사거리", 120), ls("길음", 120), ls("성신여대입구", 120), ls("한성대입구", 110),
        ls("혜화", 110), ls("동대문", 110), ls("동대문역사문화공원", 110), ls("충무로", 100),
        ls("명동", 90), ls("회현", 80), ls("서울역", 110, DoorSide.RIGHT), ls("숙대입구", 110),
        ls("삼각지", 110), ls("신용산", 110), ls("이촌", 130), ls("동작", 130),
        ls("총신대입구(이수)", 120), ls("사당", 0, DoorSide.RIGHT),
    )

    private fun l7(): List<LineStation> = listOf(
        ls("도봉산", 120, DoorSide.LEFT), ls("수락산", 110), ls("마들", 120),
        ls("노원", 130, DoorSide.RIGHT), ls("중계", 110), ls("하계", 110), ls("공릉", 120),
        ls("태릉입구", 130), ls("먹골", 100), ls("중화", 110), ls("상봉", 120),
        ls("면목", 100), ls("사가정", 100), ls("용마산", 100), ls("중곡", 100),
        ls("군자", 120), ls("어린이대공원", 110), ls("건대입구", 130, DoorSide.RIGHT),
        ls("뚝섬유원지", 110), ls("청담", 120), ls("강남구청", 110), ls("학동", 100),
        ls("논현", 110), ls("반포", 120), ls("고속터미널", 130, DoorSide.RIGHT),
        ls("내방", 110), ls("총신대입구(이수)", 0, DoorSide.RIGHT),
    )

    private fun l9(): List<LineStation> = listOf(
        ls("김포공항", 110, DoorSide.RIGHT), ls("공항시장", 100), ls("신방화", 100),
        ls("마곡나루", 120), ls("양천향교", 110), ls("가양", 120), ls("증미", 110),
        ls("등촌", 100), ls("염창", 110), ls("신목동", 100), ls("선유도", 110),
        ls("당산", 130), ls("국회의사당", 110), ls("여의도", 120), ls("샛강", 100),
        ls("노량진", 110), ls("노들", 100), ls("흑석", 100), ls("동작", 120),
        ls("구반포", 110), ls("신반포", 100), ls("고속터미널", 120, DoorSide.RIGHT),
        ls("사평", 100), ls("신논현", 100), ls("언주", 100), ls("선정릉", 110),
        ls("삼성중앙", 100), ls("봉은사", 110), ls("종합운동장", 0),
    )

    private fun arex(): List<LineStation> = listOf(
        ls("서울역", 210, DoorSide.RIGHT), ls("공덕", 150), ls("홍대입구", 170),
        ls("디지털미디어시티", 180), ls("마곡나루", 170), ls("김포공항", 180),
        ls("계양", 240), ls("검암", 210), ls("청라국제도시", 180), ls("영종", 240),
        ls("운서", 240), ls("공항화물청사", 150), ls("인천공항1터미널", 180, DoorSide.RIGHT),
        ls("인천공항2터미널", 0),
    )

    private val lineDefinitions: Map<SubwayLine, List<LineStation>> = mapOf(
        SubwayLine.LINE1 to l1(),
        SubwayLine.LINE2 to l2(),
        SubwayLine.LINE4 to l4(),
        SubwayLine.LINE7 to l7(),
        SubwayLine.LINE9 to l9(),
        SubwayLine.AREX to arex(),
    )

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
        StationAccess("강남", listOf(SubwayLine.LINE2), "11번 출구", true, "8번 출구 엘리베이터", "2호선 4-1"),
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

    // ---------------------------------------------------------------- queries

    fun lines(): List<SubwayLine> = lineDefinitions.keys.toList()

    fun lineStations(line: SubwayLine): List<LineStation> = lineDefinitions[line].orEmpty()

    fun stationNames(line: SubwayLine): List<String> = lineStations(line).map { it.name }

    fun lineNamesFor(stationName: String): List<SubwayLine> =
        lineDefinitions.entries.filter { entry -> entry.value.any { it.name == stationName } }.map { it.key }

    fun accessFor(stationName: String): StationAccess =
        stationAccess[stationName] ?: StationAccess(
            name = stationName,
            lines = lineNamesFor(stationName),
            recommendedExit = "1번 출구",
        )

    fun transferHint(station: String, fromLine: SubwayLine, toLine: SubwayLine): TransferHint? =
        transferHints.firstOrNull { it.station == station && it.fromLine == fromLine && it.toLine == toLine }

    fun allStationNames(): List<String> =
        lineDefinitions.values.flatten().map { it.name }.distinct().sorted()

    // ---------------------------------------------------------------- route building

    /** 한 노선의 from → to 구간을 실제 역 목록으로 만든다. 양방향 지원. */
    fun buildLeg(line: SubwayLine, fromStation: String, toStation: String): TripLeg? {
        val stations = lineDefinitions[line] ?: return null
        val fromIdx = stations.indexOfFirst { it.name == fromStation }
        val toIdx = stations.indexOfFirst { it.name == toStation }
        if (fromIdx < 0 || toIdx < 0 || fromIdx == toIdx) return null
        val forward = fromIdx < toIdx
        val indices: List<Int> = if (forward) (fromIdx..toIdx).toList() else (fromIdx downTo toIdx).toList()
        val stops = indices.mapIndexed { pos, idx ->
            val station = stations[idx]
            val secondsFromPrevious = when {
                pos == 0 -> 0
                forward -> stations[idx - 1].secondsToNext
                else -> stations[idx].secondsToNext
            }
            val doorSide = if (forward) station.doorSide else station.doorSide.flipped()
            val access = accessFor(station.name)
            StationStop(
                name = station.name,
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
            directionLabel = "${toStation} 방면",
        )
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
        // 환승 구간 정보(이전 구간 하차역 기준) 부착
        val withTransfer = raw.mapIndexed { index, leg ->
            if (index == 0) {
                leg
            } else {
                val prev = raw[index - 1]
                val hint = transferHint(prev.alightingStation.name, prev.line, leg.line)
                leg.copy(
                    transferWalkMinutes = hint?.walkMinutes ?: DEFAULT_TRANSFER_WALK_MINUTES,
                    transferFastCarDoor = hint?.fastCarDoor,
                    transferElevatorGuide = hint?.elevatorGuide,
                )
            }
        }
        // 환승역 하차 칸(빠른 환승)을 이전 구간 마지막 정차역에 표시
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
