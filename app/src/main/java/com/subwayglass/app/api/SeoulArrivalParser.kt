package com.subwayglass.app.api

import com.subwayglass.app.data.LiveArrival
import com.subwayglass.app.data.SubwayLine
import com.subwayglass.app.util.MiniJson
import com.subwayglass.app.util.jsonArray
import com.subwayglass.app.util.jsonObject
import com.subwayglass.app.util.jsonString

sealed interface SeoulParseResult {
    data class Success(val arrivals: List<LiveArrival>) : SeoulParseResult
    data class Empty(val message: String) : SeoulParseResult
    data class Error(val message: String) : SeoulParseResult
}

/**
 * 서울 열린데이터광장 실시간 지하철 도착 정보 JSON 파서 — 순수 Kotlin.
 *
 * 정상 응답의 `realtimeStationArrival.row[]` 를 [LiveArrival] 로 바꾸고,
 * 키 오류·데이터 없음·서버 오류를 구분해 돌려준다. 실패를 성공으로 꾸미지 않는다.
 */
object SeoulArrivalParser {

    fun lineFromSubwayId(subwayId: String): SubwayLine? = when (subwayId.trim()) {
        "1001" -> SubwayLine.LINE1
        "1002" -> SubwayLine.LINE2
        "1003" -> SubwayLine.LINE3
        "1004" -> SubwayLine.LINE4
        "1005" -> SubwayLine.LINE5
        "1006" -> SubwayLine.LINE6
        "1007" -> SubwayLine.LINE7
        "1008" -> SubwayLine.LINE8
        "1009" -> SubwayLine.LINE9
        "1061", "1063" -> SubwayLine.GYEONGUI_JUNGANG
        "1065" -> SubwayLine.AREX
        "1067" -> SubwayLine.GYEONGCHUN
        "1075" -> SubwayLine.SUIN_BUNDANG
        "1077" -> SubwayLine.SHINBUNDANG
        "1081" -> SubwayLine.GYEONGGANG
        "1092" -> SubwayLine.UI_SINSEOL
        "1093" -> SubwayLine.SEOHAE
        "1094" -> SubwayLine.SINLIM
        "1095" -> SubwayLine.GIMPO_GOLD
        "1032" -> SubwayLine.GTX_A
        else -> null
    }

    fun lineFromLabel(label: String): SubwayLine? {
        val l = label.trim()
        if (l.isEmpty()) return null
        val compact = l.replace("·", "").replace(" ", "")
        SubwayLine.entries.firstOrNull { it.label == l }?.let { return it }
        SubwayLine.entries.firstOrNull { it.label.replace("·", "") == compact }?.let { return it }
        SubwayLine.entries.sortedByDescending { it.label.length }
            .firstOrNull { compact.contains(it.label.replace("·", "")) }
            ?.let { return it }
        return if (l.contains("공항")) SubwayLine.AREX else null
    }

    fun parse(json: String): SeoulParseResult {
        val root = MiniJson.parseOrNull(json) as? Map<*, *>
            ?: return SeoulParseResult.Error("응답을 해석하지 못했어요 (JSON 형식 아님)")

        // 1) 최상위 errorMessage 확인
        val errorMessage = root.jsonObject("errorMessage")
        if (errorMessage != null) {
            val code = errorMessage["code"] as? String ?: ""
            val msg = errorMessage["message"] as? String ?: "알 수 없는 오류"
            if (code.isNotEmpty() && code != "INFO-000") {
                val friendly = when {
                    code.contains("200") -> "해당 역의 도착 정보가 없어요 ($code)"
                    code.contains("300") -> "요청 값이 올바르지 않아요 ($code)"
                    code.contains("400") || code.contains("401") || code.contains("403") ->
                        "API 키를 확인해 주세요 ($code)"
                    code.contains("500") -> "서울시 API 서버 오류예요 ($code)"
                    else -> "서울시 API 오류: $msg ($code)"
                }
                return if (code.contains("200")) {
                    SeoulParseResult.Empty(friendly)
                } else {
                    SeoulParseResult.Error(friendly)
                }
            }
        }

        // 2) 본문 확인
        val body = root.jsonObject("realtimeStationArrival")
            ?: return SeoulParseResult.Empty("도착 정보가 비어 있어요")
        val result = body.jsonObject("RESULT")
        val resultCode = result?.jsonString("CODE", "") ?: ""
        if (resultCode.isNotEmpty() && resultCode != "INFO-000") {
            val resultMsg = result?.jsonString("MESSAGE", "") ?: ""
            return if (resultCode == "INFO-200") {
                SeoulParseResult.Empty("해당 역의 도착 정보가 없어요")
            } else {
                SeoulParseResult.Error("서울시 API 오류: $resultMsg ($resultCode)")
            }
        }
        val rows = body.jsonArray("row") ?: return SeoulParseResult.Empty("도착 정보가 비어 있어요")

        val arrivals = rows.mapNotNull { item ->
            val m = item as? Map<*, *> ?: return@mapNotNull null
            val station = m.jsonString("statnNm").ifEmpty { m.jsonString("subwayStationName") }
            val lineLabelRaw = m.jsonString("subwayNm").ifEmpty { m.jsonString("subwayId") }
            val line = lineFromSubwayId(m.jsonString("subwayId"))
                ?: lineFromLabel(m.jsonString("subwayNm"))
            val arrivalSeconds = when (val barvl = m["barvlDt"]) {
                is Number -> barvl.toInt()
                is String -> barvl.trim().toIntOrNull() ?: 0
                else -> 0
            }
            LiveArrival(
                line = line,
                lineLabel = line?.label ?: lineLabelRaw,
                direction = m.jsonString("updnLine"),
                trainLineName = m.jsonString("trainLineNm"),
                destination = m.jsonString("bstatnNm"),
                arrivalSeconds = arrivalSeconds.coerceAtLeast(0),
                arrivalMessage = m.jsonString("arvlMsg2"),
                currentLocation = m.jsonString("arvlMsg3"),
                trainNumber = m.jsonString("btrainNo"),
                stationName = station,
            )
        }
        if (arrivals.isEmpty()) return SeoulParseResult.Empty("해당 역의 도착 정보가 없어요")
        return SeoulParseResult.Success(arrivals)
    }

    /** 특정 노선의 도착 정보만 도착 빠른 순으로. */
    fun selectForLine(arrivals: List<LiveArrival>, line: SubwayLine): List<LiveArrival> =
        arrivals.filter { it.line == line }.sortedBy { it.arrivalSeconds }

    /** 특정 노선의 가장 빠른 다음 열차 도착까지 남은 초. */
    fun nextArrivalSeconds(arrivals: List<LiveArrival>, line: SubwayLine): Int? =
        selectForLine(arrivals, line).firstOrNull()?.arrivalSeconds
}
