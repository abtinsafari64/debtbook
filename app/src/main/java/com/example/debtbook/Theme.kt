package com.example.debtbook

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

val Vazir = FontFamily(
    Font(R.font.vazirmatn_regular, FontWeight.Normal),
    Font(R.font.vazirmatn_bold, FontWeight.Bold)
)

private val AppColors = lightColorScheme(
    primary = Color(0xFF0F766E),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCCEFEA),
    onPrimaryContainer = Color(0xFF05302C),
    secondaryContainer = Color(0xFFD5EEEA),
    onSecondaryContainer = Color(0xFF05302C),
    error = Color(0xFFC62828),
    background = Color(0xFFF3F6F6),
    surface = Color.White,
    surfaceVariant = Color.White,
    surfaceContainerHighest = Color.White,
    surfaceContainerHigh = Color.White,
    surfaceContainer = Color.White,
    surfaceContainerLow = Color.White
)

private fun appTypography(): Typography {
    val t = Typography()
    return Typography(
        displayLarge = t.displayLarge.copy(fontFamily = Vazir),
        displayMedium = t.displayMedium.copy(fontFamily = Vazir),
        displaySmall = t.displaySmall.copy(fontFamily = Vazir),
        headlineLarge = t.headlineLarge.copy(fontFamily = Vazir),
        headlineMedium = t.headlineMedium.copy(fontFamily = Vazir),
        headlineSmall = t.headlineSmall.copy(fontFamily = Vazir),
        titleLarge = t.titleLarge.copy(fontFamily = Vazir),
        titleMedium = t.titleMedium.copy(fontFamily = Vazir),
        titleSmall = t.titleSmall.copy(fontFamily = Vazir),
        bodyLarge = t.bodyLarge.copy(fontFamily = Vazir),
        bodyMedium = t.bodyMedium.copy(fontFamily = Vazir),
        bodySmall = t.bodySmall.copy(fontFamily = Vazir),
        labelLarge = t.labelLarge.copy(fontFamily = Vazir),
        labelMedium = t.labelMedium.copy(fontFamily = Vazir),
        labelSmall = t.labelSmall.copy(fontFamily = Vazir)
    )
}

private val AppShapes = Shapes(
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp)
)

@Composable
fun AppTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = appTypography(),
        shapes = AppShapes,
        content = content
    )
}
