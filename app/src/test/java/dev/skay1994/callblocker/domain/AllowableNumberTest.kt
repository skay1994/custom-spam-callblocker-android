package dev.skay1994.callblocker.domain

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AllowableNumberTest {

    @Test
    fun `brazilian canonical numbers are allowable`() {
        assertTrue(isAllowableNumber("5531983334444"))
        assertTrue(isAllowableNumber("553133334444"))
    }

    @Test
    fun `foreign numbers are not allowable`() {
        assertFalse(isAllowableNumber("14155550100"))
        assertFalse(isAllowableNumber("442079460018"))
    }

    @Test
    fun `short or blank values are not allowable`() {
        assertFalse(isAllowableNumber(""))
        assertFalse(isAllowableNumber("553198333"))
    }
}
