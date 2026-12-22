package com.subwayglass.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeoulSubwayDatasetTest {

    @Test
    fun sampleRoutesAreValidAndCoverDobongArea() {
        val routes = SeoulSubwayDataset.sampleRoutes()
        assertEquals(5, routes.size)
        val first = routes.first()
        assertEquals("도봉산", first.originName)
        assertEquals("잠실", first.destinationName)
        assertEquals(2, first.legs.size)
        assertEquals(SubwayLine.LINE7, first.legs[0].line)
        assertEquals(SubwayLine.LINE2, first.legs[1].line)
        assertEquals("건대입구", first.legs[0].alightingStation.name)
        assertEquals("건대입구", first.legs[1].boardingStation.name)

        // 환승 정보가 구간에 붙는다
        assertEquals(4, first.legs[1].transferWalkMinutes)
        assertEquals("3-1", first.legs[0].alightingStation.fastTransferCarDoor)
        assertEquals("잠실 방면", first.legs[1].directionLabel)
        assertEquals("3번 출구", first.legs[1].alightingStation.recommendedExit)
        assertTrue(routes.all { it.legs.isNotEmpty() && it.totalStops > 0 })
    }

    @Test
    fun buildLegSupportsBothDirections() {
        val forward = SeoulSubwayDataset.buildLeg(SubwayLine.LINE2, "건대입구", "잠실")!!
        val backward = SeoulSubwayDataset.buildLeg(SubwayLine.LINE2, "잠실", "건대입구")!!
        assertEquals(listOf("건대입구", "구의", "강변", "잠실나루", "잠실"), forward.stops.map { it.name })
        assertEquals(listOf("잠실", "잠실나루", "강변", "구의", "건대입구"), backward.stops.map { it.name })
        assertEquals(forward.rideSeconds, backward.rideSeconds)
        assertEquals("잠실 방면", forward.directionLabel)
        assertEquals("건대입구 방면", backward.directionLabel)
        // 문 방향은 역 방향에서 뒤집힌다
        assertEquals(forward.boardingStation.doorSide.flipped(), backward.boardingStation.doorSide)
        assertNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE2, "잠실", "잠실"))
        assertNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE2, "없는역", "잠실"))
    }

    @Test
    fun buildTripRejectsBrokenContinuity() {
        val broken = SeoulSubwayDataset.buildTrip(
            id = "broken",
            title = "broken",
            specs = listOf(
                LegSpec(SubwayLine.LINE7, "도봉산", "건대입구"),
                LegSpec(SubwayLine.LINE2, "강남", "잠실"),
            ),
        )
        assertNull(broken)
        assertNull(SeoulSubwayDataset.buildTrip("empty", "empty", emptyList()))
    }

    @Test
    fun requiredStationsAndHintsExist() {
        val required = listOf(
            "도봉산", "도봉", "방학", "창동", "노원", "태릉입구", "건대입구", "성수",
            "동대문", "종로3가", "서울역", "강남", "잠실", "사당", "고속터미널",
            "김포공항", "인천공항1터미널",
        )
        val all = SeoulSubwayDataset.allStationNames().toSet()
        required.forEach { station -> assertTrue("missing $station", all.contains(station)) }

        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.LINE7), SeoulSubwayDataset.lineNamesFor("도봉산"))
        assertEquals(listOf(SubwayLine.LINE2, SubwayLine.LINE4), SeoulSubwayDataset.lineNamesFor("사당"))
        assertTrue(SeoulSubwayDataset.lineNamesFor("인천공항1터미널").contains(SubwayLine.AREX))

        val access = SeoulSubwayDataset.accessFor("잠실")
        assertEquals("3번 출구", access.recommendedExit)
        assertTrue(access.exitHasElevator)
        assertNotNull(access.elevatorExit)

        val hint = SeoulSubwayDataset.transferHint("창동", SubwayLine.LINE1, SubwayLine.LINE4)
        assertNotNull(hint)
        assertEquals(4, hint!!.walkMinutes)
        assertEquals("3-4", hint.fastCarDoor)
        assertNull(SeoulSubwayDataset.transferHint("창동", SubwayLine.LINE1, SubwayLine.LINE9))
    }

    @Test
    fun customMultiLegTripCarriesTransferWalkAndExitHints() {
        val plan = SeoulSubwayDataset.buildTrip(
            id = "custom",
            title = "도봉산 → 이수 → 사당",
            specs = listOf(
                LegSpec(SubwayLine.LINE7, "도봉산", "총신대입구(이수)"),
                LegSpec(SubwayLine.LINE4, "총신대입구(이수)", "사당"),
            ),
        )!!
        assertEquals(2, plan.legs.size)
        assertEquals(3, plan.legs[1].transferWalkMinutes)
        assertEquals("2-3", plan.legs[0].alightingStation.fastTransferCarDoor)
        assertEquals("10번 출구", plan.destinationName.let { SeoulSubwayDataset.accessFor(it).recommendedExit })
        assertFalse(plan.legs[1].stops.size < 2)
    }

    @Test
    fun everyLineColorIsOpaqueAndDistinct() {
        val colors = SubwayLine.entries.map { it.colorArgb and 0xFFFFFFFFL }
        assertEquals(colors.size, colors.distinct().size)
        assertTrue(SubwayLine.entries.all { ((it.colorArgb ushr 24) and 0xFFL) == 0xFFL })
    }

    // ---------------------------------------------------------------- v2.0.0 전 노선 그래프 검증

    private val expectedStationsPerLine: Map<SubwayLine, Int> = mapOf(
        SubwayLine.LINE1 to 102,
        SubwayLine.LINE2 to 51,
        SubwayLine.LINE3 to 44,
        SubwayLine.LINE4 to 51,
        SubwayLine.LINE5 to 56,
        SubwayLine.LINE6 to 39,
        SubwayLine.LINE7 to 53,
        SubwayLine.LINE8 to 24,
        SubwayLine.LINE9 to 38,
        SubwayLine.GYEONGUI_JUNGANG to 57,
        SubwayLine.SUIN_BUNDANG to 63,
        SubwayLine.SHINBUNDANG to 16,
        SubwayLine.GYEONGCHUN to 25,
        SubwayLine.AREX to 14,
        SubwayLine.UI_SINSEOL to 13,
        SubwayLine.SINLIM to 11,
        SubwayLine.SEOHAE to 21,
        SubwayLine.GIMPO_GOLD to 10,
        SubwayLine.INCHEON1 to 33,
        SubwayLine.INCHEON2 to 27,
        SubwayLine.GTX_A to 9,
        SubwayLine.UIJEONGBU to 15,
        SubwayLine.YONGIN_EVERLINE to 15,
        SubwayLine.GYEONGGANG to 12,
    )

    @Test
    fun fullMetropolitanGraphIsCompleteAndValid() {
        assertEquals(24, SeoulSubwayDataset.lineCount())
        assertEquals(24, expectedStationsPerLine.size)
        assertEquals(24, SeoulSubwayDataset.lines().size)

        expectedStationsPerLine.forEach { (line, expectedCount) ->
            val names = SeoulSubwayDataset.stationNames(line)
            assertEquals("${line.label} 역 수", expectedCount, names.size)
            assertEquals("${line.label} 중복 역", names.size, names.toSet().size)
        }

        val all = SeoulSubwayDataset.allStationNames()
        assertTrue("unique stations=${all.size}", all.size in 650..780)
        assertEquals(655, all.size)
        all.forEach { station ->
            assertTrue("노선 없는 역 $station", SeoulSubwayDataset.lineNamesFor(station).isNotEmpty())
        }

        // 구간 무결성: 매달린 간선 없음, 양방향 대칭, 노선별 연결 요소 수 확인
        expectedStationsPerLine.keys.forEach { line ->
            val names = SeoulSubwayDataset.stationNames(line).toSet()
            names.forEach { station ->
                val neighbors = SeoulSubwayDataset.neighborsOf(line, station)
                assertTrue("${line.label} $station 이웃 없음", neighbors.isNotEmpty())
                neighbors.forEach { (nb, sec) ->
                    assertTrue("${line.label} $station→$nb 시간", sec > 0)
                    assertTrue("${line.label} $nb→$station 역방향 없음", names.contains(nb))
                    assertTrue(
                        "${line.label} $station→$nb 비대칭",
                        SeoulSubwayDataset.neighborsOf(line, nb).any { it.first == station },
                    )
                }
            }
            val components = countComponents(line, names)
            val expectedComponents = if (line == SubwayLine.GTX_A) 2 else 1
            assertEquals("${line.label} 연결 요소", expectedComponents, components)
        }
    }

    private fun countComponents(line: SubwayLine, names: Set<String>): Int {
        val seen = HashSet<String>()
        var count = 0
        for (start in names) {
            if (!seen.add(start)) continue
            count += 1
            val queue = ArrayDeque<String>()
            queue.add(start)
            while (queue.isNotEmpty()) {
                val cur = queue.removeFirst()
                for ((nb, _) in SeoulSubwayDataset.neighborsOf(line, cur)) {
                    if (seen.add(nb)) queue.add(nb)
                }
            }
        }
        return count
    }

    @Test
    fun officialLineColorsMatchSignagePalette() {
        val expected = mapOf(
            SubwayLine.LINE1 to 0xFF0052A4,
            SubwayLine.LINE2 to 0xFF00A84D,
            SubwayLine.LINE3 to 0xFFEF7C1C,
            SubwayLine.LINE4 to 0xFF00A5DE,
            SubwayLine.LINE5 to 0xFF996CAC,
            SubwayLine.LINE6 to 0xFFCD7C2F,
            SubwayLine.LINE7 to 0xFF747F00,
            SubwayLine.LINE8 to 0xFFE6186C,
            SubwayLine.LINE9 to 0xFFBDB092,
            SubwayLine.GYEONGUI_JUNGANG to 0xFF77C4A3,
            SubwayLine.SUIN_BUNDANG to 0xFFF5A200,
            SubwayLine.SHINBUNDANG to 0xFFD4003B,
            SubwayLine.GYEONGCHUN to 0xFF0C8E72,
            SubwayLine.AREX to 0xFF0090D2,
            SubwayLine.UI_SINSEOL to 0xFFB0CE18,
            SubwayLine.SINLIM to 0xFF6789CA,
            SubwayLine.SEOHAE to 0xFF81A914,
            SubwayLine.GIMPO_GOLD to 0xFFA17800,
            SubwayLine.INCHEON1 to 0xFF7CA8D5,
            SubwayLine.INCHEON2 to 0xFFED8B00,
            SubwayLine.GTX_A to 0xFF9A6292,
            SubwayLine.UIJEONGBU to 0xFFFDA600,
            SubwayLine.YONGIN_EVERLINE to 0xFF509F22,
            SubwayLine.GYEONGGANG to 0xFF003DA5,
        )
        assertEquals(24, expected.size)
        expected.forEach { (line, color) ->
            assertEquals("${line.label} 공식 색상", color, line.colorArgb)
        }
    }

    @Test
    fun coreTransferStationsListEveryOfficialLine() {
        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.LINE4), SeoulSubwayDataset.lineNamesFor("창동"))
        assertEquals(
            listOf(SubwayLine.LINE1, SubwayLine.LINE4, SubwayLine.GYEONGUI_JUNGANG, SubwayLine.AREX, SubwayLine.GTX_A),
            SeoulSubwayDataset.lineNamesFor("서울역"),
        )
        assertEquals(
            listOf(SubwayLine.LINE5, SubwayLine.LINE9, SubwayLine.AREX, SubwayLine.SEOHAE, SubwayLine.GIMPO_GOLD),
            SeoulSubwayDataset.lineNamesFor("김포공항"),
        )
        assertEquals(
            listOf(SubwayLine.LINE2, SubwayLine.LINE5, SubwayLine.GYEONGUI_JUNGANG, SubwayLine.SUIN_BUNDANG),
            SeoulSubwayDataset.lineNamesFor("왕십리"),
        )
        assertEquals(
            listOf(SubwayLine.LINE3, SubwayLine.LINE7, SubwayLine.LINE9),
            SeoulSubwayDataset.lineNamesFor("고속터미널"),
        )
        // 추가로 자주 쓰는 환승역·신규 환승역도 정확한 노선 집합을 갖는다
        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.LINE3, SubwayLine.LINE5), SeoulSubwayDataset.lineNamesFor("종로3가"))
        assertEquals(listOf(SubwayLine.LINE2, SubwayLine.LINE4, SubwayLine.LINE5), SeoulSubwayDataset.lineNamesFor("동대문역사문화공원"))
        assertEquals(
            listOf(SubwayLine.LINE5, SubwayLine.LINE6, SubwayLine.GYEONGUI_JUNGANG, SubwayLine.AREX),
            SeoulSubwayDataset.lineNamesFor("공덕"),
        )
        assertEquals(
            listOf(SubwayLine.LINE6, SubwayLine.GYEONGUI_JUNGANG, SubwayLine.AREX),
            SeoulSubwayDataset.lineNamesFor("디지털미디어시티"),
        )
        assertEquals(
            listOf(SubwayLine.LINE3, SubwayLine.LINE6, SubwayLine.GTX_A),
            SeoulSubwayDataset.lineNamesFor("연신내"),
        )
        assertEquals(
            listOf(SubwayLine.LINE3, SubwayLine.GYEONGUI_JUNGANG, SubwayLine.SEOHAE, SubwayLine.GTX_A),
            SeoulSubwayDataset.lineNamesFor("대곡"),
        )
        assertEquals(
            listOf(SubwayLine.LINE3, SubwayLine.SUIN_BUNDANG, SubwayLine.GTX_A),
            SeoulSubwayDataset.lineNamesFor("수서"),
        )
        assertEquals(
            listOf(SubwayLine.LINE1, SubwayLine.GYEONGUI_JUNGANG, SubwayLine.SUIN_BUNDANG, SubwayLine.GYEONGCHUN),
            SeoulSubwayDataset.lineNamesFor("청량리"),
        )
        assertEquals(
            listOf(SubwayLine.LINE1, SubwayLine.GYEONGUI_JUNGANG, SubwayLine.GYEONGCHUN),
            SeoulSubwayDataset.lineNamesFor("회기"),
        )
        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.GYEONGCHUN), SeoulSubwayDataset.lineNamesFor("광운대"))
        assertEquals(listOf(SubwayLine.LINE8, SubwayLine.GYEONGCHUN), SeoulSubwayDataset.lineNamesFor("별내"))
        assertEquals(listOf(SubwayLine.SHINBUNDANG, SubwayLine.GYEONGGANG), SeoulSubwayDataset.lineNamesFor("판교"))
        assertEquals(listOf(SubwayLine.INCHEON1, SubwayLine.INCHEON2), SeoulSubwayDataset.lineNamesFor("인천시청"))
        assertEquals(listOf(SubwayLine.AREX, SubwayLine.INCHEON1), SeoulSubwayDataset.lineNamesFor("계양"))
        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.INCHEON1), SeoulSubwayDataset.lineNamesFor("부평"))
        assertEquals(listOf(SubwayLine.SUIN_BUNDANG, SubwayLine.INCHEON1), SeoulSubwayDataset.lineNamesFor("원인재"))
        assertEquals(listOf(SubwayLine.LINE7, SubwayLine.INCHEON2), SeoulSubwayDataset.lineNamesFor("석남"))
        assertEquals(listOf(SubwayLine.LINE4, SubwayLine.SUIN_BUNDANG, SubwayLine.SEOHAE), SeoulSubwayDataset.lineNamesFor("초지"))

        // 같은 이름이지만 환승이 아닌 다른 역(2호선 신촌 vs 경의중앙선 신촌, 5호선 양평 vs 경의중앙선 양평)
        assertEquals(listOf(SubwayLine.LINE2), SeoulSubwayDataset.lineNamesFor("신촌"))
        assertEquals(listOf(SubwayLine.GYEONGUI_JUNGANG), SeoulSubwayDataset.lineNamesFor("신촌(경의중앙선)"))
        assertEquals(listOf(SubwayLine.LINE5), SeoulSubwayDataset.lineNamesFor("양평"))
        assertEquals(listOf(SubwayLine.GYEONGUI_JUNGANG), SeoulSubwayDataset.lineNamesFor("양평(경의중앙선)"))
        assertNull(SeoulSubwayDataset.transferSeconds("신촌", SubwayLine.LINE2, SubwayLine.GYEONGUI_JUNGANG))
        assertNull(SeoulSubwayDataset.transferSeconds("양평", SubwayLine.LINE5, SubwayLine.GYEONGUI_JUNGANG))
    }

    @Test
    fun extensionsAndBranchesAreAttachedToTheRightLine() {
        // 1호선: 연천 연장 + 신창/인천/서동탄/광명 지선
        listOf("연천", "신창", "인천", "서동탄", "광명").forEach { station ->
            assertTrue("$station 는 1호선", SeoulSubwayDataset.lineNamesFor(station).contains(SubwayLine.LINE1))
        }
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE1, "병점", "서동탄"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE1, "금천구청", "광명"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE1, "구로", "인천"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE1, "연천", "신창"))
        // 2호선: 성수지선·신정지선
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE2, "성수", "신설동"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE2, "신도림", "까치산"))
        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.LINE2, SubwayLine.UI_SINSEOL), SeoulSubwayDataset.lineNamesFor("신설동"))
        // 4호선 진접선, 5호선 하남선·마천지선, 8호선 별내선
        assertEquals(listOf(SubwayLine.LINE4), SeoulSubwayDataset.lineNamesFor("진접"))
        assertEquals(listOf(SubwayLine.LINE4), SeoulSubwayDataset.lineNamesFor("오남"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE5, "강동", "하남검단산"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.LINE5, "강동", "마천"))
        assertEquals(listOf(SubwayLine.LINE8, SubwayLine.GYEONGCHUN), SeoulSubwayDataset.lineNamesFor("별내"))
        assertEquals(listOf(SubwayLine.LINE8), SeoulSubwayDataset.lineNamesFor("다산"))
        assertEquals(listOf(SubwayLine.LINE8), SeoulSubwayDataset.lineNamesFor("암사역사공원"))
        // 인천1호선 검단호수공원 연장, 7호선 석남, 9호선 중앙보훈병원
        assertEquals(listOf(SubwayLine.INCHEON1), SeoulSubwayDataset.lineNamesFor("검단호수공원"))
        assertEquals(listOf(SubwayLine.INCHEON1), SeoulSubwayDataset.lineNamesFor("신검단중앙"))
        assertEquals(listOf(SubwayLine.LINE7, SubwayLine.INCHEON2), SeoulSubwayDataset.lineNamesFor("석남"))
        assertEquals(listOf(SubwayLine.LINE9), SeoulSubwayDataset.lineNamesFor("중앙보훈병원"))
        // 수인분당선 청량리, 경춘선 청량리·회기·광운대
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.SUIN_BUNDANG, "청량리", "인천"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.GYEONGCHUN, "청량리", "춘천"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.GYEONGCHUN, "회기", "춘천"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.GYEONGCHUN, "상봉", "광운대"))
        // GTX-A: 운정중앙~서울역 / 수서~동탄 분리 구간 (서로 직접 이어지지 않는다)
        assertEquals(listOf(SubwayLine.GTX_A), SeoulSubwayDataset.lineNamesFor("운정중앙"))
        assertTrue(SeoulSubwayDataset.lineNamesFor("수서").contains(SubwayLine.GTX_A))
        assertEquals(listOf(SubwayLine.GTX_A), SeoulSubwayDataset.lineNamesFor("동탄"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.GTX_A, "운정중앙", "서울역"))
        assertNotNull(SeoulSubwayDataset.buildLeg(SubwayLine.GTX_A, "수서", "동탄"))
        assertNull(SeoulSubwayDataset.buildLeg(SubwayLine.GTX_A, "서울역", "수서"))
        // 나머지 노선 대표 역
        assertEquals(listOf(SubwayLine.SINLIM), SeoulSubwayDataset.lineNamesFor("관악산"))
        assertEquals(listOf(SubwayLine.UI_SINSEOL), SeoulSubwayDataset.lineNamesFor("북한산우이"))
        assertEquals(listOf(SubwayLine.SEOHAE), SeoulSubwayDataset.lineNamesFor("원시"))
        assertEquals(listOf(SubwayLine.GIMPO_GOLD), SeoulSubwayDataset.lineNamesFor("양촌"))
        assertEquals(listOf(SubwayLine.UIJEONGBU), SeoulSubwayDataset.lineNamesFor("탑석"))
        assertEquals(listOf(SubwayLine.YONGIN_EVERLINE), SeoulSubwayDataset.lineNamesFor("전대·에버랜드"))
        assertEquals(listOf(SubwayLine.GYEONGGANG), SeoulSubwayDataset.lineNamesFor("여주"))
    }

    @Test
    fun transferWalkSecondsUseCuratedHintsFirstThenDataset() {
        // 수기 큐레이션: 창동 1↔4 4분
        assertEquals(240, SeoulSubwayDataset.transferSeconds("창동", SubwayLine.LINE1, SubwayLine.LINE4))
        // 데이터셋(서울 열린데이터광장 환승역거리): 신설동 1↔2 403초
        assertEquals(403, SeoulSubwayDataset.transferSeconds("신설동", SubwayLine.LINE1, SubwayLine.LINE2))
        // 같은 노선은 0초, 없는 조합은 null
        assertEquals(0, SeoulSubwayDataset.transferSeconds("창동", SubwayLine.LINE1, SubwayLine.LINE1))
        assertNull(SeoulSubwayDataset.transferSeconds("창동", SubwayLine.LINE1, SubwayLine.LINE9))
        // 새로 추가한 환승 조합(청량리 1↔수인분당, 회기 1↔경춘, 광운대 1↔경춘)도 값이 있다
        assertNotNull(SeoulSubwayDataset.transferSeconds("청량리", SubwayLine.LINE1, SubwayLine.SUIN_BUNDANG))
        assertNotNull(SeoulSubwayDataset.transferSeconds("회기", SubwayLine.LINE1, SubwayLine.GYEONGCHUN))
        assertNotNull(SeoulSubwayDataset.transferSeconds("광운대", SubwayLine.LINE1, SubwayLine.GYEONGCHUN))
        assertNotNull(SeoulSubwayDataset.transferSeconds("서울역", SubwayLine.LINE1, SubwayLine.GTX_A))
    }
}
