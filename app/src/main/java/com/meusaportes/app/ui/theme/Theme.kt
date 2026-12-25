package com.meusaportes.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import com.meusaportes.app.data.local.TemaApp

private val EmeraldLightPrimary = Color(0xFF006B54)
private val EmeraldLightOnPrimary = Color(0xFFFFFFFF)
private val EmeraldLightPrimaryContainer = Color(0xFFA7F3DA)
private val EmeraldLightOnPrimaryContainer = Color(0xFF002018)

private val SlateLightSecondary = Color(0xFF3E5F73)
private val SlateLightOnSecondary = Color(0xFFFFFFFF)
private val SlateLightSecondaryContainer = Color(0xFFCFE6F6)
private val SlateLightOnSecondaryContainer = Color(0xFF091E2B)

private val AmberLightTertiary = Color(0xFFB45309)
private val AmberLightOnTertiary = Color(0xFFFFFFFF)
private val AmberLightTertiaryContainer = Color(0xFFFFE5B8)
private val AmberLightOnTertiaryContainer = Color(0xFF331800)

private val LightColorScheme = lightColorScheme(
    primary = EmeraldLightPrimary,
    onPrimary = EmeraldLightOnPrimary,
    primaryContainer = EmeraldLightPrimaryContainer,
    onPrimaryContainer = EmeraldLightOnPrimaryContainer,
    secondary = SlateLightSecondary,
    onSecondary = SlateLightOnSecondary,
    secondaryContainer = SlateLightSecondaryContainer,
    onSecondaryContainer = SlateLightOnSecondaryContainer,
    tertiary = AmberLightTertiary,
    onTertiary = AmberLightOnTertiary,
    tertiaryContainer = AmberLightTertiaryContainer,
    onTertiaryContainer = AmberLightOnTertiaryContainer,
    background = Color(0xFFF6FAF8),
    onBackground = Color(0xFF171D1B),
    surface = Color(0xFFF6FAF8),
    onSurface = Color(0xFF171D1B),
    surfaceVariant = Color(0xFFDBE5E0),
    onSurfaceVariant = Color(0xFF3F4945),
    surfaceContainerLow = Color(0xFFFFFFFF),
    surfaceContainer = Color(0xFFEEF4F1),
    outline = Color(0xFF6F7975),
    error = Color(0xFFBA1A1A),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFF68DBBA),
    onPrimary = Color(0xFF00382B),
    primaryContainer = Color(0xFF00513F),
    onPrimaryContainer = Color(0xFFA7F3DA),
    secondary = Color(0xFF9AC7E3),
    onSecondary = Color(0xFF0F3346),
    secondaryContainer = Color(0xFF274A5E),
    onSecondaryContainer = Color(0xFFCFE6F6),
    tertiary = Color(0xFFFBBF24),
    onTertiary = Color(0xFF452400),
    tertiaryContainer = Color(0xFF663800),
    onTertiaryContainer = Color(0xFFFFE5B8),
    background = Color(0xFF0F1513),
    onBackground = Color(0xFFDEE4E0),
    surface = Color(0xFF0F1513),
    onSurface = Color(0xFFDEE4E0),
    surfaceVariant = Color(0xFF3F4945),
    onSurfaceVariant = Color(0xFFBFC9C4),
    surfaceContainerLow = Color(0xFF171E1B),
    surfaceContainer = Color(0xFF1B2320),
    outline = Color(0xFF89938F),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6)
)

object ChartColors {
    val CurvaTotalLight = Color(0xFF006B54)
    val CurvaTotalDark = Color(0xFF68DBBA)
    val CurvaAportesLight = Color(0xFF3E5F73)
    val CurvaAportesDark = Color(0xFF9AC7E3)
    val LinhaMetaLight = Color(0xFFD97706)
    val LinhaMetaDark = Color(0xFFFBBF24)
}

@Composable
fun MeusAportesTheme(
    temaApp: TemaApp = TemaApp.SISTEMA,
    content: @Composable () -> Unit
) {
    val darkTheme = when (temaApp) {
        TemaApp.SISTEMA -> isSystemInDarkTheme()
        TemaApp.CLARO -> false
        TemaApp.ESCURO -> true
    }

    MaterialTheme(
        colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme,
        typography = Typography(),
        content = content
    )
}
