package com.example.ui

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.ui.theme.CapSavoirTypography

/**
 * Palette officielle "Premium Education & Management" — CAP SAVOIR MANAGER.
 */
object PremiumEducationPalette {
    val BleuEncreProfond = Color(0xFF172B46) // #172B46 · Navigation et structure
    val BleuArdoise = Color(0xFF29445F)      // #29445F · Surfaces secondaires
    val IvoireNaturel = Color(0xFFF5F4F0)    // #F5F4F0 · Fond général
    val BlancPur = Color(0xFFFFFFFF)         // #FFFFFF · Cartes et formulaires
    val OrangeChaleureux = Color(0xFFF28A45) // #F28A45 · Actions principales et identité
    val VertSauge = Color(0xFF27856F)        // #27856F · Validations et succès
    val BleuBrume = Color(0xFFDCE8F0)        // #DCE8F0 · Informations secondaires
    val LavandeDouce = Color(0xFFE9E5F2)     // #E9E5F2 · Accents complémentaires
    val AmbreAlerte = Color(0xFFD99A32)      // #D99A32 · Alertes
    val RougeErreur = Color(0xFFC94F55)      // #C94F55 · Erreurs
    val RougeErreurBg = Color(0xFFFCECEC)
    val VertSaugeBg = Color(0xFFE7F5F1)
    val VertSaugeTexte = Color(0xFF1B5E4E)
    val BordureSubtile = Color(0xFFE2DFD7)
}

val PremiumEducationLightColorScheme = lightColorScheme(
    primary = PremiumEducationPalette.BleuEncreProfond,
    onPrimary = PremiumEducationPalette.BlancPur,
    primaryContainer = PremiumEducationPalette.BleuBrume,
    onPrimaryContainer = PremiumEducationPalette.BleuEncreProfond,
    secondary = PremiumEducationPalette.OrangeChaleureux,
    onSecondary = PremiumEducationPalette.BleuEncreProfond,
    secondaryContainer = PremiumEducationPalette.BleuArdoise,
    onSecondaryContainer = PremiumEducationPalette.BlancPur,
    tertiary = PremiumEducationPalette.VertSauge,
    onTertiary = PremiumEducationPalette.BlancPur,
    tertiaryContainer = PremiumEducationPalette.VertSaugeBg,
    onTertiaryContainer = PremiumEducationPalette.VertSaugeTexte,
    background = PremiumEducationPalette.IvoireNaturel,
    onBackground = PremiumEducationPalette.BleuEncreProfond,
    surface = PremiumEducationPalette.BlancPur,
    onSurface = PremiumEducationPalette.BleuEncreProfond,
    surfaceVariant = PremiumEducationPalette.LavandeDouce,
    onSurfaceVariant = PremiumEducationPalette.BleuArdoise,
    outline = PremiumEducationPalette.BordureSubtile,
    outlineVariant = PremiumEducationPalette.BleuBrume,
    error = PremiumEducationPalette.RougeErreur,
    onError = PremiumEducationPalette.BlancPur,
    errorContainer = PremiumEducationPalette.RougeErreurBg,
    onErrorContainer = PremiumEducationPalette.RougeErreur
)

val PremiumEducationShapes = Shapes(
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(22.dp)
)

@Composable
fun CapSavoirTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = PremiumEducationLightColorScheme,
        typography = CapSavoirTypography,
        shapes = PremiumEducationShapes,
        content = content
    )
}
