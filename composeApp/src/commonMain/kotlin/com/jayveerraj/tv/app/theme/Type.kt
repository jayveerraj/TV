package com.jayveerraj.tv.app.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.intl.Locale
import com.jayveerraj.tv.resources.Res
import com.jayveerraj.tv.resources.mukta_400
import com.jayveerraj.tv.resources.mukta_500
import com.jayveerraj.tv.resources.mukta_700
import com.jayveerraj.tv.resources.mukta_vaani_400
import com.jayveerraj.tv.resources.mukta_vaani_500
import com.jayveerraj.tv.resources.mukta_vaani_700
import org.jetbrains.compose.resources.Font

/**
 * Mukta (Latin + Devanagari) and Mukta Vaani (Latin + Gujarati) are one design by Ek Type,
 * so English, Hindi and Gujarati text all look alike. They are bundled with the app.
 */
@Composable
fun AppFontFamily(): FontFamily = if (Locale.current.language == "gu") {
    FontFamily(
        Font(Res.font.mukta_vaani_400, weight = FontWeight.Normal),
        Font(Res.font.mukta_vaani_500, weight = FontWeight.Medium),
        Font(Res.font.mukta_vaani_700, weight = FontWeight.Bold),
    )
} else {
    FontFamily(
        Font(Res.font.mukta_400, weight = FontWeight.Normal),
        Font(Res.font.mukta_500, weight = FontWeight.Medium),
        Font(Res.font.mukta_700, weight = FontWeight.Bold),
    )
}

@Composable
fun AppTypography() = Typography().run {
    val fontFamily = AppFontFamily()
    copy(
        displayLarge = displayLarge.copy(fontFamily = fontFamily),
        displayMedium = displayMedium.copy(fontFamily = fontFamily),
        displaySmall = displaySmall.copy(fontFamily = fontFamily),
        headlineLarge = headlineLarge.copy(fontFamily = fontFamily),
        headlineMedium = headlineMedium.copy(fontFamily = fontFamily),
        headlineSmall = headlineSmall.copy(fontFamily = fontFamily),
        titleLarge = titleLarge.copy(fontFamily = fontFamily),
        titleMedium = titleMedium.copy(fontFamily = fontFamily),
        titleSmall = titleSmall.copy(fontFamily = fontFamily),
        bodyLarge = bodyLarge.copy(fontFamily = fontFamily),
        bodyMedium = bodyMedium.copy(fontFamily = fontFamily),
        bodySmall = bodySmall.copy(fontFamily = fontFamily),
        labelLarge = labelLarge.copy(fontFamily = fontFamily),
        labelMedium = labelMedium.copy(fontFamily = fontFamily),
        labelSmall = labelSmall.copy(fontFamily = fontFamily)
    )
}
