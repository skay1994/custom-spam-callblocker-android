package dev.skay1994.callblocker.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import dev.skay1994.callblocker.domain.AccentColor

/** Grupo de accent que muda com a escolha do usuário (superfícies ficam na base neutra). */
data class AccentRoles(
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
)

private fun accent(
    primary: Long,
    onPrimary: Long,
    primaryContainer: Long,
    onPrimaryContainer: Long,
    secondary: Long,
    onSecondary: Long,
    secondaryContainer: Long,
    onSecondaryContainer: Long,
    tertiary: Long,
    onTertiary: Long,
    tertiaryContainer: Long,
    onTertiaryContainer: Long,
): AccentRoles = AccentRoles(
    primary = Color(primary),
    onPrimary = Color(onPrimary),
    primaryContainer = Color(primaryContainer),
    onPrimaryContainer = Color(onPrimaryContainer),
    secondary = Color(secondary),
    onSecondary = Color(onSecondary),
    secondaryContainer = Color(secondaryContainer),
    onSecondaryContainer = Color(onSecondaryContainer),
    tertiary = Color(tertiary),
    onTertiary = Color(onTertiary),
    tertiaryContainer = Color(tertiaryContainer),
    onTertiaryContainer = Color(onTertiaryContainer),
)

private data class AccentPair(val light: AccentRoles, val dark: AccentRoles)

private val ACCENTS: Map<AccentColor, AccentPair> = mapOf(
    AccentColor.BLUE to AccentPair(
        light = accent(
            0xFF0061A4, 0xFFFFFFFF, 0xFFD1E4FF, 0xFF001D36,
            0xFF535F70, 0xFFFFFFFF, 0xFFD7E3F7, 0xFF101C2B,
            0xFF6B5778, 0xFFFFFFFF, 0xFFF2DAFF, 0xFF251431,
        ),
        dark = accent(
            0xFF9ECAFF, 0xFF003258, 0xFF00497D, 0xFFD1E4FF,
            0xFFBBC7DB, 0xFF253140, 0xFF3B4858, 0xFFD7E3F7,
            0xFFD6BEE4, 0xFF3B2948, 0xFF523F5F, 0xFFF2DAFF,
        ),
    ),
    AccentColor.TEAL to AccentPair(
        light = accent(
            0xFF006A6A, 0xFFFFFFFF, 0xFF6FF7F6, 0xFF002020,
            0xFF4A6363, 0xFFFFFFFF, 0xFFCCE8E7, 0xFF051F1F,
            0xFF4B607C, 0xFFFFFFFF, 0xFFD3E4FF, 0xFF041C35,
        ),
        dark = accent(
            0xFF4CDADA, 0xFF003737, 0xFF004F4F, 0xFF6FF7F6,
            0xFFB0CCCB, 0xFF1A3535, 0xFF324B4B, 0xFFCCE8E7,
            0xFFB3C8E8, 0xFF1C314B, 0xFF334863, 0xFFD3E4FF,
        ),
    ),
    AccentColor.GREEN to AccentPair(
        light = accent(
            0xFF386A20, 0xFFFFFFFF, 0xFFB7F397, 0xFF042100,
            0xFF55624C, 0xFFFFFFFF, 0xFFD9E7CB, 0xFF131F0D,
            0xFF38656A, 0xFFFFFFFF, 0xFFBCE9EF, 0xFF002023,
        ),
        dark = accent(
            0xFF9CD67D, 0xFF0C3900, 0xFF205107, 0xFFB7F397,
            0xFFBDCBB0, 0xFF283420, 0xFF3E4A35, 0xFFD9E7CB,
            0xFFA0CFD5, 0xFF00373C, 0xFF1F4E53, 0xFFBCE9EF,
        ),
    ),
    AccentColor.YELLOW to AccentPair(
        light = accent(
            0xFF6C5E00, 0xFFFFFFFF, 0xFFF9E287, 0xFF211B00,
            0xFF645E3E, 0xFFFFFFFF, 0xFFECE3BB, 0xFF1F1B04,
            0xFF406652, 0xFFFFFFFF, 0xFFC2ECDA, 0xFF002117,
        ),
        dark = accent(
            0xFFDCC65B, 0xFF393000, 0xFF524700, 0xFFF9E287,
            0xFFD0C89E, 0xFF35311A, 0xFF4C4730, 0xFFECE3BB,
            0xFFA6D0BE, 0xFF0F3728, 0xFF274E3E, 0xFFC2ECDA,
        ),
    ),
    AccentColor.ORANGE to AccentPair(
        light = accent(
            0xFF8B5000, 0xFFFFFFFF, 0xFFFFDCC2, 0xFF2E1500,
            0xFF725A42, 0xFFFFFFFF, 0xFFFFDCC2, 0xFF2A1704,
            0xFF5A6132, 0xFFFFFFFF, 0xFFDEE6A9, 0xFF171E00,
        ),
        dark = accent(
            0xFFFFB870, 0xFF4A2800, 0xFF693C00, 0xFFFFDCC2,
            0xFFE1C1A4, 0xFF402C18, 0xFF58422C, 0xFFFFDCC2,
            0xFFC2CA8F, 0xFF2C3300, 0xFF424A1B, 0xFFDEE6A9,
        ),
    ),
    AccentColor.RED to AccentPair(
        light = accent(
            0xFFBA1A1A, 0xFFFFFFFF, 0xFFFFDAD6, 0xFF410002,
            0xFF775651, 0xFFFFFFFF, 0xFFFFDAD6, 0xFF2C1512,
            0xFF705C2E, 0xFFFFFFFF, 0xFFFBDEA2, 0xFF251A00,
        ),
        dark = accent(
            0xFFFFB4AB, 0xFF690005, 0xFF93000A, 0xFFFFDAD6,
            0xFFE7BDB6, 0xFF442925, 0xFF5D3F3B, 0xFFFFDAD6,
            0xFFDEC48C, 0xFF3F2E04, 0xFF574400, 0xFFFBDEA2,
        ),
    ),
    AccentColor.PINK to AccentPair(
        light = accent(
            0xFF984061, 0xFFFFFFFF, 0xFFFFD9E2, 0xFF3E001D,
            0xFF74565F, 0xFFFFFFFF, 0xFFFFD9E2, 0xFF2B151C,
            0xFF7C5635, 0xFFFFFFFF, 0xFFFFDCC2, 0xFF2E1500,
        ),
        dark = accent(
            0xFFFFB0C8, 0xFF5E1133, 0xFF7B2949, 0xFFFFD9E2,
            0xFFE2BDC6, 0xFF422931, 0xFF5A3F47, 0xFFFFD9E2,
            0xFFEEBE94, 0xFF462A0C, 0xFF614025, 0xFFFFDCC2,
        ),
    ),
    AccentColor.PURPLE to AccentPair(
        light = accent(
            0xFF6750A4, 0xFFFFFFFF, 0xFFEADDFF, 0xFF21005D,
            0xFF625B71, 0xFFFFFFFF, 0xFFE8DEF8, 0xFF1D192B,
            0xFF7D5260, 0xFFFFFFFF, 0xFFFFD8E4, 0xFF31111D,
        ),
        dark = accent(
            0xFFD0BCFF, 0xFF381E72, 0xFF4F378B, 0xFFEADDFF,
            0xFFCCC2DC, 0xFF332D41, 0xFF4A4458, 0xFFE8DEF8,
            0xFFEFB8C8, 0xFF492532, 0xFF633B48, 0xFFFFD8E4,
        ),
    ),
    AccentColor.INDIGO to AccentPair(
        light = accent(
            0xFF4355B9, 0xFFFFFFFF, 0xFFDEE0FF, 0xFF00105C,
            0xFF5B5D72, 0xFFFFFFFF, 0xFFE0E1F9, 0xFF181A2C,
            0xFF77536D, 0xFFFFFFFF, 0xFFFFD7F1, 0xFF2D1228,
        ),
        dark = accent(
            0xFFBAC3FF, 0xFF08218A, 0xFF293CA0, 0xFFDEE0FF,
            0xFFC4C5DD, 0xFF2D2F42, 0xFF434659, 0xFFE0E1F9,
            0xFFE6BAD7, 0xFF44263D, 0xFF5D3C55, 0xFFFFD7F1,
        ),
    ),
    AccentColor.BROWN to AccentPair(
        light = accent(
            0xFF845400, 0xFFFFFFFF, 0xFFFFDDB5, 0xFF2B1700,
            0xFF6F5B40, 0xFFFFFFFF, 0xFFFADEBC, 0xFF281806,
            0xFF58633A, 0xFFFFFFFF, 0xFFDCE8B6, 0xFF161E00,
        ),
        dark = accent(
            0xFFFFB951, 0xFF452B00, 0xFF663E00, 0xFFFFDDB5,
            0xFFDCC2A1, 0xFF3E2E17, 0xFF56442B, 0xFFFADEBC,
            0xFFC0CC9C, 0xFF2B3312, 0xFF414A26, 0xFFDCE8B6,
        ),
    ),
    AccentColor.GRAY to AccentPair(
        light = accent(
            0xFF3C3C3C, 0xFFFFFFFF, 0xFFE0E0E0, 0xFF1A1A1A,
            0xFF5A5A5A, 0xFFFFFFFF, 0xFFE8E8E8, 0xFF1A1A1A,
            0xFF6A6A6A, 0xFFFFFFFF, 0xFFEDEDED, 0xFF1A1A1A,
        ),
        dark = accent(
            0xFFE6E6E6, 0xFF1A1A1A, 0xFF3A3A3A, 0xFFF2F2F2,
            0xFFC7C7C7, 0xFF1A1A1A, 0xFF333333, 0xFFEDEDED,
            0xFFBDBDBD, 0xFF1A1A1A, 0xFF2F2F2F, 0xFFEDEDED,
        ),
    ),
)

fun AccentColor.roles(dark: Boolean): AccentRoles {
    val pair = ACCENTS.getValue(this)
    return if (dark) pair.dark else pair.light
}

/** O sistema tem precedência: com useSystemColor e roles do sistema, elas vencem. */
fun resolveAccentRoles(
    useSystemColor: Boolean,
    accent: AccentColor,
    dark: Boolean,
    systemRoles: AccentRoles?,
): AccentRoles = if (useSystemColor && systemRoles != null) systemRoles else accent.roles(dark)

fun ColorScheme.toAccentRoles(): AccentRoles = AccentRoles(
    primary = primary,
    onPrimary = onPrimary,
    primaryContainer = primaryContainer,
    onPrimaryContainer = onPrimaryContainer,
    secondary = secondary,
    onSecondary = onSecondary,
    secondaryContainer = secondaryContainer,
    onSecondaryContainer = onSecondaryContainer,
    tertiary = tertiary,
    onTertiary = onTertiary,
    tertiaryContainer = tertiaryContainer,
    onTertiaryContainer = onTertiaryContainer,
)

fun ColorScheme.withAccentRoles(roles: AccentRoles): ColorScheme = copy(
    primary = roles.primary,
    onPrimary = roles.onPrimary,
    primaryContainer = roles.primaryContainer,
    onPrimaryContainer = roles.onPrimaryContainer,
    secondary = roles.secondary,
    onSecondary = roles.onSecondary,
    secondaryContainer = roles.secondaryContainer,
    onSecondaryContainer = roles.onSecondaryContainer,
    tertiary = roles.tertiary,
    onTertiary = roles.onTertiary,
    tertiaryContainer = roles.tertiaryContainer,
    onTertiaryContainer = roles.onTertiaryContainer,
)
