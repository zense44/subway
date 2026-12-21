package com.subwayglass.app.nav

/**
 * 환승 첫 탑승 가능 열차 계산 — 순수 Kotlin.
 *
 * 조건: `도착 시각 + 환승 도보 시간 <= 다음 열차 시각` (즉, 도보를 마친 순간
 * 이미 출발하지 않은 가장 이른 열차가 첫 탑승 가능 열차).
 */
object TransferMath {

    /** 환승역 도착(t=0) 기준 오프셋 목록에서 첫 탑승 가능 열차 오프셋(초). */
    fun firstCatchableOffsetSec(walkMinutes: Int, trainOffsetsSec: List<Int>): Int? {
        val readyAt = walkMinutes.coerceAtLeast(0) * 60
        return trainOffsetsSec.filter { it >= readyAt }.minOrNull()
    }

    /** 절대 시각(초) 기준 첫 탑승 가능 열차 시각. */
    fun firstCatchableTrain(
        arrivalTimeSec: Long,
        transferWalkMinutes: Int,
        nextTrainTimesSec: List<Long>,
    ): Long? {
        val readyAt = arrivalTimeSec + transferWalkMinutes.coerceAtLeast(0) * 60L
        return nextTrainTimesSec.filter { it >= readyAt }.minOrNull()
    }

    /** 첫 탑승 열차까지 남는 여유 시간(초). 못 탄 경우 음수. */
    fun catchableMarginSec(
        trainTimeSec: Long,
        arrivalTimeSec: Long,
        transferWalkMinutes: Int,
    ): Int {
        val readyAt = arrivalTimeSec + transferWalkMinutes.coerceAtLeast(0) * 60L
        return (trainTimeSec - readyAt).toInt()
    }

    fun isCatchable(arrivalTimeSec: Long, transferWalkMinutes: Int, nextTrainTimeSec: Long): Boolean {
        val readyAt = arrivalTimeSec + transferWalkMinutes.coerceAtLeast(0) * 60L
        return readyAt <= nextTrainTimeSec
    }

    /** 못 타고 놓친 열차 수. */
    fun missedTrainCount(
        arrivalTimeSec: Long,
        transferWalkMinutes: Int,
        nextTrainTimesSec: List<Long>,
    ): Int {
        val readyAt = arrivalTimeSec + transferWalkMinutes.coerceAtLeast(0) * 60L
        return nextTrainTimesSec.count { it < readyAt }
    }
}
