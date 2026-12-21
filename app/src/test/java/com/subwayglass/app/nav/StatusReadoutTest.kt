package com.subwayglass.app.nav

import com.subwayglass.app.data.LegSpec
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.SubwayLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class StatusReadoutTest {

    @Test
    fun cruisingReadoutMatchesExpectedSentence() {
        // 도봉 → 방학 → 창동: 2정거장, 110+110 = 220초(약 4분), 창동 하차 문 오른쪽
        val plan = SeoulSubwayDataset.buildTrip(
            id = "readout",
            title = "도봉 → 창동",
            specs = listOf(LegSpec(SubwayLine.LINE1, "도봉", "창동")),
        )!!
        val engine = NavigationEngine(plan, DataMode.ESTIMATE)
        engine.start(0)
        val snap = engine.snapshot()
        assertEquals(2, snap.remainingStops)
        assertEquals(220, snap.countdownSec)
        assertEquals(
            "창동역까지 2정거장, 약 4분 남았어요. 내리는 문은 오른쪽입니다.",
            StatusReadout.build(snap),
        )
    }

    @Test
    fun transferReadoutDescribesWalkAndFirstCatchableTrain() {
        val plan = SeoulSubwayDataset.buildTrip(
            id = "transfer-readout",
            title = "도봉산 → 건대입구 → 잠실",
            specs = listOf(
                LegSpec(SubwayLine.LINE7, "도봉산", "건대입구"),
                LegSpec(SubwayLine.LINE2, "건대입구", "잠실"),
            ),
        )!!
        val engine = NavigationEngine(plan, DataMode.ESTIMATE)
        engine.start(0)
        // 1구간 총 소요 시간만큼 진행해 환승역 도착
        engine.tick(plan.legs[0].rideSeconds)
        assertEquals(NavPhase.TRANSFER, engine.phase)
        val text = StatusReadout.build(engine.snapshot())
        assertTrue(text.contains("건대입구역 환승이에요."))
        assertTrue(text.contains("2호선 잠실 방면"))
        assertTrue(text.contains("도보 4분"))
        assertTrue(text.contains("첫 탑승 가능 열차는 6분 후"))
        assertTrue(text.contains("여유 2분"))
    }

    @Test
    fun waitingAndArrivedReadouts() {
        val plan = SeoulSubwayDataset.buildTrip(
            id = "wait-readout",
            title = "도봉산 → 도봉",
            specs = listOf(LegSpec(SubwayLine.LINE1, "도봉산", "도봉")),
        )!!
        val engine = NavigationEngine(plan, DataMode.ESTIMATE)
        engine.start(150)
        val waiting = StatusReadout.build(engine.snapshot())
        assertTrue(waiting.contains("도봉산역에서 1호선 도봉 방면 열차를 기다려요."))
        assertTrue(waiting.contains("약 3분"))
        assertTrue(waiting.contains("1정거장"))

        engine.tick(150 + 120)
        assertEquals(NavPhase.ARRIVED, engine.phase)
        val arrived = StatusReadout.build(engine.snapshot())
        assertTrue(arrived.contains("도봉역에 도착했습니다. 내리세요!"))
        assertTrue(arrived.contains("1번 출구"))
    }
}
