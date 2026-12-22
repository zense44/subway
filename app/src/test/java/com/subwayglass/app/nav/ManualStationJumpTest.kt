package com.subwayglass.app.nav

import com.subwayglass.app.data.LegSpec
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.SubwayLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ManualStationJumpTest {

    private val twoLegPlan = SeoulSubwayDataset.buildTrip(
        id = "test-jump-two-leg",
        title = "도봉산 → 창동 → 서울역",
        specs = listOf(
            LegSpec(SubwayLine.LINE1, "도봉산", "창동"),
            LegSpec(SubwayLine.LINE4, "창동", "서울역"),
        ),
    )!!

    private val singleLegPlan = SeoulSubwayDataset.buildTrip(
        id = "test-jump-single-leg",
        title = "도봉산 → 창동",
        specs = listOf(LegSpec(SubwayLine.LINE1, "도봉산", "창동")),
    )!!

    private val oneStopPlan = SeoulSubwayDataset.buildTrip(
        id = "test-jump-one-stop",
        title = "도봉산 → 도봉",
        specs = listOf(LegSpec(SubwayLine.LINE1, "도봉산", "도봉")),
    )!!

    @Test
    fun skipForwardOneStopUpdatesStationRemainingAndEta() {
        val engine = NavigationEngine(twoLegPlan, DataMode.ESTIMATE)
        engine.start(0)
        assertEquals(NavPhase.CRUISING, engine.phase)
        assertEquals(3, engine.remainingStopsInLeg())
        assertEquals(340, engine.snapshot().countdownSec)

        // 도봉산 → 도봉 (1정거장 앞)
        val firstEvents = engine.skipToNextStation()
        assertTrue(firstEvents.isEmpty())
        assertEquals("도봉", engine.currentStop().name)
        assertEquals(1, engine.stopIndex)
        assertEquals(0, engine.segmentElapsedSec)
        assertEquals(2, engine.remainingStopsInLeg())
        assertEquals(NavPhase.CRUISING, engine.phase)
        val afterFirst = engine.snapshot()
        assertEquals(220, afterFirst.countdownSec)
        assertEquals(220, afterFirst.legRemainingSec)
        assertEquals(220 + 360 + 1510, afterFirst.totalRemainingSec)
        assertEquals("도봉", afterFirst.currentStationName)
        assertEquals("방학", afterFirst.nextStopName)
        assertEquals(2, afterFirst.remainingStops)

        // 다음 역으로 이동 후에도 경과 시간은 0에서 다시 흐른다
        engine.tick(30)
        assertEquals(190, engine.snapshot().countdownSec)

        // 도봉 → 방학 (남은 정거장 1 → ONE_STOP_BEFORE)
        val warnEvents = engine.skipToNextStation()
        assertEquals("방학", engine.currentStop().name)
        assertEquals(2, engine.stopIndex)
        assertEquals(NavPhase.ONE_STOP_BEFORE, engine.phase)
        assertEquals(1, engine.remainingStopsInLeg())
        assertEquals(0, engine.segmentElapsedSec)
        assertEquals(110, engine.snapshot().countdownSec)
        assertEquals(110 + 360 + 1510, engine.totalRemainingSec())
        assertTrue(warnEvents.any { it is NavEvent.OneStopBefore && it.stationName == "창동" })
    }

    @Test
    fun skipOntoLegDestinationTriggersTransferAndBackRecovers() {
        val engine = NavigationEngine(twoLegPlan, DataMode.ESTIMATE)
        engine.start(0)
        engine.skipToNextStation() // 도봉
        engine.skipToNextStation() // 방학 (ONE_STOP_BEFORE)

        // 방학 → 창동: 구간의 하차역이자 환승역
        val arriveEvents = engine.skipToNextStation()
        assertEquals(NavPhase.TRANSFER, engine.phase)
        assertEquals(3, engine.stopIndex)
        assertEquals(0, engine.remainingStopsInLeg())
        assertEquals(0, engine.segmentElapsedSec)
        val arrived = arriveEvents.filterIsInstance<NavEvent.Arrived>().single()
        assertEquals("창동", arrived.stationName)
        assertFalse(arrived.isFinal)
        assertEquals(SubwayLine.LINE4, arrived.nextLine)
        val transferSnap = engine.snapshot()
        assertEquals(360, transferSnap.countdownSec)
        assertEquals(360 + 1510, transferSnap.totalRemainingSec)
        assertFalse(transferSnap.canSkipNext)
        assertTrue(transferSnap.canStepPrevious)

        // 환승 대기 중 다음 역은 안전한 no-op
        assertTrue(engine.skipToNextStation().isEmpty())
        assertEquals(NavPhase.TRANSFER, engine.phase)
        assertEquals(3, engine.stopIndex)

        // 환승역에서 한 정거장 뒤로 → 내릴 준비 단계로 복귀
        val backEvents = engine.stepToPreviousStation()
        assertTrue(backEvents.isEmpty())
        assertEquals(NavPhase.ONE_STOP_BEFORE, engine.phase)
        assertEquals(2, engine.stopIndex)
        assertEquals("방학", engine.currentStop().name)
        assertEquals("창동", engine.snapshot().nextStopName)
        assertEquals(110, engine.snapshot().countdownSec)

        // 다시 창동 도착 → 환승 완료 · 탑승 → 2번째 구간 시작역
        engine.skipToNextStation()
        assertEquals(NavPhase.TRANSFER, engine.phase)
        val boardEvents = engine.boardNextLegNow()
        assertTrue(boardEvents.any { it is NavEvent.Boarded && it.legIndex == 1 })
        assertEquals(NavPhase.CRUISING, engine.phase)
        assertEquals(1, engine.legIndex)
        assertEquals(0, engine.stopIndex)
        assertFalse(engine.snapshot().canStepPrevious)
    }

    @Test
    fun skipOntoFinalDestinationTriggersArrived() {
        val engine = NavigationEngine(singleLegPlan, DataMode.ESTIMATE)
        engine.start(0)
        engine.skipToNextStation() // 도봉
        engine.skipToNextStation() // 방학 (ONE_STOP_BEFORE)
        assertTrue(engine.snapshot().canSkipNext)

        val arriveEvents = engine.skipToNextStation() // 창동 = 최종 하차역
        assertEquals(NavPhase.ARRIVED, engine.phase)
        assertEquals(3, engine.stopIndex)
        val arrived = arriveEvents.filterIsInstance<NavEvent.Arrived>().single()
        assertEquals("창동", arrived.stationName)
        assertTrue(arrived.isFinal)
        assertEquals(0, engine.remainingStopsInLeg())
        assertEquals(0, engine.snapshot().countdownSec)
        assertEquals(0, engine.totalRemainingSec())
        assertFalse(engine.snapshot().canSkipNext)
        assertTrue(engine.snapshot().canStepPrevious)

        // 최종 도착 이후 다음 역은 안전한 no-op
        assertTrue(engine.skipToNextStation().isEmpty())
        assertEquals(NavPhase.ARRIVED, engine.phase)
        assertEquals(3, engine.stopIndex)

        engine.confirmArrival()
        assertEquals(NavPhase.COMPLETED, engine.phase)
        assertTrue(engine.skipToNextStation().isEmpty())
        assertTrue(engine.stepToPreviousStation().isEmpty())
        assertEquals(NavPhase.COMPLETED, engine.phase)
    }

    @Test
    fun stepBackDecrementsIndexAndRecoversFromOneStopBeforeAndArrived() {
        val engine = NavigationEngine(singleLegPlan, DataMode.ESTIMATE)
        engine.start(0)
        engine.skipToNextStation() // 도봉 (CRUISING, 2정거장)
        engine.skipToNextStation() // 방학 (ONE_STOP_BEFORE, 1정거장)
        assertEquals(NavPhase.ONE_STOP_BEFORE, engine.phase)
        assertEquals(110, engine.snapshot().countdownSec)

        // ONE_STOP_BEFORE → CRUISING
        val backFromWarning = engine.stepToPreviousStation()
        assertTrue(backFromWarning.isEmpty())
        assertEquals(NavPhase.CRUISING, engine.phase)
        assertEquals(1, engine.stopIndex)
        assertEquals("도봉", engine.currentStop().name)
        assertEquals(0, engine.segmentElapsedSec)
        assertEquals(2, engine.remainingStopsInLeg())
        assertEquals(220, engine.snapshot().countdownSec)
        assertEquals(220, engine.totalRemainingSec())

        // 다시 ARRIVED 까지 간 뒤 한 정거장 뒤로 → ONE_STOP_BEFORE 복귀, 도착 알림은 다시 울리지 않음
        engine.skipToNextStation()
        engine.skipToNextStation()
        assertEquals(NavPhase.ARRIVED, engine.phase)
        val backFromArrived = engine.stepToPreviousStation()
        assertTrue(backFromArrived.isEmpty())
        assertEquals(NavPhase.ONE_STOP_BEFORE, engine.phase)
        assertEquals(2, engine.stopIndex)
        assertEquals("방학", engine.currentStop().name)
        assertEquals("창동", engine.snapshot().nextStopName)
        assertEquals(1, engine.remainingStopsInLeg())
        assertEquals(110, engine.snapshot().countdownSec)

        // 남은 시간이 줄어드는 정상 진행도 이어진다
        engine.tick(20)
        assertEquals(90, engine.snapshot().countdownSec)
    }

    @Test
    fun boundaryNoOpsAtLegStartWaitingAndOneStopLeg() {
        // 탑승 중 구간 시작역(인덱스 0)에서는 이전 역이 no-op
        val riding = NavigationEngine(twoLegPlan, DataMode.ESTIMATE)
        riding.start(0)
        riding.tick(30)
        assertEquals(0, riding.stopIndex)
        assertFalse(riding.snapshot().canStepPrevious)
        assertTrue(riding.snapshot().canSkipNext)
        assertTrue(riding.stepToPreviousStation().isEmpty())
        assertEquals(0, riding.stopIndex)
        assertEquals(30, riding.segmentElapsedSec)
        assertEquals(NavPhase.CRUISING, riding.phase)
        assertEquals(310, riding.snapshot().countdownSec)

        // 열차 대기 중: 이전 역 no-op, 다음 역은 탑승 후 한 정거장 앞으로
        val waiting = NavigationEngine(twoLegPlan, DataMode.ESTIMATE)
        waiting.start(30)
        assertEquals(NavPhase.WAITING_TRAIN, waiting.phase)
        assertFalse(waiting.snapshot().canStepPrevious)
        assertTrue(waiting.snapshot().canSkipNext)
        assertTrue(waiting.stepToPreviousStation().isEmpty())
        assertEquals(NavPhase.WAITING_TRAIN, waiting.phase)
        assertEquals(30, waiting.snapshot().countdownSec)

        val boardEvents = waiting.skipToNextStation()
        assertEquals(NavPhase.CRUISING, waiting.phase)
        assertEquals(1, waiting.stopIndex)
        assertEquals("도봉", waiting.currentStop().name)
        assertEquals(0, waiting.snapshot().waitRemainingSec)
        assertEquals(220, waiting.snapshot().countdownSec)
        assertTrue(boardEvents.any { it is NavEvent.Boarded && it.legIndex == 0 })

        // 1정거장 구간: 시작부터 ONE_STOP_BEFORE, 이전 역 no-op, 다음 역은 도착
        val short = NavigationEngine(oneStopPlan, DataMode.ESTIMATE)
        short.start(0)
        assertEquals(NavPhase.ONE_STOP_BEFORE, short.phase)
        assertFalse(short.snapshot().canStepPrevious)
        assertTrue(short.snapshot().canSkipNext)
        assertTrue(short.stepToPreviousStation().isEmpty())
        assertEquals(NavPhase.ONE_STOP_BEFORE, short.phase)
        assertEquals(0, short.stopIndex)
        val events = short.skipToNextStation()
        assertEquals(NavPhase.ARRIVED, short.phase)
        assertEquals(true, events.filterIsInstance<NavEvent.Arrived>().single().isFinal)
    }
}
