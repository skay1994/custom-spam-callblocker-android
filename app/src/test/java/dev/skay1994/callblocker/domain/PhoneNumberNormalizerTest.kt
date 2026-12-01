package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneNumberNormalizerTest {

    @Test
    fun `country code with spaces and hyphens produces national form`() {
        val normalized = PhoneNumberNormalizer.normalize("+55 31 98333-4444")

        assertEquals(listOf("5531983334444", "31983334444"), normalized.candidates)
    }

    @Test
    fun `trunk prefix is stripped and national form kept`() {
        val normalized = PhoneNumberNormalizer.normalize("031983334444")

        assertEquals(listOf("031983334444", "31983334444"), normalized.candidates)
    }

    @Test
    fun `already national number stays alone`() {
        val normalized = PhoneNumberNormalizer.normalize("31983334444")

        assertEquals(listOf("31983334444"), normalized.candidates)
    }

    @Test
    fun `0303 service number keeps its zero and gains a stripped form`() {
        val normalized = PhoneNumberNormalizer.normalize("0303 1234 5678")

        assertEquals(listOf("030312345678", "30312345678"), normalized.candidates)
    }

    @Test
    fun `candidates never repeat`() {
        val normalized = PhoneNumberNormalizer.normalize("5531983334444")

        assertEquals(normalized.candidates.distinct(), normalized.candidates)
        assertFalse(normalized.candidates.isEmpty())
    }

    @Test
    fun `full international number with trunk prefix reaches the national form`() {
        val normalized = PhoneNumberNormalizer.normalize("055 31 98333-4444")

        assertTrue("31983334444" in normalized.candidates)
        assertEquals(normalized.candidates.distinct(), normalized.candidates)
    }

    @Test
    fun `text without digits produces no candidates`() {
        assertTrue(PhoneNumberNormalizer.normalize("sem número").candidates.isEmpty())
        assertTrue(PhoneNumberNormalizer.normalize("").candidates.isEmpty())
    }
}
