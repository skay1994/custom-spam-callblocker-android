package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {

    @Test
    fun `brazilian number with country code is normalized`() {
        val normalized = PhoneNumberNormalizer.normalize("+55 31 98333-4444")

        assertEquals(listOf("5531983334444", "31983334444"), normalized.candidates)
        assertTrue(normalized.isBrazilian)
    }

    @Test
    fun `trunk prefix is stripped and national form kept`() {
        val normalized = PhoneNumberNormalizer.normalize("031983334444")

        assertEquals(listOf("031983334444", "31983334444"), normalized.candidates)
        assertTrue(normalized.isBrazilian)
    }

    @Test
    fun `national mobile number is brazilian`() {
        val normalized = PhoneNumberNormalizer.normalize("31983334444")

        assertEquals(listOf("31983334444"), normalized.candidates)
        assertTrue(normalized.isBrazilian)
    }

    @Test
    fun `0303 service number is brazilian and keeps the zero`() {
        val normalized = PhoneNumberNormalizer.normalize("0303 1234 5678")

        assertEquals(listOf("030312345678", "30312345678"), normalized.candidates)
        assertTrue(normalized.isBrazilian)
    }

    @Test
    fun `country code without plus is brazilian`() {
        val normalized = PhoneNumberNormalizer.normalize("5511983334444")

        assertTrue(normalized.isBrazilian)
        assertTrue("11983334444" in normalized.candidates)
    }

    @Test
    fun `international dialing prefix reaches the national form`() {
        val normalized = PhoneNumberNormalizer.normalize("0055 31 98333-4444")

        assertTrue(normalized.isBrazilian)
        assertTrue("31983334444" in normalized.candidates)
    }

    @Test
    fun `us number is foreign and keeps only its own digits`() {
        val normalized = PhoneNumberNormalizer.normalize("+1 415 555 0100")

        assertFalse(normalized.isBrazilian)
        assertEquals(listOf("14155550100"), normalized.candidates)
    }

    @Test
    fun `uk number is foreign`() {
        val normalized = PhoneNumberNormalizer.normalize("+44 20 7946 0018")

        assertFalse(normalized.isBrazilian)
        assertEquals(listOf("442079460018"), normalized.candidates)
    }

    @Test
    fun `foreign number never loses digits neither the country code`() {
        val normalized = PhoneNumberNormalizer.normalize("+1 055 123 4567")

        assertFalse(normalized.isBrazilian)
        assertEquals(listOf("10551234567"), normalized.candidates)
    }

    @Test
    fun `text without digits has no candidates and is not brazilian`() {
        assertTrue(PhoneNumberNormalizer.normalize("sem número").candidates.isEmpty())
        assertFalse(PhoneNumberNormalizer.normalize("sem número").isBrazilian)
        assertTrue(PhoneNumberNormalizer.normalize("").candidates.isEmpty())
    }
}
