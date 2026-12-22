package com.subwayglass.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SubwayRouterTest {

    private fun plan(from: String, to: String): RoutePlan =
        SubwayRouter.plan(from, to) ?: error("경로 없음: $from → $to")

    private fun assertLegsChain(option: RouteOption) {
        assertTrue(option.legs.isNotEmpty())
        for (i in 0 until option.legs.size - 1) {
            assertEquals(
                "구간 연결 끊김: ${option.legs[i].toStation} → ${option.legs[i + 1].fromStation}",
                option.legs[i].toStation,
                option.legs[i + 1].fromStation,
            )
        }
        option.legs.forEach { leg ->
            assertTrue(leg.stops.size >= 2)
            assertEquals(leg.fromStation, leg.stops.first())
            assertEquals(leg.toStation, leg.stops.last())
            assertTrue(leg.rideSeconds > 0)
            assertTrue(leg.stopCount == leg.stops.size - 1)
        }
        assertEquals(option.legs.size - 1, option.transferCount)
    }

    private fun assertBuildable(from: String, to: String, option: RouteOption) {
        val trip = SeoulSubwayDataset.buildTrip(
            id = "route-test",
            title = "$from → $to",
            specs = option.specs,
        )
        assertNotNull("TripPlan 생성 실패: $from → $to", trip)
        assertEquals(from, trip!!.originName)
        assertEquals(to, trip.destinationName)
        assertEquals(option.totalStops, trip.totalStops)
        assertEquals(option.rideSeconds, trip.totalRideSeconds)
        assertEquals(option.legs.size, trip.legs.size)
    }

    private fun legLines(option: RouteOption): List<SubwayLine> = option.legs.map { it.line }

    @Test
    fun routesAcrossNewlyAddedLines() {
        // 도봉 → 강남: 최소 시간은 1호선 도봉→도봉산 + 7호선 도봉산→논현 + 신분당선 논현→강남 (환승 2회, 25정거장)
        val dobongGangnam = plan("도봉", "강남")
        assertEquals("도봉", dobongGangnam.fromStation)
        assertEquals("강남", dobongGangnam.toStation)
        val dobongFast = dobongGangnam.fastest
        assertLegsChain(dobongFast)
        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.LINE7, SubwayLine.SHINBUNDANG), legLines(dobongFast))
        assertEquals("도봉산", dobongFast.legs[0].toStation)
        assertEquals("논현", dobongFast.legs[1].toStation)
        assertEquals(25, dobongFast.totalStops)
        assertEquals(2, dobongFast.transferCount)
        assertEquals(3557, dobongFast.totalSeconds)
        assertBuildable("도봉", "강남", dobongFast)
        // 최소 환승은 1호선 도봉→신설동 + 2호선 신설동→강남 (환승 1회, 27정거장)
        assertEquals(1, dobongGangnam.minTransfer.transferCount)
        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.LINE2), legLines(dobongGangnam.minTransfer))
        assertEquals("신설동", dobongGangnam.minTransfer.legs[0].toStation)
        assertEquals(27, dobongGangnam.minTransfer.totalStops)
        assertEquals(403, dobongGangnam.minTransfer.transferWalkSeconds)
        assertEquals(62, dobongGangnam.minTransfer.totalMinutes)
        assertBuildable("도봉", "강남", dobongGangnam.minTransfer)

        // 연천 → 서울역: 1호선 연천 연장 구간 직행 (환승 0)
        val yeoncheon = plan("연천", "서울역").fastest
        assertLegsChain(yeoncheon)
        assertEquals(listOf(SubwayLine.LINE1), legLines(yeoncheon))
        assertEquals(36, yeoncheon.totalStops)
        assertEquals(0, yeoncheon.transferCount)
        assertEquals(5650, yeoncheon.rideSeconds)
        assertBuildable("연천", "서울역", yeoncheon)

        // 별내 → 잠실: 8호선 별내선 직행
        val byeollae = plan("별내", "잠실").fastest
        assertLegsChain(byeollae)
        assertEquals(listOf(SubwayLine.LINE8), legLines(byeollae))
        assertEquals(10, byeollae.totalStops)
        assertEquals(1580, byeollae.rideSeconds)
        assertBuildable("별내", "잠실", byeollae)

        // 검단호수공원 → 강남: 인천1호선(검단 연장) → 공항철도(계양) → 4호선(서울역) → 2호선(사당)
        val geomdan = plan("검단호수공원", "강남")
        val geomdanFast = geomdan.fastest
        assertLegsChain(geomdanFast)
        assertEquals(
            listOf(SubwayLine.INCHEON1, SubwayLine.AREX, SubwayLine.LINE4, SubwayLine.LINE2),
            legLines(geomdanFast),
        )
        assertEquals("계양", geomdanFast.legs[0].toStation)
        assertEquals("서울역", geomdanFast.legs[1].toStation)
        assertEquals("사당", geomdanFast.legs[2].toStation)
        assertEquals(20, geomdanFast.totalStops)
        assertEquals(3, geomdanFast.transferCount)
        assertBuildable("검단호수공원", "강남", geomdanFast)
        // 최소 환승은 인천1호선 → 공항철도(계양) → 2호선(홍대입구) 2회 환승
        assertEquals(2, geomdan.minTransfer.transferCount)
        assertEquals(listOf(SubwayLine.INCHEON1, SubwayLine.AREX, SubwayLine.LINE2), legLines(geomdan.minTransfer))
        assertEquals("홍대입구", geomdan.minTransfer.legs[1].toStation)
        assertEquals(24, geomdan.minTransfer.totalStops)
        assertBuildable("검단호수공원", "강남", geomdan.minTransfer)

        // 운정중앙 → 서울역: GTX-A 북부 구간 직행
        val unjeong = plan("운정중앙", "서울역").fastest
        assertLegsChain(unjeong)
        assertEquals(listOf(SubwayLine.GTX_A), legLines(unjeong))
        assertEquals(listOf("운정중앙", "킨텍스", "대곡", "연신내", "서울역"), unjeong.legs[0].stops)
        assertEquals(1142, unjeong.rideSeconds)
        assertEquals(20, unjeong.totalMinutes)
        assertBuildable("운정중앙", "서울역", unjeong)

        // 수서 → 동탄: GTX-A 남부 구간 직행
        val dongtan = plan("수서", "동탄").fastest
        assertLegsChain(dongtan)
        assertEquals(listOf(SubwayLine.GTX_A), legLines(dongtan))
        assertEquals(listOf("수서", "성남", "구성", "동탄"), dongtan.legs[0].stops)
        assertEquals(1191, dongtan.rideSeconds)
        assertBuildable("수서", "동탄", dongtan)

        // 김포공항 → 인천공항1터미널: 공항철도 직행
        val airport = plan("김포공항", "인천공항1터미널").fastest
        assertLegsChain(airport)
        assertEquals(listOf(SubwayLine.AREX), legLines(airport))
        assertEquals(7, airport.totalStops)
        assertEquals(1440, airport.rideSeconds)
        assertBuildable("김포공항", "인천공항1터미널", airport)

        // 관악산 → 신림: 신림선 직행
        val gwanaksan = plan("관악산", "신림").fastest
        assertLegsChain(gwanaksan)
        assertEquals(listOf(SubwayLine.SINLIM), legLines(gwanaksan))
        assertEquals(3, gwanaksan.totalStops)
        assertEquals(311, gwanaksan.rideSeconds)
        assertBuildable("관악산", "신림", gwanaksan)

        // 사당 → 판교: 2호선 사당→강남 + 신분당선 강남→판교
        val sadang = plan("사당", "판교").fastest
        assertLegsChain(sadang)
        assertEquals(listOf(SubwayLine.LINE2, SubwayLine.SHINBUNDANG), legLines(sadang))
        assertEquals("강남", sadang.legs[0].toStation)
        assertEquals(8, sadang.totalStops)
        assertEquals(1, sadang.transferCount)
        assertBuildable("사당", "판교", sadang)

        // 인천 → 수원: 수인분당선 직행
        val incheon = plan("인천", "수원").fastest
        assertLegsChain(incheon)
        assertEquals(listOf(SubwayLine.SUIN_BUNDANG), legLines(incheon))
        assertEquals(26, incheon.totalStops)
        assertEquals(3870, incheon.rideSeconds)
        assertBuildable("인천", "수원", incheon)

        // 춘천 → 청량리: 경춘선 직행 (청량리 종착)
        val chuncheon = plan("춘천", "청량리").fastest
        assertLegsChain(chuncheon)
        assertEquals(listOf(SubwayLine.GYEONGCHUN), legLines(chuncheon))
        assertEquals(23, chuncheon.totalStops)
        assertEquals(5942, chuncheon.rideSeconds)
        assertBuildable("춘천", "청량리", chuncheon)
    }

    @Test
    fun fastestAndLeastTransferOptionsAreBothOfferedWhenDifferent() {
        // 용문 → 서울역: 최소 시간은 회기에서 1호선으로 갈아타는 경로, 최소 환승은 경의중앙선 직행
        val yongmun = plan("용문", "서울역")
        assertEquals(1, yongmun.fastest.transferCount)
        assertEquals(2, yongmun.fastest.legs.size)
        assertEquals("회기", yongmun.fastest.legs[0].toStation)
        assertEquals(SubwayLine.LINE1, yongmun.fastest.legs[1].line)
        assertEquals(0, yongmun.minTransfer.transferCount)
        assertEquals(listOf(SubwayLine.GYEONGUI_JUNGANG), legLines(yongmun.minTransfer))
        assertEquals(34, yongmun.minTransfer.totalStops)
        assertNotEquals(yongmun.fastest.signature, yongmun.minTransfer.signature)
        assertEquals(2, yongmun.alternatives.size)
        assertLegsChain(yongmun.fastest)
        assertLegsChain(yongmun.minTransfer)
        assertBuildable("용문", "서울역", yongmun.fastest)
        assertBuildable("용문", "서울역", yongmun.minTransfer)

        // 경로가 같으면 최소 시간 하나만 돌려준다
        val simple = plan("관악산", "신림")
        assertEquals(1, simple.alternatives.size)
        assertEquals(RoutePreference.FASTEST, simple.alternatives[0].preference)
    }

    @Test
    fun routesWithThreeOrMoreTransfersWork() {
        // 광교 → 춘천: 신분당선 → 3호선 → 경의중앙선 → 경춘선 (환승 3회)
        val longTrip = plan("광교", "춘천").fastest
        assertLegsChain(longTrip)
        assertTrue("환승 ${longTrip.transferCount}회", longTrip.transferCount >= 2)
        assertEquals("춘천", longTrip.legs.last().toStation)
        assertEquals("광교", longTrip.legs.first().fromStation)
        assertBuildable("광교", "춘천", longTrip)

        // 의정부 경전철 발곡 → 수서: 경전철 → 1호선 → (경의중앙선) → 수인분당선
        val uijeongbu = plan("발곡", "수서").fastest
        assertLegsChain(uijeongbu)
        assertEquals(SubwayLine.UIJEONGBU, uijeongbu.legs.first().line)
        assertEquals("수서", uijeongbu.legs.last().toStation)
        assertBuildable("발곡", "수서", uijeongbu)
    }

    @Test
    fun gtxAIsSplitIntoTwoDisconnectedSegments() {
        // GTX-A 노선 안에서는 서울역과 수서가 직접 이어지지 않는다 (삼성역 미개통)
        assertNull(SeoulSubwayDataset.buildLeg(SubwayLine.GTX_A, "운정중앙", "동탄"))
        assertNull(SeoulSubwayDataset.buildLeg(SubwayLine.GTX_A, "서울역", "수서"))
        // 그래도 일반 노선을 거쳐 운정중앙 → 동탄 경로는 계산된다
        val across = plan("운정중앙", "동탄").fastest
        assertLegsChain(across)
        assertTrue(across.transferCount >= 2)
        assertTrue(across.legs.first().line == SubwayLine.GTX_A)
        assertTrue(across.legs.last().line == SubwayLine.GTX_A)
        assertTrue(across.legs.any { it.line != SubwayLine.GTX_A })
        assertBuildable("운정중앙", "동탄", across)
    }

    @Test
    fun line1BranchTrainsAreSplitAtJunctions() {
        // 광명 셔틀은 금천구청에서 일반 1호선 열차로 갈아타야 한다
        val gwangmyeong = plan("광명", "서울역").fastest
        assertLegsChain(gwangmyeong)
        assertEquals(2, gwangmyeong.legs.size)
        assertEquals(SubwayLine.LINE1, gwangmyeong.legs[0].line)
        assertEquals(SubwayLine.LINE1, gwangmyeong.legs[1].line)
        assertEquals("금천구청", gwangmyeong.legs[0].toStation)
        assertNotNull(gwangmyeong.legs[1].note)
        assertEquals(300, gwangmyeong.legs[0].rideSeconds) // 광명셔틀 5분
        assertBuildable("광명", "서울역", gwangmyeong)

        // 서동탄 셔틀은 병점 착발
        val seodongtan = plan("서동탄", "서울역").fastest
        assertLegsChain(seodongtan)
        assertEquals(2, seodongtan.legs.size)
        assertEquals("병점", seodongtan.legs[0].toStation)
        assertBuildable("서동탄", "서울역", seodongtan)
    }

    @Test
    fun rarelyOperatingSegmentsAreKeptButPenalized() {
        // 별내 → 광운대: 최소 시간은 회기에서 1호선으로 갈아타는 보통 경로
        val byeollaeToGwangun = plan("별내", "광운대")
        assertEquals(2, byeollaeToGwangun.fastest.legs.size)
        assertEquals("회기", byeollaeToGwangun.fastest.legs[0].toStation)
        // 최소 환승은 경춘선 직행(평일 1일 2회) — 주의 문구가 붙는다
        assertEquals(1, byeollaeToGwangun.minTransfer.legs.size)
        assertEquals(SubwayLine.GYEONGCHUN, byeollaeToGwangun.minTransfer.legs[0].line)
        assertNotNull(byeollaeToGwangun.minTransfer.legs[0].note)
        assertTrue(byeollaeToGwangun.minTransfer.legs[0].note!!.contains("평일"))
        assertBuildable("별내", "광운대", byeollaeToGwangun.fastest)
    }

    @Test
    fun invalidRequestsReturnNull() {
        assertNull(SubwayRouter.plan("창동", "창동"))
        assertNull(SubwayRouter.plan("없는역", "강남"))
        assertNull(SubwayRouter.plan("강남", "없는역"))
    }
}
