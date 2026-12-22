package com.subwayglass.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StationSearchTest {

    @Test
    fun exactAndPartialNamesFindStations() {
        assertEquals("창동", SeoulSubwayDataset.searchStations("창동").first().stationId)
        assertEquals("강남", SeoulSubwayDataset.searchStations("강남").first().stationId)
        assertEquals("서울역", SeoulSubwayDataset.searchStations("서울역").first().stationId)
        assertEquals("서울역", SeoulSubwayDataset.searchStations("서울").first().stationId)
        assertEquals("강남", SeoulSubwayDataset.searchStations("강남역").first().stationId)

        val dobong = SeoulSubwayDataset.searchStations("도봉").map { it.stationId }
        assertTrue(dobong.containsAll(listOf("도봉", "도봉산")))

        val geomdan = SeoulSubwayDataset.searchStations("검단").map { it.stationId }
        assertTrue(geomdan.contains("검단호수공원"))
        assertTrue(geomdan.contains("검단사거리"))

        val airport = SeoulSubwayDataset.searchStations("인천공항").map { it.stationId }
        assertEquals(listOf("인천공항1터미널", "인천공항2터미널"), airport.take(2))

        val byeollae = SeoulSubwayDataset.searchStations("별내").map { it.stationId }
        assertEquals("별내", byeollae.first())
        assertTrue(byeollae.contains("별내별가람"))

        assertEquals("동탄", SeoulSubwayDataset.searchStations("동탄").first().stationId)
    }

    @Test
    fun initialConsonantQueriesFindStations() {
        // ㅊㄷ → 창동, ㅅㅇ → 서울역, ㄱㄴ → 강남
        assertEquals("창동", SeoulSubwayDataset.searchStations("ㅊㄷ").first().stationId)
        assertEquals("서울역", SeoulSubwayDataset.searchStations("ㅅㅇ").first().stationId)
        assertEquals("강남", SeoulSubwayDataset.searchStations("ㄱㄴ").first().stationId)

        assertTrue(SeoulSubwayDataset.searchStations("ㅅㅇ").any { it.stationId == "서울역" })
        assertTrue(SeoulSubwayDataset.searchStations("ㅊㄷ").any { it.stationId == "창동" })
        assertTrue(SeoulSubwayDataset.searchStations("ㄱㄴ").any { it.stationId == "강남" })

        // 초성 판별 도우미
        assertEquals("ㅊㄷ", StationSearch.initialConsonants("창동"))
        assertEquals("ㅅㅇㅇ", StationSearch.initialConsonants("서울역"))
        assertTrue(StationSearch.isConsonantOnly("ㅊㄷ"))
        assertFalse(StationSearch.isConsonantOnly("창동"))
    }

    @Test
    fun searchResultsCarryEveryLineBadge() {
        val seoul = SeoulSubwayDataset.searchStations("서울역").first()
        assertEquals(
            listOf(
                SubwayLine.LINE1,
                SubwayLine.LINE4,
                SubwayLine.GYEONGUI_JUNGANG,
                SubwayLine.AREX,
                SubwayLine.GTX_A,
            ),
            seoul.lines,
        )

        val changdong = SeoulSubwayDataset.searchStations("창동").first()
        assertEquals(listOf(SubwayLine.LINE1, SubwayLine.LINE4), changdong.lines)

        val gimpo = SeoulSubwayDataset.searchStations("김포공항").first()
        assertEquals(
            listOf(
                SubwayLine.LINE5,
                SubwayLine.LINE9,
                SubwayLine.AREX,
                SubwayLine.SEOHAE,
                SubwayLine.GIMPO_GOLD,
            ),
            gimpo.lines,
        )

        val wangsimni = SeoulSubwayDataset.searchStations("왕십리").first()
        assertEquals(
            listOf(
                SubwayLine.LINE2,
                SubwayLine.LINE5,
                SubwayLine.GYEONGUI_JUNGANG,
                SubwayLine.SUIN_BUNDANG,
            ),
            wangsimni.lines,
        )

        val express = SeoulSubwayDataset.searchStations("고속터미널").first()
        assertEquals(listOf(SubwayLine.LINE3, SubwayLine.LINE7, SubwayLine.LINE9), express.lines)
    }

    @Test
    fun allowedLinesFilterAndSameNameStationsStaySeparate() {
        val gyeonguiSinchon = SeoulSubwayDataset.searchStations("신촌", allowedLines = listOf(SubwayLine.GYEONGUI_JUNGANG))
        assertEquals(listOf("신촌(경의중앙선)"), gyeonguiSinchon.map { it.stationId })

        val line2Sinchon = SeoulSubwayDataset.searchStations("신촌", allowedLines = listOf(SubwayLine.LINE2))
        assertEquals(listOf("신촌"), line2Sinchon.map { it.stationId })

        val allSinchon = SeoulSubwayDataset.searchStations("신촌").map { it.stationId }
        assertEquals(listOf("신촌", "신촌(경의중앙선)"), allSinchon)

        val line4Only = SeoulSubwayDataset.searchStations("강남", allowedLines = listOf(SubwayLine.LINE4)).map { it.stationId }
        assertFalse(line4Only.contains("강남"))

        // 빈 검색어는 전체 역을 이름순으로 돌려준다
        val all = SeoulSubwayDataset.searchStations("", limit = 1000)
        assertEquals(SeoulSubwayDataset.stationCount(), all.size)
        assertEquals(all.map { it.name }.sorted(), all.map { it.name })
    }
}
