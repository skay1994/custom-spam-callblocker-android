package dev.skay1994.callblocker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import dev.skay1994.callblocker.domain.AccentColor

/*
 * Superfícies são fixas (não mudam com a chave "Usar a cor do sistema"); só o grupo de
 * accent troca: teal do app quando desligada, cores do sistema quando ligada (API 31+).
 * Literais de cor só existem neste arquivo de tema.
 */

/** Verde de sucesso do app, independente do accent escolhido. */
@Immutable
data class SuccessColors(val container: Color, val onContainer: Color)

val LocalSuccessColors = staticCompositionLocalOf {
    SuccessColors(container = Color(0xFFB7F397), onContainer = Color(0xFF042100))
}

val MaterialTheme.successColors: SuccessColors
    @Composable
    @ReadOnlyComposable
    get() = LocalSuccessColors.current

private val SuccessLight = SuccessColors(
    container = Color(0xFFB7F397),
    onContainer = Color(0xFF042100),
)

private val SuccessDark = SuccessColors(
    container = Color(0xFF205107),
    onContainer = Color(0xFFB7F397),
)

/** Vermelho destrutivo do app, legível como vermelho no claro e no escuro. */
@Immutable
data class DestructiveColors(val color: Color)

val LocalDestructiveColors = staticCompositionLocalOf {
    DestructiveColors(color = Color(0xFFB3261E))
}

val MaterialTheme.destructiveColors: DestructiveColors
    @Composable
    @ReadOnlyComposable
    get() = LocalDestructiveColors.current

private val DestructiveLight = DestructiveColors(color = Color(0xFFB3261E))
private val DestructiveDark = DestructiveColors(color = Color(0xFFFF8A7A))

private val NeutralLightScheme = lightColorScheme(
    // base neutra fixa
    background = Color(0xFFF5F5F5),
    onBackground = Color(0xFF1B1B1B),
    surface = Color(0xFFFAFAFA),
    onSurface = Color(0xFF1B1B1B),
    surfaceVariant = Color(0xFFE7E7E7),
    onSurfaceVariant = Color(0xFF474747),
    surfaceDim = Color(0xFFDADADA),
    surfaceBright = Color(0xFFFAFAFA),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF7F7F7),
    surfaceContainer = Color(0xFFF0F0F0),
    surfaceContainerHigh = Color(0xFFEAEAEA),
    surfaceContainerHighest = Color(0xFFE2E2E2),
    outline = Color(0xFF7A7A7A),
    outlineVariant = Color(0xFFC6C6C6),
    inverseSurface = Color(0xFF303030),
    inverseOnSurface = Color(0xFFF2F2F2),
    // accent fixo do app (cinza)
    primary = Color(0xFF3C3C3C),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFE0E0E0),
    onPrimaryContainer = Color(0xFF1A1A1A),
    secondary = Color(0xFF5A5A5A),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE8E8E8),
    onSecondaryContainer = Color(0xFF1A1A1A),
    tertiary = Color(0xFF6A6A6A),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFEDEDED),
    onTertiaryContainer = Color(0xFF1A1A1A),
    surfaceTint = Color(0xFF3C3C3C),
)

private val NeutralDarkScheme = darkColorScheme(
    // base neutra fixa
    background = Color(0xFF101010),
    onBackground = Color(0xFFECECEC),
    surface = Color(0xFF141414),
    onSurface = Color(0xFFECECEC),
    surfaceVariant = Color(0xFF2B2B2B),
    onSurfaceVariant = Color(0xFFC9C9C9),
    surfaceDim = Color(0xFF0E0E0E),
    surfaceBright = Color(0xFF383838),
    surfaceContainerLowest = Color(0xFF0B0B0B),
    surfaceContainerLow = Color(0xFF181818),
    surfaceContainer = Color(0xFF1E1E1E),
    surfaceContainerHigh = Color(0xFF262626),
    surfaceContainerHighest = Color(0xFF303030),
    outline = Color(0xFF6F6F6F),
    outlineVariant = Color(0xFF444444),
    inverseSurface = Color(0xFFECECEC),
    inverseOnSurface = Color(0xFF1B1B1B),
    // accent fixo do app (cinza)
    primary = Color(0xFFE6E6E6),
    onPrimary = Color(0xFF1A1A1A),
    primaryContainer = Color(0xFF3A3A3A),
    onPrimaryContainer = Color(0xFFF2F2F2),
    secondary = Color(0xFFC7C7C7),
    onSecondary = Color(0xFF1A1A1A),
    secondaryContainer = Color(0xFF333333),
    onSecondaryContainer = Color(0xFFEDEDED),
    tertiary = Color(0xFFBDBDBD),
    onTertiary = Color(0xFF1A1A1A),
    tertiaryContainer = Color(0xFF2F2F2F),
    onTertiaryContainer = Color(0xFFEDEDED),
    surfaceTint = Color(0xFFE6E6E6),
)

@Composable
fun BloqueioPessoalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    accent: AccentColor = AccentColor.GRAY,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) NeutralDarkScheme else NeutralLightScheme

    val systemRoles = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        val dynamic = if (darkTheme) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }
        dynamic.toAccentRoles()
    } else {
        null
    }

    val roles = resolveAccentRoles(
        useSystemColor = systemRoles != null,
        accent = accent,
        dark = darkTheme,
        systemRoles = systemRoles,
    )

    val success = if (darkTheme) SuccessDark else SuccessLight
    val destructive = if (darkTheme) DestructiveDark else DestructiveLight
    CompositionLocalProvider(
        LocalSuccessColors provides success,
        LocalDestructiveColors provides destructive,
    ) {
        MaterialTheme(colorScheme = base.withAccentRoles(roles), content = content)
    }
}
