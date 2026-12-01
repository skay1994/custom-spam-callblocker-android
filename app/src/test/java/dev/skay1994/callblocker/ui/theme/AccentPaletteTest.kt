package dev.skay1994.callblocker.ui.theme

import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import dev.skay1994.callblocker.domain.AccentColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class AccentPaletteTest {

    @Test
    fun `every accent changes the accent roles and keeps the neutral base`() {
        val base = lightColorScheme(
            background = Color(0xFFF5F5F5),
            surface = Color(0xFFFAFAFA),
            surfaceVariant = Color(0xFFE7E7E7),
            surfaceContainerHigh = Color(0xFFEAEAEA),
        )

        AccentColor.entries.forEach { color ->
            val roles = color.roles(dark = false)
            val themed = base.withAccentRoles(roles)

            assertEquals(base.background, themed.background)
            assertEquals(base.surface, themed.surface)
            assertEquals(base.surfaceVariant, themed.surfaceVariant)
            assertEquals(base.surfaceContainerHigh, themed.surfaceContainerHigh)
            assertEquals(roles.primary, themed.primary)
            assertEquals(roles.onPrimary, themed.onPrimary)
            assertEquals(roles.primaryContainer, themed.primaryContainer)
        }
    }

    @Test
    fun `accents have distinct primaries`() {
        val primaries = AccentColor.entries.map { color -> color.roles(dark = false).primary }

        assertEquals(AccentColor.entries.size, primaries.distinct().size)
    }

    @Test
    fun `system roles win when the system color is enabled`() {
        val system = AccentColor.TEAL.roles(dark = true)

        assertEquals(system, resolveAccentRoles(true, AccentColor.BLUE, true, system))
        assertEquals(
            AccentColor.BLUE.roles(dark = true),
            resolveAccentRoles(false, AccentColor.BLUE, true, system),
        )
        assertEquals(
            AccentColor.BLUE.roles(dark = true),
            resolveAccentRoles(true, AccentColor.BLUE, true, null),
        )
    }

    @Test
    fun `every accent keeps text contrast at least 4_5`() {
        listOf(false, true).forEach { dark ->
            AccentColor.entries.forEach { color ->
                val roles = color.roles(dark)
                val label = color.name + " dark=" + dark

                assertTrue(label + " primary", contrast(roles.primary, roles.onPrimary) >= 4.5f)
                assertTrue(
                    label + " primaryContainer",
                    contrast(roles.primaryContainer, roles.onPrimaryContainer) >= 4.5f,
                )
                assertTrue(label + " secondary", contrast(roles.secondary, roles.onSecondary) >= 4.5f)
                assertTrue(label + " tertiary", contrast(roles.tertiary, roles.onTertiary) >= 4.5f)
            }
        }
    }

    private fun contrast(first: Color, second: Color): Float {
        val lighter = maxOf(first.luminance(), second.luminance())
        val darker = minOf(first.luminance(), second.luminance())
        return (lighter + 0.05f) / (darker + 0.05f)
    }
}
