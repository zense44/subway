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
}
