package com.subwayglass.app.nav

/**
 * `몇 정거장?` 한 번 누르면 읽어 주는 1~2문장 상태 요약 — 순수 Kotlin.
 * 예: "창동역까지 2정거장, 약 4분 남았어요. 내리는 문은 오른쪽입니다."
 */
object StatusReadout {

    fun stationWithYeok(name: String): String =
        if (name.endsWith("역")) name else "${name}역"

    fun build(s: NavSnapshot): String {
        val station = stationWithYeok(s.alightStationName)
        return when (s.phase) {
            NavPhase.WAITING_TRAIN -> {
                val waitText = if (s.waitRemainingSec <= 0) {
                    "곧 도착해요"
                } else {
                    "열차가 ${CountdownFormatter.formatKoreanApprox(s.waitRemainingSec)} 후 도착해요"
                }
                val boarding = stationWithYeok(s.currentStationName)
                "${boarding}에서 ${s.legLine.label} ${s.legDirectionLabel} 열차를 기다려요. $waitText. " +
                    "${station}까지 ${s.remainingStops}정거장, 내리는 문은 ${s.alightDoorSide.label}입니다."
            }

            NavPhase.CRUISING, NavPhase.ONE_STOP_BEFORE -> {
                val stopsPart = if (s.remainingStops <= 0) "곧 도착" else "${s.remainingStops}정거장"
                val timePart = if (s.countdownSec > 0) {
                    "${CountdownFormatter.formatKoreanApprox(s.countdownSec)} 남았어요"
                } else {
                    "곧 도착해요"
                }
                "${station}까지 ${stopsPart}, ${timePart}. 내리는 문은 ${s.alightDoorSide.label}입니다."
            }

            NavPhase.TRANSFER -> {
                val nextLine = s.nextLine?.label ?: "다음 노선"
                val direction = s.nextDirectionLabel?.takeIf { it.isNotBlank() }?.let { " $it" } ?: ""
                val walkMin = (s.transferWalkSec / 60).coerceAtLeast(0)
                val catchMin = ((s.firstCatchableOffsetSec ?: 0) / 60).coerceAtLeast(0)
                val margin = s.transferCatchMarginSec?.let { " (도보 후 여유 ${it / 60}분)" } ?: ""
                "${station} 환승이에요. ${nextLine}${direction} 승강장까지 도보 ${walkMin}분, " +
                    "첫 탑승 가능 열차는 ${catchMin}분 후 열차입니다$margin."
            }

            NavPhase.ARRIVED -> {
                val exitPart = s.alightExit?.let { " $it 쪽으로 나가세요." } ?: ""
                "${station}에 도착했습니다. 내리세요!$exitPart"
            }

            NavPhase.COMPLETED -> "여정이 끝났어요. 수고하셨어요."
        }
    }
}
