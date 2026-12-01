package dev.skay1994.callblocker.screening

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NumberExtractorTest {

    @Test
    fun `scheme specific part is used first`() {
        assertEquals("+14155550100", NumberExtractor.fromHandle("+14155550100", "fallback"))
    }

    @Test
    fun `last path segment is the fallback`() {
        assertEquals("5511983334444", NumberExtractor.fromHandle(null, "5511983334444"))
        assertEquals("5511983334444", NumberExtractor.fromHandle(" ", "5511983334444"))
    }

    @Test
    fun `tel scheme is accepted`() {
        assertEquals("+14155550100", NumberExtractor.fromHandle("tel:+14155550100", null))
        assertEquals("+14155550100", NumberExtractor.fromHandle("TEL:+14155550100", null))
    }

    @Test
    fun `empty handle yields null`() {
        assertNull(NumberExtractor.fromHandle(null, null))
        assertNull(NumberExtractor.fromHandle("", "   "))
    }
}
