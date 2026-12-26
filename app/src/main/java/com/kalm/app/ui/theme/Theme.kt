package com.kalm.app.ui.theme

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private val KalmLightColorScheme = lightColorScheme(
    primary = SageGreen,
    onPrimary = SoftWhite,
    primaryContainer = SageGreenSoft,
    onPrimaryContainer = DeepCharcoal,
    secondary = DustyLavender,
    onSecondary = SoftWhite,
    secondaryContainer = DustyLavenderSoft,
    onSecondaryContainer = DeepCharcoal,
    tertiary = SoftPeach,
    onTertiary = DeepCharcoal,
    tertiaryContainer = SoftPeachSoft,
    onTertiaryContainer = DeepCharcoal,
    background = WarmCream,
    onBackground = DeepCharcoal,
    surface = SoftWhite,
    onSurface = DeepCharcoal,
    surfaceVariant = SoftSand,
    onSurfaceVariant = MutedSlate,
    outline = HairlineBorder,
    outlineVariant = HairlineBorder,
)

private val KalmTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Light,
        fontSize = 52.sp,
        lineHeight = 58.sp,
        letterSpacing = (-1.0).sp,
        color = DeepCharcoal,
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        color = DeepCharcoal,
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 19.sp,
        lineHeight = 26.sp,
        color = DeepCharcoal,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        color = DeepCharcoal,
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 15.sp,
        lineHeight = 22.sp,
        color = DeepCharcoal,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.sp,
        lineHeight = 19.sp,
        color = MutedSlate,
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        lineHeight = 20.sp,
        letterSpacing = 0.1.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
        color = MutedSlate,
    ),
)

@Composable
fun KalmTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KalmLightColorScheme,
        typography = KalmTypography,
        content = content,
    )
}

@Composable
fun KalmCard(
    modifier: Modifier = Modifier,
    containerColor: Color = SoftWhite,
    borderColor: Color = HairlineBorder,
    content: @Composable () -> Unit,
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = containerColor),
        border = BorderStroke(1.dp, borderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        content()
    }
}
