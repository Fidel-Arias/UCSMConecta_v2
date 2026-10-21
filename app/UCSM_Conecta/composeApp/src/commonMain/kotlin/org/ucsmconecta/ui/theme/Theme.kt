package org.ucsmconecta.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import org.jetbrains.compose.resources.Font
import ucsmconecta.composeapp.generated.resources.ReadexProBold
import ucsmconecta.composeapp.generated.resources.ReadexPro_SemiBold
import ucsmconecta.composeapp.generated.resources.Res

private val UcsmColorScheme = lightColorScheme(
    primary = PrimaryColor,
    onPrimary = InkColor,
    primaryContainer = SecondaryColor,
    onPrimaryContainer = InkColor,
    secondary = PrimaryDarkColor,
    onSecondary = Color.White,
    secondaryContainer = SecondaryColor,
    onSecondaryContainer = InkColor,
    background = Color.White,
    onBackground = InkColor,
    surface = Color.White,
    onSurface = InkColor,
    surfaceVariant = MistColor,
    onSurfaceVariant = InkMutedColor,
    outline = LineColor,
    error = ErrorColor,
    onError = Color.White,
    errorContainer = ErrorSurfaceColor,
    onErrorContainer = ErrorTextColor
)

/** Familia para títulos y cifras destacadas (Readex Pro Bold). */
@Composable
fun displayFontFamily(): FontFamily = FontFamily(Font(Res.font.ReadexProBold))

/** Familia para subtítulos y etiquetas (Readex Pro SemiBold). */
@Composable
fun labelFontFamily(): FontFamily = FontFamily(Font(Res.font.ReadexPro_SemiBold))

@Composable
fun UcsmTheme(content: @Composable () -> Unit) {
    val display = displayFontFamily()
    val label = labelFontFamily()
    val base = Typography()
    val typography = base.copy(
        headlineMedium = base.headlineMedium.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        titleLarge = base.titleLarge.copy(fontFamily = display, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = label),
        labelLarge = base.labelLarge.copy(fontFamily = label),
        labelMedium = base.labelMedium.copy(fontFamily = label),
        bodyMedium = TextStyle(fontSize = 15.sp, lineHeight = 22.sp),
        bodySmall = TextStyle(fontSize = 13.sp, lineHeight = 18.sp)
    )
    MaterialTheme(
        colorScheme = UcsmColorScheme,
        typography = typography,
        content = content
    )
}
