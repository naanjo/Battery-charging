package com.example.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.R

private val PretendardThinFamily = FontFamily(
    Font(R.font.pretendard_thin, FontWeight.Thin)
)

private val UnifiedThinWeight = FontWeight.Thin

val Typography = Typography(
    displayLarge = TextStyle(
        fontFamily = PretendardThinFamily,
        fontWeight = UnifiedThinWeight,
        fontSize = 72.sp,
        lineHeight = 78.sp,
        letterSpacing = (-1.5).sp,
        fontFeatureSettings = "tnum"
    ),
    displayMedium = TextStyle(
        fontFamily = PretendardThinFamily,
        fontWeight = UnifiedThinWeight,
        fontSize = 52.sp,
        lineHeight = 58.sp,
        letterSpacing = (-0.8).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineMedium = TextStyle(
        fontFamily = PretendardThinFamily,
        fontWeight = UnifiedThinWeight,
        fontSize = 26.sp,
        lineHeight = 34.sp,
        letterSpacing = (-0.25).sp,
        fontFeatureSettings = "tnum"
    ),
    headlineSmall = TextStyle(
        fontFamily = PretendardThinFamily,
        fontWeight = UnifiedThinWeight,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleLarge = TextStyle(
        fontFamily = PretendardThinFamily,
        fontWeight = UnifiedThinWeight,
        fontSize = 24.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.2).sp,
        fontFeatureSettings = "tnum"
    ),
    titleMedium = TextStyle(
        fontFamily = PretendardThinFamily,
        fontWeight = UnifiedThinWeight,
        fontSize = 17.sp,
        lineHeight = 22.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    ),
    bodyLarge = TextStyle(
        fontFamily = PretendardThinFamily,
        fontWeight = UnifiedThinWeight,
        fontSize = 16.sp,
        lineHeight = 24.sp,
        letterSpacing = 0.sp,
        fontFeatureSettings = "tnum"
    )
)
