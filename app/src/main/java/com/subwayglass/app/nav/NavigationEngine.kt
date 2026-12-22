package com.subwayglass.app.nav

import com.subwayglass.app.data.DoorSide
import com.subwayglass.app.data.StationStop
import com.subwayglass.app.data.TripLeg
import com.subwayglass.app.data.TripPlan

/**
 * 지하철 여정 상태 머신 — 순수 Kotlin(Android 의존 없음).
 *
 * 흐름:
 *   WAITING_TRAIN → (탑승) → CRUISING ↔ ONE_STOP_BEFORE → (하차역 도착)
 *     ├─ 최종 구간이면 ARRIVED → (확인) → COMPLETED
 *     └─ 환승 구간이면 TRANSFER → (첫 탑승 가능 열차) → 다음 구간 CRUISING …
 *
 * 오프라인/예상 모드에서도 내장 구간 소요시간으로 카운트다운과 정거장 진행을
 * 스스로 이어간다. 실패한 실시간 데이터를 가짜 실시간인 척 표시하지 않는다.
 */
class NavigationEngine(
    val trip: TripPlan,
    initialMode: DataMode = DataMode.ESTIMATE,
) {
    var mode: DataMode = initialMode
        private set
    var legIndex: Int = 0
        private set
    var stopIndex: Int = 0
        private set
    var segmentElapsedSec: Int = 0
        private set
    var waitRemainingSec: Int = 0
        private set
    var transferElapsedSec: Int = 0
        private set
    var totalElapsedSec: Int = 0
        private set
    var phase: NavPhase = NavPhase.WAITING_TRAIN
        private set

    init {
        require(trip.legs.isNotEmpty()) { "TripPlan needs at least one leg" }
        require(trip.legs.all { it.stops.isNotEmpty() }) { "Each leg needs at least one stop" }
    }

    // ---------------------------------------------------------------- control

    /** 여정 시작. waitSeconds > 0 이면 탑승역에서 열차 대기부터 시작한다. */
    fun start(waitSeconds: Int = 0): List<NavEvent> {
        legIndex = 0
        stopIndex = 0
        segmentElapsedSec = 0
        transferElapsedSec = 0
        totalElapsedSec = 0
        val wait = waitSeconds.coerceAtLeast(0)
        waitRemainingSec = wait
        if (wait == 0) {
            enterRidingPhase(0)
        } else {
            phase = NavPhase.WAITING_TRAIN
        }
        return transitionEvents(prevPhase = null, prevLegIndex = -1)
    }

    /** 저장된 스냅샷에서 상태를 복원한다 (이어서 안내). */
    fun restore(
        legIndex: Int,
        stopIndex: Int,
        phase: NavPhase,
        mode: DataMode,
        waitRemainingSec: Int,
        segmentElapsedSec: Int,
        transferElapsedSec: Int,
        totalElapsedSec: Int,
    ) {
        this.legIndex = legIndex.coerceIn(0, trip.legs.lastIndex)
        this.stopIndex = stopIndex.coerceIn(0, currentLeg().stops.lastIndex)
        this.phase = phase
        this.mode = mode
        this.waitRemainingSec = waitRemainingSec.coerceAtLeast(0)
        this.segmentElapsedSec = segmentElapsedSec.coerceAtLeast(0)
        this.transferElapsedSec = transferElapsedSec.coerceAtLeast(0)
        this.totalElapsedSec = totalElapsedSec.coerceAtLeast(0)
    }

    /** 데이터 모드 전환. 이전 모드를 돌려준다. */
    fun setMode(newMode: DataMode): DataMode {
        val old = mode
        mode = newMode
        return old
    }

    /** 실시간 API 동기화 실패 처리: 실시간이었으면 `예상 (연결 끊김)`으로, 아니면 `예상` 유지. */
    fun onSyncFailed(): DataMode {
        mode = if (mode == DataMode.LIVE) DataMode.OFFLINE else DataMode.ESTIMATE
        return mode
    }

    /** 실시간 API 동기화 성공. */
    fun onSyncSucceeded() {
        mode = DataMode.LIVE
    }

    /** 탑승역 대기 중일 때 실시간 도착 초(barvlDt)로 대기 카운트다운을 보정한다. */
    fun applyLiveWait(arrivalSeconds: Int): DataMode {
        if (phase == NavPhase.WAITING_TRAIN) {
            waitRemainingSec = arrivalSeconds.coerceAtLeast(0)
        }
        mode = DataMode.LIVE
        return mode
    }

    /** 환승역에서 도보를 마쳤다고 보고 다음 구간에 바로 탑승 처리한다. */
    fun boardNextLegNow(): List<NavEvent> {
        if (phase != NavPhase.TRANSFER) return emptyList()
        if (legIndex + 1 > trip.legs.lastIndex) return emptyList()
        val prevLeg = legIndex
        legIndex += 1
        stopIndex = 0
        segmentElapsedSec = 0
        transferElapsedSec = 0
        waitRemainingSec = 0
        enterRidingPhase(legIndex)
        return transitionEvents(prevPhase = NavPhase.TRANSFER, prevLegIndex = prevLeg)
    }

    /** 최종 도착 확인 → COMPLETED. */
    fun confirmArrival(): List<NavEvent> {
        if (phase != NavPhase.ARRIVED) return emptyList()
        phase = NavPhase.COMPLETED
        return listOf(NavEvent.Completed)
    }

    // ---------------------------------------------------------------- manual station jump (v2.2.0)

    /**
     * 수동으로 한 정거장 앞으로 건너뛴다 (HUD `다음 역 ▶`, v2.2.0).
     *
     * - 탑승 대기 중이면 바로 탑승해 첫 번째 다음 역으로 이동한다.
     * - 탑승 중에는 `stopIndex + 1` 로 이동하고 구간 경과 시간을 0으로 되돌린다.
     *   남은 정거장이 1이면 `ONE_STOP_BEFORE`, 하차역에 닿으면 `ARRIVED`/`TRANSFER`.
     * - 이미 환승 대기(`TRANSFER`)·도착(`ARRIVED`)·완료(`COMPLETED`)면 아무 일도 하지 않는다.
     *
     * 이동으로 새로 진입한 단계의 이벤트(`Boarded`/`OneStopBefore`/`Arrived`)만 돌려준다.
     */
    fun skipToNextStation(): List<NavEvent> {
        val leg = currentLeg()
        val prevPhase = phase
        val prevLegIndex = legIndex
        return when (phase) {
            NavPhase.WAITING_TRAIN -> {
                if (leg.stops.lastIndex < 1) return emptyList()
                waitRemainingSec = 0
                stopIndex = 1
                segmentElapsedSec = 0
                if (stopIndex >= leg.stops.lastIndex) {
                    arriveAtLegEnd()
                } else {
                    enterRidingPhase(legIndex)
                }
                transitionEvents(prevPhase = prevPhase, prevLegIndex = prevLegIndex)
            }

            NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> {
                if (stopIndex >= leg.stops.lastIndex) return emptyList()
                stopIndex += 1
                segmentElapsedSec = 0
                if (stopIndex >= leg.stops.lastIndex) {
                    arriveAtLegEnd()
                } else {
                    enterRidingPhase(legIndex)
                }
                transitionEvents(prevPhase = prevPhase, prevLegIndex = prevLegIndex)
            }

            NavPhase.TRANSFER, NavPhase.ARRIVED, NavPhase.COMPLETED -> emptyList()
        }
    }

    /**
     * 수동으로 한 정거장 뒤로 되돌린다 (HUD `◀ 이전 역`, v2.2.0).
     *
     * - 현재 구간의 시작역(인덱스 0)이거나 대기·완료 상태면 아무 일도 하지 않는다.
     * - `ONE_STOP_BEFORE` → `CRUISING`, `ARRIVED`/`TRANSFER` → `ONE_STOP_BEFORE` 로
     *   구간 경과 시간을 0으로 되돌리고 다시 탑승 안내 단계로 복귀한다.
     * - 도착 알림(진동·음성)이 두 번 울리지 않도록 이벤트는 내보내지 않는다.
     */
    fun stepToPreviousStation(): List<NavEvent> {
        if (phase == NavPhase.COMPLETED || phase == NavPhase.WAITING_TRAIN) return emptyList()
        val leg = currentLeg()
        if (leg.stops.lastIndex < 1) return emptyList()
        if (stopIndex <= 0) return emptyList()
        stopIndex = (stopIndex - 1).coerceIn(0, leg.stops.lastIndex - 1)
        segmentElapsedSec = 0
        transferElapsedSec = 0
        waitRemainingSec = 0
        enterRidingPhase(legIndex)
        return emptyList()
    }

    // ---------------------------------------------------------------- ticking

    /** deltaSeconds 만큼 여정을 진행하고, 이번 tick 에서 일어난 전환 이벤트를 돌려준다. */
    fun tick(deltaSeconds: Int): List<NavEvent> {
        if (deltaSeconds <= 0 || phase == NavPhase.COMPLETED) return emptyList()
        val prevPhase = phase
        val prevLegIndex = legIndex
        totalElapsedSec += deltaSeconds
        var remaining = deltaSeconds
        var guard = 0
        while (remaining > 0 && guard < MAX_STEPS_PER_TICK) {
            guard++
            when (phase) {
                NavPhase.WAITING_TRAIN -> {
                    if (waitRemainingSec > remaining) {
                        waitRemainingSec -= remaining
                        remaining = 0
                    } else {
                        remaining -= waitRemainingSec
                        waitRemainingSec = 0
                        stopIndex = 0
                        segmentElapsedSec = 0
                        enterRidingPhase(legIndex)
                    }
                }

                NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> {
                    val leg = currentLeg()
                    if (stopIndex >= leg.stops.lastIndex) {
                        arriveAtLegEnd()
                        remaining = 0
                    } else {
                        val segDur = leg.stops[stopIndex + 1].secondsFromPrevious.coerceAtLeast(1)
                        val need = (segDur - segmentElapsedSec).coerceAtLeast(1)
                        if (remaining < need) {
                            segmentElapsedSec += remaining
                            remaining = 0
                        } else {
                            remaining -= need
                            segmentElapsedSec = 0
                            stopIndex += 1
                            if (stopIndex >= leg.stops.lastIndex) {
                                arriveAtLegEnd()
                                remaining = 0
                            } else {
                                enterRidingPhase(legIndex)
                            }
                        }
                    }
                }

                NavPhase.TRANSFER -> {
                    val nextLeg = trip.legs.getOrNull(legIndex + 1)
                    if (nextLeg == null) {
                        phase = NavPhase.COMPLETED
                        remaining = 0
                    } else {
                        val catchOffset = TransferMath.firstCatchableOffsetSec(
                            nextLeg.transferWalkMinutes,
                            nextLeg.transferNextTrainOffsetsSec,
                        ) ?: (nextLeg.transferWalkMinutes.coerceAtLeast(0) * 60)
                        val need = (catchOffset - transferElapsedSec).coerceAtLeast(1)
                        if (remaining < need) {
                            transferElapsedSec += remaining
                            remaining = 0
                        } else {
                            remaining -= need
                            legIndex += 1
                            stopIndex = 0
                            segmentElapsedSec = 0
                            transferElapsedSec = 0
                            enterRidingPhase(legIndex)
                        }
                    }
                }

                NavPhase.ARRIVED, NavPhase.COMPLETED -> {
                    remaining = 0
                }
            }
        }
        return transitionEvents(prevPhase, prevLegIndex)
    }

    // ---------------------------------------------------------------- derived state

    fun currentLeg(): TripLeg = trip.legs[legIndex.coerceIn(0, trip.legs.lastIndex)]

    fun currentStop(): StationStop {
        val leg = currentLeg()
        return leg.stops[stopIndex.coerceIn(0, leg.stops.lastIndex)]
    }

    fun nextStop(): StationStop? {
        val leg = currentLeg()
        return leg.stops.getOrNull(stopIndex + 1)
    }

    fun remainingStopsInLeg(): Int {
        val leg = currentLeg()
        return when (phase) {
            NavPhase.WAITING_TRAIN -> leg.stops.lastIndex
            NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> (leg.stops.lastIndex - stopIndex).coerceAtLeast(0)
            else -> 0
        }
    }

    fun legRemainingSec(): Int {
        val leg = currentLeg()
        if (stopIndex >= leg.stops.lastIndex) return 0
        var total = (leg.stops[stopIndex + 1].secondsFromPrevious - segmentElapsedSec).coerceAtLeast(0)
        for (i in stopIndex + 2..leg.stops.lastIndex) {
            total += leg.stops[i].secondsFromPrevious
        }
        return total
    }

    fun totalRemainingSec(): Int {
        if (phase == NavPhase.COMPLETED || phase == NavPhase.ARRIVED) return 0
        var total = 0
        if (phase == NavPhase.TRANSFER) {
            val next = trip.legs.getOrNull(legIndex + 1) ?: return 0
            val catchOffset = TransferMath.firstCatchableOffsetSec(
                next.transferWalkMinutes,
                next.transferNextTrainOffsetsSec,
            ) ?: (next.transferWalkMinutes.coerceAtLeast(0) * 60)
            total += (catchOffset - transferElapsedSec).coerceAtLeast(0)
            total += next.rideSeconds
            for (i in legIndex + 2..trip.legs.lastIndex) {
                val leg = trip.legs[i]
                val offset = TransferMath.firstCatchableOffsetSec(
                    leg.transferWalkMinutes,
                    leg.transferNextTrainOffsetsSec,
                ) ?: (leg.transferWalkMinutes.coerceAtLeast(0) * 60)
                total += offset + leg.rideSeconds
            }
            return total
        }
        if (phase == NavPhase.WAITING_TRAIN) {
            total += waitRemainingSec + currentLeg().rideSeconds
        } else {
            total += legRemainingSec()
        }
        for (i in legIndex + 1..trip.legs.lastIndex) {
            val leg = trip.legs[i]
            val offset = TransferMath.firstCatchableOffsetSec(
                leg.transferWalkMinutes,
                leg.transferNextTrainOffsetsSec,
            ) ?: (leg.transferWalkMinutes.coerceAtLeast(0) * 60)
            total += offset + leg.rideSeconds
        }
        return total
    }

    fun snapshot(): NavSnapshot {
        val leg = currentLeg()
        val alight = leg.alightingStation
        val nextLeg = trip.legs.getOrNull(legIndex + 1)
        val isLastLeg = legIndex >= trip.legs.lastIndex
        val legRemain = legRemainingSec()
        val transferWalkSec = nextLeg?.transferWalkMinutes?.times(60) ?: 0
        val catchOffset = nextLeg?.let {
            TransferMath.firstCatchableOffsetSec(it.transferWalkMinutes, it.transferNextTrainOffsetsSec)
        }
        val countdown = when (phase) {
            NavPhase.WAITING_TRAIN -> waitRemainingSec
            NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> legRemain
            NavPhase.TRANSFER -> ((catchOffset ?: 0) - transferElapsedSec).coerceAtLeast(0)
            NavPhase.ARRIVED, NavPhase.COMPLETED -> 0
        }
        val currentStation = when (phase) {
            NavPhase.WAITING_TRAIN -> leg.boardingStation.name
            NavPhase.TRANSFER, NavPhase.ARRIVED, NavPhase.COMPLETED -> alight.name
            else -> leg.stops[stopIndex.coerceIn(0, leg.stops.lastIndex)].name
        }
        val nextStopName = when (phase) {
            NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> leg.stops.getOrNull(stopIndex + 1)?.name
            NavPhase.WAITING_TRAIN -> leg.stops.getOrNull(1)?.name
            else -> null
        }
        val catchMargin = if (phase == NavPhase.TRANSFER && catchOffset != null) catchOffset - transferWalkSec else null
        val walkRemaining = when (phase) {
            NavPhase.TRANSFER -> (transferWalkSec - transferElapsedSec).coerceAtLeast(0)
            else -> 0
        }
        return NavSnapshot(
            trip = trip,
            legIndex = legIndex,
            stopIndex = stopIndex,
            phase = phase,
            mode = mode,
            legLine = leg.line,
            legDirectionLabel = leg.directionLabel,
            waitRemainingSec = waitRemainingSec,
            segmentElapsedSec = segmentElapsedSec,
            transferElapsedSec = transferElapsedSec,
            totalElapsedSec = totalElapsedSec,
            countdownSec = countdown,
            remainingStops = remainingStopsInLeg(),
            legRemainingSec = legRemain,
            totalRemainingSec = totalRemainingSec(),
            currentStationName = currentStation,
            nextStopName = nextStopName,
            alightStationName = alight.name,
            alightLine = leg.line,
            alightDoorSide = alight.doorSide,
            alightExit = alight.recommendedExit,
            alightExitHasElevator = alight.exitHasElevator,
            alightElevatorExit = alight.elevatorExit,
            alightElevatorCarDoor = alight.elevatorCarDoor,
            fastTransferCarDoor = alight.fastTransferCarDoor,
            transferWalkSec = transferWalkSec,
            transferWalkRemainingSec = walkRemaining,
            firstCatchableOffsetSec = if (phase == NavPhase.TRANSFER) catchOffset else null,
            transferCatchMarginSec = catchMargin,
            nextLine = nextLeg?.line,
            nextDirectionLabel = nextLeg?.directionLabel,
            nextTransferElevatorGuide = nextLeg?.transferElevatorGuide,
            nextTransferFastCarDoor = nextLeg?.transferFastCarDoor,
            isLastLeg = isLastLeg,
        )
    }

    // ---------------------------------------------------------------- internals

    private fun enterRidingPhase(forLegIndex: Int) {
        val leg = trip.legs[forLegIndex.coerceIn(0, trip.legs.lastIndex)]
        val remaining = (leg.stops.lastIndex - stopIndex).coerceAtLeast(0)
        phase = if (remaining == 1) NavPhase.ONE_STOP_BEFORE else NavPhase.CRUISING
    }

    private fun arriveAtLegEnd() {
        segmentElapsedSec = 0
        if (legIndex >= trip.legs.lastIndex) {
            phase = NavPhase.ARRIVED
        } else {
            phase = NavPhase.TRANSFER
            transferElapsedSec = 0
        }
    }

    private fun transitionEvents(prevPhase: NavPhase?, prevLegIndex: Int): List<NavEvent> {
        val events = mutableListOf<NavEvent>()
        val leg = currentLeg()
        val isRiding = phase == NavPhase.CRUISING || phase == NavPhase.ONE_STOP_BEFORE
        if (isRiding && (prevPhase == null || prevPhase == NavPhase.WAITING_TRAIN || prevPhase == NavPhase.TRANSFER)) {
            events += NavEvent.Boarded(legIndex, leg.line)
        }
        if (phase == NavPhase.ONE_STOP_BEFORE &&
            !(prevPhase == NavPhase.ONE_STOP_BEFORE && prevLegIndex == legIndex)
        ) {
            events += NavEvent.OneStopBefore(leg.alightingStation.name, leg.line)
        }
        if ((phase == NavPhase.ARRIVED || phase == NavPhase.TRANSFER) &&
            prevPhase != NavPhase.ARRIVED && prevPhase != NavPhase.TRANSFER
        ) {
            events += NavEvent.Arrived(
                stationName = leg.alightingStation.name,
                line = leg.line,
                isFinal = phase == NavPhase.ARRIVED,
                nextLine = if (phase == NavPhase.TRANSFER) trip.legs.getOrNull(legIndex + 1)?.line else null,
            )
        }
        if (phase == NavPhase.COMPLETED && prevPhase != NavPhase.COMPLETED) {
            events += NavEvent.Completed
        }
        return events
    }

    companion object {
        private const val MAX_STEPS_PER_TICK = 64
    }
}
