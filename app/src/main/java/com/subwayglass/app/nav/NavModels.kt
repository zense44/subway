package com.subwayglass.app.nav

import com.subwayglass.app.data.DoorSide
import com.subwayglass.app.data.SubwayLine
import com.subwayglass.app.data.TripPlan

/** 여정 진행 상태. */
enum class NavPhase {
    /** 탑승역에서 열차 대기 중 (또는 환승 후 다음 열차 대기) */
    WAITING_TRAIN,
    /** 탑승 중 */
    CRUISING,
    /** 내릴 역 1정거장 전 — 주황 테두리 점멸 + 약한 진동 + 음성 안내 */
    ONE_STOP_BEFORE,
    /** 최종 목적지 도착 — `내리세요!` 플래시 + 두 번 진동 + 음성 안내 */
    ARRIVED,
    /** 환승역 도착 — 환승 도보·첫 탑승 가능 열차 안내 */
    TRANSFER,
    /** 여정 종료 */
    COMPLETED,
}

/** 실시간 / 예상 데이터 모드. 화면 배지 문구를 함께 갖는다. */
enum class DataMode(val badge: String) {
    LIVE("실시간"),
    ESTIMATE("예상"),
    OFFLINE("예상 (연결 끊김)");

    val isEstimate: Boolean get() = this != LIVE
}

/** 엔진이 한 번 발생시키는 알림 이벤트. ViewModel 이 진동·TTS에 매핑한다. */
sealed interface NavEvent {
    data class Boarded(val legIndex: Int, val line: SubwayLine) : NavEvent
    data class OneStopBefore(val stationName: String, val line: SubwayLine) : NavEvent
    data class Arrived(
        val stationName: String,
        val line: SubwayLine,
        val isFinal: Boolean,
        val nextLine: SubwayLine?,
    ) : NavEvent
    data object Completed : NavEvent
}

/** UI 가 그리기만 하면 되는 순수 Kotlin 스냅샷. */
data class NavSnapshot(
    val trip: TripPlan,
    val legIndex: Int,
    val stopIndex: Int,
    val phase: NavPhase,
    val mode: DataMode,
    val legLine: SubwayLine,
    val legDirectionLabel: String,
    val waitRemainingSec: Int,
    val segmentElapsedSec: Int,
    val transferElapsedSec: Int,
    val totalElapsedSec: Int,
    /** 큰 카운트다운 숫자(초). 대기 중엔 열차 도착까지, 탑승 중엔 하차역까지, 환승 중엔 첫 탑승 열차까지. */
    val countdownSec: Int,
    /** 현재 구간에서 내릴 역까지 남은 정거장 수. */
    val remainingStops: Int,
    val legRemainingSec: Int,
    val totalRemainingSec: Int,
    val currentStationName: String,
    val nextStopName: String?,
    val alightStationName: String,
    val alightLine: SubwayLine,
    val alightDoorSide: DoorSide,
    val alightExit: String?,
    val alightExitHasElevator: Boolean,
    val alightElevatorExit: String?,
    val alightElevatorCarDoor: String?,
    val fastTransferCarDoor: String?,
    val transferWalkSec: Int,
    val transferWalkRemainingSec: Int,
    val firstCatchableOffsetSec: Int?,
    val transferCatchMarginSec: Int?,
    val nextLine: SubwayLine?,
    val nextDirectionLabel: String?,
    val nextTransferElevatorGuide: String?,
    val nextTransferFastCarDoor: String?,
    val isLastLeg: Boolean,
) {
    val isAlerting: Boolean get() = phase == NavPhase.ONE_STOP_BEFORE || phase == NavPhase.ARRIVED
    val isRiding: Boolean get() = phase == NavPhase.CRUISING || phase == NavPhase.ONE_STOP_BEFORE

    /** HUD `◀ 이전 역` 버튼 활성 여부 (v2.2.0). 구간 시작역·대기·완료에서는 비활성. */
    val canStepPrevious: Boolean
        get() = when (phase) {
            NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE, NavPhase.ARRIVED, NavPhase.TRANSFER -> stopIndex > 0
            NavPhase.WAITING_TRAIN, NavPhase.COMPLETED -> false
        }

    /** HUD `다음 역 ▶` 버튼 활성 여부 (v2.2.0). 하차역·환승 대기·도착·완료에서는 비활성. */
    val canSkipNext: Boolean
        get() {
            val leg = trip.legs.getOrNull(legIndex.coerceIn(0, trip.legs.lastIndex)) ?: return false
            return when (phase) {
                NavPhase.WAITING_TRAIN -> leg.stops.lastIndex >= 1
                NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> stopIndex < leg.stops.lastIndex
                NavPhase.TRANSFER, NavPhase.ARRIVED, NavPhase.COMPLETED -> false
            }
        }
}
