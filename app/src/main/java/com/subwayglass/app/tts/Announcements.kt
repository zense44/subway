package com.subwayglass.app.tts

import com.subwayglass.app.data.SubwayLine

/** 오픈이어 스피커로 읽어 줄 한국어 안내 문구 — 순수 Kotlin. */
object Announcements {

    fun stationWithYeok(name: String): String =
        if (name.endsWith("역")) name else "${name}역"

    /**
     * 노선명에 알맞은 조사: "7호선으로", "공항철도로", "경의중앙선으로", "GTX-A로".
     * 한글 받침이 없거나 ㄹ받침이면 '로', 그 밖의 받침이면 '으로'.
     */
    fun lineWithRo(line: SubwayLine): String {
        val label = line.label
        val code = label.lastOrNull()?.code ?: 0
        val hasFinal = code in 0xAC00..0xD7A3 && ((code - 0xAC00) % 28).let { it != 0 && it != 8 }
        return if (hasFinal) "${label}으로" else "${label}로"
    }

    fun oneStopBefore(destination: String): String =
        "다음 역은 ${stationWithYeok(destination)}입니다. 내릴 준비 하세요."

    fun arrived(destination: String): String =
        "${stationWithYeok(destination)}에 도착했습니다. 내리세요!"

    fun transferArrived(station: String, nextLine: SubwayLine): String =
        "${stationWithYeok(station)}에 도착했습니다. ${lineWithRo(nextLine)} 갈아타세요."

    fun boarded(line: SubwayLine, directionLabel: String): String =
        "${line.label} ${directionLabel} 열차에 탔습니다."

    fun transferWalkDone(nextLine: SubwayLine, directionLabel: String): String =
        "${nextLine.label} ${directionLabel} 승강장입니다. 곧 열차가 도착합니다."

    fun completed(): String = "여정이 끝났습니다. 수고하셨어요."

    fun offlineSwitched(): String = "연결이 끊겨 예상 안내로 전환합니다."

    fun resynced(): String = "실시간 정보를 다시 연결했습니다."

    fun ocrResult(summary: String): String = "표지판을 읽었어요. $summary"

    /** 수동 역 이동(v2.2.0) — `다음 역 ▶` 버튼을 눌렀을 때. */
    fun jumpedTo(current: String, nextStop: String?): String =
        if (nextStop.isNullOrBlank()) {
            "지금 ${stationWithYeok(current)}입니다."
        } else {
            "지금 ${stationWithYeok(current)}입니다. 다음 역은 ${stationWithYeok(nextStop)}입니다."
        }

    /** 수동 역 이동(v2.2.0) — `◀ 이전 역` 버튼을 눌렀을 때. */
    fun steppedBackTo(current: String, nextStop: String?): String =
        if (nextStop.isNullOrBlank()) {
            "${stationWithYeok(current)}으로 되돌렸습니다."
        } else {
            "${stationWithYeok(current)}으로 되돌렸습니다. 다음 역은 ${stationWithYeok(nextStop)}입니다."
        }
}
