package com.subwayglass.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MiniJsonTest {

    @Test
    fun parsesObjectsArraysAndPrimitives() {
        val json = """
            {"name":"지하철 글래스","count":3,"ratio":1.25,"ok":true,"none":null,
             "list":[1,"둘",false],"nested":{"station":"도봉산","lines":[1,7]}}
        """.trimIndent()
        val root = MiniJson.parse(json) as Map<*, *>
        assertEquals("지하철 글래스", root.jsonString("name"))
        assertEquals(3, root.jsonInt("count"))
        assertEquals(3L, root.jsonLong("count"))
        assertEquals(1.25, (root["ratio"] as Number).toDouble(), 0.0001)
        assertTrue(root.jsonBool("ok"))
        assertNull(root["none"])
        val list = root.jsonArray("list")!!
        assertEquals(3, list.size)
        assertEquals("둘", list[1])
        val nested = root.jsonObject("nested")!!
        assertEquals("도봉산", nested.jsonString("station"))
        assertEquals(listOf(1L, 7L), nested.jsonArray("lines"))
        // 없는 키는 기본값
        assertEquals("fallback", root.jsonString("missing", "fallback"))
        assertEquals(9, root.jsonInt("missing", 9))
        assertTrue(root.jsonBool("missing", true))
    }

    @Test
    fun handlesStringEscapesAndUnicode() {
        val parsed = MiniJson.parse("""{"s":"line1\nline2\t\"quote\" \\ \uD55C\uAE00"}""") as Map<*, *>
        assertEquals("line1\nline2\t\"quote\" \\ 한글", parsed.jsonString("s"))
        assertEquals("한", (MiniJson.parse("\"\\uD55C\"") as String))
    }

    @Test
    fun stringifyRoundTripsNestedStructures() {
        val original = mapOf(
            "title" to "도봉산 → 건대입구",
            "count" to 17,
            "ratio" to 1.5,
            "enabled" to true,
            "nothing" to null,
            "list" to listOf("a\"b", "c\\d", "줄\n바꿈", 42),
            "nested" to mapOf("k" to "값"),
        )
        val encoded = MiniJson.stringify(original)
        val decoded = MiniJson.parse(encoded) as Map<*, *>
        assertEquals("도봉산 → 건대입구", decoded.jsonString("title"))
        assertEquals(17, decoded.jsonInt("count"))
        assertEquals(1.5, (decoded["ratio"] as Number).toDouble(), 0.0001)
        assertTrue(decoded.jsonBool("enabled"))
        assertNull(decoded["nothing"])
        val list = decoded.jsonArray("list")!!
        assertEquals("a\"b", list[0])
        assertEquals("c\\d", list[1])
        assertEquals("줄\n바꿈", list[2])
        assertEquals(42L, list[3])
        assertEquals("값", decoded.jsonObject("nested")!!.jsonString("k"))
    }

    @Test
    fun invalidInputReturnsNullFromParseOrNullOrThrowsFromParse() {
        assertNull(MiniJson.parseOrNull("not json"))
        assertNull(MiniJson.parseOrNull(""))
        assertNull(MiniJson.parseOrNull("{\"a\":}"))
        assertNull(MiniJson.parseOrNull("[1,2"))
        var threw = false
        try {
            MiniJson.parse("{broken")
        } catch (e: IllegalArgumentException) {
            threw = true
        }
        assertTrue(threw)
    }
}
