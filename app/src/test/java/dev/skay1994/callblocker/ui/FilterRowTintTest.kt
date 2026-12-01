package dev.skay1994.callblocker.ui

import androidx.compose.ui.graphics.Color
import dev.skay1994.callblocker.domain.FilterAction
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class FilterRowTintTest {

    private val errorContainer = Color(0xFFBA1A1A)
    private val successContainer = Color(0xFFB7F397)

    @Test
    fun `block uses the error container with the row alpha`() {
        val tint = filterRowTint(FilterAction.BLOCK, errorContainer, successContainer)

        assertEquals(errorContainer, tint.container)
        assertEquals(FILTER_ROW_TINT_ALPHA, tint.alpha, 0f)
        assertEquals(FILTER_ROW_TINT_ALPHA, tint.applied().alpha, 0.01f)
    }

    @Test
    fun `allow uses the success container with the row alpha`() {
        val tint = filterRowTint(FilterAction.ALLOW, errorContainer, successContainer)

        assertEquals(successContainer, tint.container)
        assertEquals(FILTER_ROW_TINT_ALPHA, tint.alpha, 0f)
        assertEquals(0.15f, tint.applied().alpha, 0.01f)
    }

    @Test
    fun `the two actions map to different containers with the same alpha`() {
        val block = filterRowTint(FilterAction.BLOCK, errorContainer, successContainer)
        val allow = filterRowTint(FilterAction.ALLOW, errorContainer, successContainer)

        assertNotEquals(block.container, allow.container)
        assertEquals(block.alpha, allow.alpha, 0f)
    }
}
