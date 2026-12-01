package dev.skay1994.callblocker.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

/*
 * Superfícies são fixas (não mudam com a chave "Usar a cor do sistema"); só o grupo de
 * accent troca: teal do app quando desligada, cores do sistema quando ligada (API 31+).
 * Literais de cor só existem neste arquivo de tema.
 */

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
    outline = Color(0xFF767676),
    outlineVariant = Color(0xFFC6C6C6),
    inverseSurface = Color(0xFF303030),
    inverseOnSurface = Color(0xFFF2F2F2),
    // accent fixo do app (teal)
    primary = Color(0xFF006A60),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFF74F8E5),
    onPrimaryContainer = Color(0xFF00201C),
    secondary = Color(0xFF4A635F),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFCCE8E2),
    onSecondaryContainer = Color(0xFF05201C),
    tertiary = Color(0xFF456179),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFCCE5FF),
    onTertiaryContainer = Color(0xFF001E31),
    surfaceTint = Color(0xFF006A60),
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
    outline = Color(0xFF9A9A9A),
    outlineVariant = Color(0xFF444444),
    inverseSurface = Color(0xFFECECEC),
    inverseOnSurface = Color(0xFF1B1B1B),
    // accent fixo do app (teal)
    primary = Color(0xFF53DBC9),
    onPrimary = Color(0xFF003731),
    primaryContainer = Color(0xFF005048),
    onPrimaryContainer = Color(0xFF74F8E5),
    secondary = Color(0xFFB1CCC6),
    onSecondary = Color(0xFF1C3531),
    secondaryContainer = Color(0xFF334B47),
    onSecondaryContainer = Color(0xFFCCE8E2),
    tertiary = Color(0xFFACCAE5),
    onTertiary = Color(0xFF143349),
    tertiaryContainer = Color(0xFF2C4960),
    onTertiaryContainer = Color(0xFFCCE5FF),
    surfaceTint = Color(0xFF53DBC9),
)

@Composable
fun BloqueioPessoalTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val base = if (darkTheme) NeutralDarkScheme else NeutralLightScheme

    val colorScheme = if (dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val context = LocalContext.current
        val dynamic = if (darkTheme) {
            dynamicDarkColorScheme(context)
        } else {
            dynamicLightColorScheme(context)
        }

        base.copy(
            primary = dynamic.primary,
            onPrimary = dynamic.onPrimary,
            primaryContainer = dynamic.primaryContainer,
            onPrimaryContainer = dynamic.onPrimaryContainer,
            secondary = dynamic.secondary,
            onSecondary = dynamic.onSecondary,
            secondaryContainer = dynamic.secondaryContainer,
            onSecondaryContainer = dynamic.onSecondaryContainer,
            tertiary = dynamic.tertiary,
            onTertiary = dynamic.onTertiary,
            tertiaryContainer = dynamic.tertiaryContainer,
            onTertiaryContainer = dynamic.onTertiaryContainer,
        )
    } else {
        base
    }

    MaterialTheme(colorScheme = colorScheme, content = content)
}
