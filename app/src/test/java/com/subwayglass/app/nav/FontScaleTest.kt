package com.subwayglass.app.nav

import org.junit.Assert.assertEquals
import org.junit.Test

class FontScaleTest {

    @Test
    fun scalesTypographyByFactor() {
        assertEquals(1.0f, FontScale.NORMAL.factor, 0.001f)
        assertEquals(1.25f, FontScale.LARGE.factor, 0.001f)
        assertEquals(1.55f, FontScale.XLARGE.factor, 0.001f)
        assertEquals(20f, FontScale.NORMAL.scaled(20f), 0.001f)
        assertEquals(25f, FontScale.LARGE.scaled(20f), 0.001f)
        assertEquals(31f, FontScale.XLARGE.scaled(20f), 0.001f)
    }

    @Test
    fun labelsAndParsing() {
        assertEquals("보통", FontScale.NORMAL.label)
        assertEquals("크게", FontScale.LARGE.label)
        assertEquals("아주 크게", FontScale.XLARGE.label)
        assertEquals(FontScale.LARGE, FontScale.fromName("LARGE"))
        assertEquals(FontScale.NORMAL, FontScale.fromName("unknown"))
        assertEquals(FontScale.NORMAL, FontScale.fromName(null))
    }
}
