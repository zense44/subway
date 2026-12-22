package com.subwayglass.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class QueryIntentParserTest {

    @Test
    fun whitespaceSeparatedPairBecomesRouteSearch() {
        assertEquals(
            QueryIntent.RouteSearch("도봉산", "가산디지털단지"),
            QueryIntentParser.parse("도봉산 가산디지털단지"),
        )
        assertEquals(
            QueryIntent.RouteSearch("도봉산", "가산디지털단지"),
            QueryIntentParser.parse("  도봉산   가산디지털단지  "),
        )
    }

    @Test
    fun arrowsAndSeparatorsBecomeRouteSearch() {
        assertEquals(QueryIntent.RouteSearch("도봉산", "강남"), QueryIntentParser.parse("도봉산→강남"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "강남"), QueryIntentParser.parse("도봉산 → 강남"))
        assertEquals(QueryIntent.RouteSearch("창동", "잠실"), QueryIntentParser.parse("창동->잠실"))
        assertEquals(QueryIntent.RouteSearch("창동", "잠실"), QueryIntentParser.parse("창동 -> 잠실"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "강남"), QueryIntentParser.parse("도봉산>강남"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "강남"), QueryIntentParser.parse("도봉산~강남"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "강남"), QueryIntentParser.parse("도봉산-강남"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "강남"), QueryIntentParser.parse("도봉산, 강남"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "강남"), QueryIntentParser.parse("도봉산/강남"))
    }

    @Test
    fun koreanParticlesAndStationSuffixAreHandled() {
        assertEquals(QueryIntent.RouteSearch("도봉산", "서울역"), QueryIntentParser.parse("도봉산에서 서울역"))
        assertEquals(QueryIntent.RouteSearch("창동", "잠실"), QueryIntentParser.parse("창동에서 잠실까지"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "서울역"), QueryIntentParser.parse("도봉산부터 서울역까지"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "강남"), QueryIntentParser.parse("도봉산역 강남역"))
        assertEquals(QueryIntent.RouteSearch("도봉산", "서울역"), QueryIntentParser.parse("도봉산에서 서울역까지"))
    }

    @Test
    fun airportTerminalPairSplitsCleanly() {
        assertEquals(
            QueryIntent.RouteSearch("서울역", "인천공항1터미널"),
            QueryIntentParser.parse("서울역 인천공항1터미널"),
        )
        assertEquals(
            QueryIntent.RouteSearch("서울역", "인천공항1터미널"),
            QueryIntentParser.parse("서울역→인천공항1터미널"),
        )
        assertEquals(
            QueryIntent.RouteSearch("서울역", "인천공항1터미널"),
            QueryIntentParser.parse("서울역 인천공항 1터미널"),
        )
    }

    @Test
    fun singleStationNamesBecomeArrivalLookup() {
        assertEquals(QueryIntent.ArrivalLookup("도봉산"), QueryIntentParser.parse("도봉산"))
        assertEquals(QueryIntent.ArrivalLookup("서울역"), QueryIntentParser.parse("서울역"))
        assertEquals(QueryIntent.ArrivalLookup("도봉산"), QueryIntentParser.parse(" 도봉산 "))
        assertEquals(QueryIntent.ArrivalLookup("인천공항1터미널"), QueryIntentParser.parse("인천공항1터미널"))
        assertEquals(QueryIntent.ArrivalLookup("디지털미디어시티"), QueryIntentParser.parse("디지털미디어시티"))
    }

    @Test
    fun normalizedSingleStationNamesResolveToOfficialName() {
        assertEquals(QueryIntent.ArrivalLookup("서울역"), QueryIntentParser.parse("서울"))
        assertEquals(QueryIntent.ArrivalLookup("서울역"), QueryIntentParser.parse("서울 역"))
        assertEquals(QueryIntent.ArrivalLookup("총신대입구(이수)"), QueryIntentParser.parse("이수"))
        assertEquals(QueryIntent.ArrivalLookup("총신대입구(이수)"), QueryIntentParser.parse("이수역"))
        assertEquals(QueryIntent.ArrivalLookup("강남"), QueryIntentParser.parse("강남역"))
        assertEquals(QueryIntent.ArrivalLookup("도봉산"), QueryIntentParser.parse("도봉산역"))
    }

    @Test
    fun trailingParticleOnlyQueryStillLooksUpArrival() {
        assertEquals(QueryIntent.ArrivalLookup("창동"), QueryIntentParser.parse("창동에서"))
        assertEquals(QueryIntent.ArrivalLookup("잠실"), QueryIntentParser.parse("잠실까지"))
    }

    @Test
    fun initialConsonantsAreSupported() {
        assertEquals(QueryIntent.ArrivalLookup("창동"), QueryIntentParser.parse("ㅊㄷ"))
        assertEquals(QueryIntent.RouteSearch("창동", "강남"), QueryIntentParser.parse("ㅊㄷ ㄱㄴ"))
        assertEquals(QueryIntent.RouteSearch("창동", "강남"), QueryIntentParser.parse("ㅊㄷ→ㄱㄴ"))
        assertEquals(QueryIntent.ArrivalLookup("서울역"), QueryIntentParser.parse("ㅅㅇ"))
    }

    @Test
    fun unknownStationIsReportedAsUnknown() {
        assertEquals(QueryIntent.Unknown("없는역이름"), QueryIntentParser.parse("없는역이름"))
        assertEquals(QueryIntent.Unknown("   "), QueryIntentParser.parse("   "))
        assertEquals(QueryIntent.Unknown("도봉산 없는역"), QueryIntentParser.parse("도봉산 없는역"))
        assertEquals(QueryIntent.Unknown("도봉산 도봉산"), QueryIntentParser.parse("도봉산 도봉산"))
    }

    @Test
    fun parsedRouteSearchFeedsTheRouter() {
        val intent = QueryIntentParser.parse("도봉산 가산디지털단지") as QueryIntent.RouteSearch
        val plan = SubwayRouter.plan(intent.fromStation, intent.toStation)
        assertNotNull(plan)
        assertEquals("도봉산", plan!!.fromStation)
        assertEquals("가산디지털단지", plan.toStation)

        val airport = QueryIntentParser.parse("서울역 인천공항1터미널") as QueryIntent.RouteSearch
        val airportPlan = SubwayRouter.plan(airport.fromStation, airport.toStation)
        assertNotNull(airportPlan)
        assertEquals("인천공항1터미널", airportPlan!!.toStation)
    }
}
