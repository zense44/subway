package com.subwayglass.app.nav

import com.subwayglass.app.data.DoorSide
import com.subwayglass.app.data.LegSpec
import com.subwayglass.app.data.SeoulSubwayDataset
import com.subwayglass.app.data.SubwayLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class NavigationEngineTest {

    private val plan = SeoulSubwayDataset.buildTrip(
        id = "test-dobong-changdong-seoul",
        title = "도봉산 → 창동 → 서울역",
        specs = listOf(
            LegSpec(SubwayLine.LINE1, "도봉산", "창동"),
            LegSpec(SubwayLine.LINE4, "창동", "서울역"),
        ),
    )!!

    @Test
    fun fullJourneyFromBoardingToCompletion() {
        val engine = NavigationEngine(plan, DataMode.ESTIMATE)

        // 1) 도봉산 탑승: 도봉산 → 도봉 → 방학 → 창동 (3정거장, 340초)
        val startEvents = engine.start(0)
        assertTrue(startEvents.any { it is NavEvent.Boarded && it.legIndex == 0 && it.line == SubwayLine.LINE1 })
        assertEquals(NavPhase.CRUISING, engine.phase)
        assertEquals(3, engine.remainingStopsInLeg())
        assertEquals(340, engine.snapshot().countdownSec)
        assertEquals("창동", engine.snapshot().alightStationName)
        assertEquals(DoorSide.RIGHT, engine.snapshot().alightDoorSide)
        assertEquals("2번 출구", engine.snapshot().alightExit)
        assertEquals("3-4", engine.snapshot().fastTransferCarDoor)
        assertEquals("도봉", engine.snapshot().nextStopName)

        // 2) 2정거장 전 → 1정거장 전 진입
        engine.tick(120)
        assertEquals("도봉", engine.currentStop().name)
        assertEquals(2, engine.remainingStopsInLeg())
        assertEquals(220, engine.snapshot().countdownSec)

        val warnEvents = engine.tick(110)
        assertEquals(NavPhase.ONE_STOP_BEFORE, engine.phase)
        assertEquals("방학", engine.currentStop().name)
        assertEquals(1, engine.remainingStopsInLeg())
        assertTrue(warnEvents.any { it is NavEvent.OneStopBefore && it.stationName == "창동" })

        // 3) 창동 도착 → 환승 상태
        val arriveEvents = engine.tick(110)
        assertEquals(NavPhase.TRANSFER, engine.phase)
        val arrived = arriveEvents.filterIsInstance<NavEvent.Arrived>().single()
        assertEquals("창동", arrived.stationName)
        assertEquals(SubwayLine.LINE1, arrived.line)
        assertEquals(false, arrived.isFinal)
        assertEquals(SubwayLine.LINE4, arrived.nextLine)

        val transferSnap = engine.snapshot()
        assertEquals(240, transferSnap.transferWalkSec)
        assertEquals(240, transferSnap.transferWalkRemainingSec)
        assertEquals(360, transferSnap.firstCatchableOffsetSec)
        assertEquals(120, transferSnap.transferCatchMarginSec)
        assertEquals(360, transferSnap.countdownSec)
        assertEquals("서울역 방면", transferSnap.nextDirectionLabel)
        assertEquals(SubwayLine.LINE4, transferSnap.nextLine)
        assertNotNull(transferSnap.nextTransferElevatorGuide)

        // 4) 도보 4분이 지나도 첫 탑승 가능 열차(6분) 전이라 아직 환승 중
        engine.tick(240)
        assertEquals(NavPhase.TRANSFER, engine.phase)
        assertEquals(0, engine.snapshot().transferWalkRemainingSec)
        assertEquals(120, engine.snapshot().countdownSec)
        engine.tick(119)
        assertEquals(NavPhase.TRANSFER, engine.phase)
        assertEquals(1, engine.snapshot().countdownSec)

        // 5) 6분 시점에 4호선 탑승
        val boardEvents = engine.tick(1)
        assertEquals(NavPhase.CRUISING, engine.phase)
        assertEquals(1, engine.legIndex)
        assertEquals(14, engine.remainingStopsInLeg())
        assertTrue(boardEvents.any { it is NavEvent.Boarded && it.legIndex == 1 && it.line == SubwayLine.LINE4 })
        assertEquals(1510, engine.snapshot().countdownSec)
        assertEquals("서울역", engine.snapshot().alightStationName)
        assertEquals("서울역 방면", engine.snapshot().legDirectionLabel)
        assertEquals(DoorSide.RIGHT, engine.snapshot().alightDoorSide)
        assertEquals("1번 출구", engine.snapshot().alightExit)

        // 6) 1정거장 전까지 1초씩 진행
        val collected = mutableListOf<NavEvent>()
        var guard = 0
        while (engine.phase == NavPhase.CRUISING && guard < 3_000) {
            collected += engine.tick(1)
            guard++
        }
        assertEquals(NavPhase.ONE_STOP_BEFORE, engine.phase)
        assertEquals(1, engine.remainingStopsInLeg())
        assertEquals("회현", engine.currentStop().name)
        assertEquals("서울역", engine.snapshot().nextStopName)
        assertEquals(80, engine.snapshot().countdownSec)
        assertTrue(collected.any { it is NavEvent.OneStopBefore && it.stationName == "서울역" })

        // 7) 도착 → ARRIVED → COMPLETED
        val arrivalEvents = engine.tick(80)
        assertEquals(NavPhase.ARRIVED, engine.phase)
        val finalArrival = arrivalEvents.filterIsInstance<NavEvent.Arrived>().single()
        assertEquals("서울역", finalArrival.stationName)
        assertEquals(true, finalArrival.isFinal)
        assertEquals(0, engine.snapshot().countdownSec)
        assertEquals(0, engine.remainingStopsInLeg())
        assertTrue(engine.snapshot().isLastLeg)

        val confirmEvents = engine.confirmArrival()
        assertEquals(NavPhase.COMPLETED, engine.phase)
        assertTrue(confirmEvents.any { it == NavEvent.Completed })
        assertEquals(0, engine.totalRemainingSec())
    }

    @Test
    fun waitingTrainCountsDownThenBoards() {
        val engine = NavigationEngine(plan, DataMode.ESTIMATE)
        engine.start(8)
        assertEquals(NavPhase.WAITING_TRAIN, engine.phase)
        assertEquals(8, engine.snapshot().countdownSec)
        assertEquals(0, engine.snapshot().stopIndex)

        engine.tick(3)
        assertEquals(NavPhase.WAITING_TRAIN, engine.phase)
        assertEquals(5, engine.snapshot().countdownSec)

        val events = engine.tick(5)
        assertEquals(NavPhase.CRUISING, engine.phase)
        assertTrue(events.any { it is NavEvent.Boarded && it.legIndex == 0 })
        assertEquals(340, engine.snapshot().countdownSec)
        // 총 남은 시간 = 현재 구간 340초 + 환승 대기(첫 탑승 가능 열차 360초) + 다음 구간 1510초
        assertEquals(340 + 360 + 1510, engine.totalRemainingSec())
    }

    @Test
    fun liveWaitUpdateAndOfflineTransitionKeepCounting() {
        val engine = NavigationEngine(plan, DataMode.ESTIMATE)
        engine.start(120)
        assertEquals(DataMode.ESTIMATE, engine.mode)
        assertEquals(120, engine.snapshot().countdownSec)

        // 실시간 API 도착 45초로 보정 → LIVE
        engine.applyLiveWait(45)
        assertEquals(DataMode.LIVE, engine.mode)
        assertEquals(45, engine.snapshot().countdownSec)
        assertEquals("실시간", engine.snapshot().mode.badge)

        // 연결 끊김 → 예상 (연결 끊김), 카운트다운은 계속 줄어든다
        engine.onSyncFailed()
        assertEquals(DataMode.OFFLINE, engine.mode)
        assertEquals("예상 (연결 끊김)", engine.snapshot().mode.badge)
        engine.tick(10)
        assertEquals(35, engine.snapshot().countdownSec)
        assertEquals(NavPhase.WAITING_TRAIN, engine.phase)

        // 남은 대기가 끝나면 예상(연결 끊김) 상태로도 탑승·정거장 진행이 이어진다
        engine.tick(35)
        assertEquals(NavPhase.CRUISING, engine.phase)
        assertEquals(DataMode.OFFLINE, engine.mode)
        val before = engine.snapshot().countdownSec
        engine.tick(5)
        assertEquals(before - 5, engine.snapshot().countdownSec)

        // 재동기화 성공 → LIVE 복귀
        engine.onSyncSucceeded()
        assertEquals(DataMode.LIVE, engine.mode)
    }

    @Test
    fun syncFailureFromEstimateStaysEstimate() {
        val engine = NavigationEngine(plan, DataMode.ESTIMATE)
        engine.start(60)
        engine.onSyncFailed()
        assertEquals(DataMode.ESTIMATE, engine.mode)
        assertEquals("예상", engine.snapshot().mode.badge)
    }

    @Test
    fun restoreResumesFromSavedCursor() {
        val engine = NavigationEngine(plan, DataMode.OFFLINE)
        engine.restore(
            legIndex = 0,
            stopIndex = 1,
            phase = NavPhase.CRUISING,
            mode = DataMode.OFFLINE,
            waitRemainingSec = 0,
            segmentElapsedSec = 50,
            transferElapsedSec = 0,
            totalElapsedSec = 170,
        )
        val snap = engine.snapshot()
        assertEquals("도봉", snap.currentStationName)
        assertEquals("방학", snap.nextStopName)
        assertEquals(2, snap.remainingStops)
        assertEquals(170, snap.countdownSec)
        assertEquals(DataMode.OFFLINE, snap.mode)

        engine.tick(1)
        assertEquals(169, engine.snapshot().countdownSec)
    }

    @Test
    fun boardNextLegNowSkipsTransferWait() {
        val engine = NavigationEngine(plan, DataMode.LIVE)
        engine.start(0)
        engine.tick(340)
        assertEquals(NavPhase.TRANSFER, engine.phase)
        val events = engine.boardNextLegNow()
        assertEquals(NavPhase.CRUISING, engine.phase)
        assertEquals(1, engine.legIndex)
        assertTrue(events.any { it is NavEvent.Boarded && it.legIndex == 1 })
    }

    @Test
    fun oneStopLegStartsInWarningPhase() {
        val shortPlan = SeoulSubwayDataset.buildTrip(
            id = "test-one-stop",
            title = "도봉산 → 도봉",
            specs = listOf(LegSpec(SubwayLine.LINE1, "도봉산", "도봉")),
        )!!
        val engine = NavigationEngine(shortPlan, DataMode.ESTIMATE)
        val events = engine.start(0)
        assertEquals(NavPhase.ONE_STOP_BEFORE, engine.phase)
        assertEquals(1, engine.remainingStopsInLeg())
        assertTrue(events.any { it is NavEvent.OneStopBefore && it.stationName == "도봉" })
        val arrival = engine.tick(120)
        assertEquals(NavPhase.ARRIVED, engine.phase)
        assertEquals(true, arrival.filterIsInstance<NavEvent.Arrived>().single().isFinal)
    }
}
