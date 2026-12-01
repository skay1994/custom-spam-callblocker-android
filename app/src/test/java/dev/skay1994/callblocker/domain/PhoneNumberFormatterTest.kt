package dev.skay1994.callblocker.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneNumberFormatterTest {

    @Test
    fun `mobile e164 is formatted for reading`() {
        assertEquals("+55 31 98333-4444", PhoneNumberFormatter.forDisplay("5531983334444"))
    }

    @Test
    fun `landline e164 is formatted for reading`() {
        assertEquals("+55 31 3333-4444", PhoneNumberFormatter.forDisplay("553133334444"))
    }

    @Test
    fun `non geographic number keeps its digits`() {
        assertEquals("+55 03031234567", PhoneNumberFormatter.forDisplay("5503031234567"))
    }

    @Test
    fun `foreign number gets a leading plus`() {
        assertEquals("+14155550100", PhoneNumberFormatter.forDisplay("14155550100"))
    }

    @Test
    fun `international dialing prefix is not shown`() {
        assertEquals("+442079460018", PhoneNumberFormatter.forDisplay("00442079460018"))
        assertEquals("+55 31 98333-4444", PhoneNumberFormatter.forDisplay("005531983334444"))
    }
}
