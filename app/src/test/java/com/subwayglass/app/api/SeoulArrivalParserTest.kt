package com.subwayglass.app.api

import com.subwayglass.app.data.SubwayLine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SeoulArrivalParserTest {

    private val successJson = """
        {
          "errorMessage": {"status": 200, "code": "INFO-000", "message": "정상 처리되었습니다.", "link": "", "developerMessage": "", "total": 3},
          "realtimeStationArrival": {
            "list_total_count": 3,
            "RESULT": {"CODE": "INFO-000", "MESSAGE": "정상 처리되었습니다."},
            "row": [
              {"subwayId": "1007", "subwayNm": "7호선", "updnLine": "상행", "trainLineNm": "장암 - 도봉산방면", "statnNm": "도봉산", "barvlDt": "180", "btrainNo": "7123", "bstatnNm": "장암", "arvlMsg2": "수락산 출발", "arvlMsg3": "수락산", "arvlCd": "3"},
              {"subwayId": "1007", "subwayNm": "7호선", "updnLine": "하행", "trainLineNm": "석남 - 도봉산방면", "statnNm": "도봉산", "barvlDt": 45, "btrainNo": "7124", "bstatnNm": "석남", "arvlMsg2": "도봉산 진입", "arvlMsg3": "도봉산", "arvlCd": "0"},
              {"subwayId": "1001", "subwayNm": "1호선", "updnLine": "하행", "trainLineNm": "인천 - 도봉산방면", "statnNm": "도봉산", "barvlDt": "300", "btrainNo": "1001", "bstatnNm": "인천", "arvlMsg2": "도봉 출발", "arvlMsg3": "도봉", "arvlCd": "3"}
            ]
          }
        }
    """.trimIndent()

    @Test
    fun parsesSuccessfulArrivals() {
        val result = SeoulArrivalParser.parse(successJson)
        assertTrue(result is SeoulParseResult.Success)
        val arrivals = (result as SeoulParseResult.Success).arrivals
        assertEquals(3, arrivals.size)

        val first = arrivals[0]
        assertEquals(SubwayLine.LINE7, first.line)
        assertEquals("7호선", first.lineLabel)
        assertEquals("도봉산", first.stationName)
        assertEquals("상행", first.direction)
        assertEquals("장암 - 도봉산방면", first.trainLineName)
        assertEquals("장암", first.destination)
        assertEquals(180, first.arrivalSeconds)
        assertEquals("수락산 출발", first.arrivalMessage)
        assertEquals("7123", first.trainNumber)

        // 숫자로 온 barvlDt 도 읽는다
        assertEquals(45, arrivals[1].arrivalSeconds)
        assertEquals(SubwayLine.LINE1, arrivals[2].line)
    }

    @Test
    fun selectsLineAndNextArrivalSorted() {
        val arrivals = (SeoulArrivalParser.parse(successJson) as SeoulParseResult.Success).arrivals
        val line7 = SeoulArrivalParser.selectForLine(arrivals, SubwayLine.LINE7)
        assertEquals(listOf(45, 180), line7.map { it.arrivalSeconds })
        assertEquals(45, SeoulArrivalParser.nextArrivalSeconds(arrivals, SubwayLine.LINE7))
        assertEquals(300, SeoulArrivalParser.nextArrivalSeconds(arrivals, SubwayLine.LINE1))
        assertNull(SeoulArrivalParser.nextArrivalSeconds(arrivals, SubwayLine.LINE2))
        assertTrue(SeoulArrivalParser.selectForLine(arrivals, SubwayLine.LINE3).isEmpty())
    }

    @Test
    fun mapsSubwayIdsAndLabels() {
        assertEquals(SubwayLine.LINE1, SeoulArrivalParser.lineFromSubwayId("1001"))
        assertEquals(SubwayLine.LINE7, SeoulArrivalParser.lineFromSubwayId(" 1007 "))
        assertEquals(SubwayLine.AREX, SeoulArrivalParser.lineFromSubwayId("1065"))
        assertNull(SeoulArrivalParser.lineFromSubwayId("9999"))
        assertEquals(SubwayLine.LINE4, SeoulArrivalParser.lineFromLabel("4호선"))
        assertEquals(SubwayLine.AREX, SeoulArrivalParser.lineFromLabel("공항철도"))
    }

    @Test
    fun parsesEmptyResult() {
        val json = """{"errorMessage":{"status":500,"code":"INFO-200","message":"해당하는 데이터가 없습니다."}}"""
        val result = SeoulArrivalParser.parse(json)
        assertTrue(result is SeoulParseResult.Empty)
        assertTrue((result as SeoulParseResult.Empty).message.contains("INFO-200"))

        val bodyOnly = """{"realtimeStationArrival":{"RESULT":{"CODE":"INFO-200","MESSAGE":"데이터 없음"},"row":[]}}"""
        assertTrue(SeoulArrivalParser.parse(bodyOnly) is SeoulParseResult.Empty)
    }

    @Test
    fun parsesApiErrors() {
        val missingKey = """{"errorMessage":{"status":500,"code":"ERROR-300","message":"필수 값이 누락 되어 있습니다."}}"""
        val r1 = SeoulArrivalParser.parse(missingKey)
        assertTrue(r1 is SeoulParseResult.Error)
        assertTrue((r1 as SeoulParseResult.Error).message.contains("ERROR-300"))

        val invalidKey = """{"errorMessage":{"status":401,"code":"ERROR-401","message":"인증키가 유효하지 않습니다."}}"""
        val r2 = SeoulArrivalParser.parse(invalidKey)
        assertTrue(r2 is SeoulParseResult.Error)
        assertTrue((r2 as SeoulParseResult.Error).message.contains("API 키"))

        val bodyError = """{"realtimeStationArrival":{"RESULT":{"CODE":"ERROR-500","MESSAGE":"서버 오류"},"row":[]}}"""
        assertTrue(SeoulArrivalParser.parse(bodyError) is SeoulParseResult.Error)
    }

    @Test
    fun malformedJsonReturnsError() {
        assertTrue(SeoulArrivalParser.parse("not json") is SeoulParseResult.Error)
        assertTrue(SeoulArrivalParser.parse("[]") is SeoulParseResult.Error)
        assertTrue(SeoulArrivalParser.parse("{broken") is SeoulParseResult.Error)
    }

    @Test
    fun unknownLineStillParsesWithRawLabel() {
        val json = """
            {"realtimeStationArrival":{"RESULT":{"CODE":"INFO-000","MESSAGE":"ok"},"row":[
              {"subwayId": "1099", "subwayNm": "신규노선", "updnLine": "상행", "trainLineNm": "어딘가 방면", "statnNm": "테스트역", "barvlDt": "60", "btrainNo": "1", "bstatnNm": "종점", "arvlMsg2": "출발", "arvlMsg3": "이전역", "arvlCd": "3"}
            ]}}
        """.trimIndent()
        val arrivals = (SeoulArrivalParser.parse(json) as SeoulParseResult.Success).arrivals
        assertEquals(1, arrivals.size)
        assertNull(arrivals[0].line)
        assertEquals("신규노선", arrivals[0].lineLabel)
        assertEquals(60, arrivals[0].arrivalSeconds)
    }
}
