package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {

    private fun normalize(raw: String): NormalizedNumber = PhoneNumberNormalizer.normalize(raw)

    @Test
    fun `brazilian number with country code becomes e164`() {
        val number = normalize("+55 31 98333-4444")

        assertTrue(number.isBrazilian)
        assertEquals("5531983334444", number.e164Digits)
    }

    @Test
    fun `country code followed by trunk zero is normalized`() {
        val number = normalize("+55 0 31 98333-4444")

        assertTrue(number.isBrazilian)
        assertEquals("5531983334444", number.e164Digits)
        assertEquals("5531983334444", normalize("+55031983334444").e164Digits)
    }

    @Test
    fun `trunk zero is removed only for a valid geographic number`() {
        val mobile = normalize("031983334444")
        assertTrue(mobile.isBrazilian)
        assertEquals("5531983334444", mobile.e164Digits)

        val dddFiftyFive = normalize("055 99999-8888")
        assertTrue(dddFiftyFive.isBrazilian)
        assertEquals("5555999998888", dddFiftyFive.e164Digits)
    }

    @Test
    fun `0303 non geographic number keeps the zero and is brazilian`() {
        val number = normalize("0303 1234 567")

        assertTrue(number.isBrazilian)
        assertEquals("5503031234567", number.e164Digits)
    }

    @Test
    fun `longer non geographic number is also brazilian`() {
        val number = normalize("030312345678")

        assertTrue(number.isBrazilian)
        assertEquals("55030312345678", number.e164Digits)
    }

    @Test
    fun `trunk zero before the country code is removed`() {
        val number = normalize("055 31 98333-4444")

        assertTrue(number.isBrazilian)
        assertEquals("5531983334444", number.e164Digits)
    }

    @Test
    fun `dialing prefix zero zero five five is brazilian`() {
        val number = normalize("0055 31 98333-4444")

        assertTrue(number.isBrazilian)
        assertEquals("5531983334444", number.e164Digits)
        assertEquals("551122334455", normalize("00551122334455").e164Digits)
    }

    @Test
    fun `0800 keeps the zero and is not matched by the 0303 pattern`() {
        val number = normalize("08001234567")

        assertTrue(number.isBrazilian)
        assertEquals("5508001234567", number.e164Digits)
    }

    @Test
    fun `eight digit business number is brazilian`() {
        val number = normalize("40031234")

        assertTrue(number.isBrazilian)
        assertEquals("5540031234", number.e164Digits)
    }

    @Test
    fun `us number is foreign`() {
        val number = normalize("+1 415 555 0100")

        assertFalse(number.isBrazilian)
        assertEquals("14155550100", number.e164Digits)
    }

    @Test
    fun `uk number is foreign`() {
        val number = normalize("+44 20 7946 0018")

        assertFalse(number.isBrazilian)
        assertEquals("442079460018", number.e164Digits)
    }

    @Test
    fun `international dialing prefix with brazil is brazilian`() {
        val number = normalize("0055 11 2233 4455")

        assertTrue(number.isBrazilian)
        assertEquals("551122334455", number.e164Digits)
    }

    @Test
    fun `international dialing prefix with another country is foreign`() {
        val number = normalize("0044 20 7946 0018")

        assertFalse(number.isBrazilian)
        assertEquals("00442079460018", number.e164Digits)
    }

    @Test
    fun `tel scheme is removed only from the start`() {
        val foreign = normalize("tel:+14155550100")
        assertFalse(foreign.isBrazilian)
        assertEquals("14155550100", foreign.e164Digits)

        val brazilian = normalize("tel:+55 31 98333-4444")
        assertTrue(brazilian.isBrazilian)
        assertEquals("5531983334444", brazilian.e164Digits)

        val withColon = normalize("tel:0800:123")
        assertTrue(withColon.isBrazilian)
        assertEquals("550800123", withColon.e164Digits)
        assertEquals(normalize("0800:123").e164Digits, withColon.e164Digits)
    }

    @Test
    fun `text without digits produces no e164`() {
        assertNull(normalize("sem número").e164Digits)
        assertFalse(normalize("sem número").isBrazilian)
        assertNull(normalize("").e164Digits)
    }
}
