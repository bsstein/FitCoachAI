package kz.zkatu.fitcoachai.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

private val DarkColorScheme = darkColorScheme(
    primary = FitBlueLight,
    secondary = FitGreen,
    tertiary = FitOrange
)

private val LightColorScheme = lightColorScheme(
    primary = FitBlue,
    secondary = FitGreen,
    tertiary = FitOrange,
    surface = CardBackground,
    background = CardBackground
)

@Composable
fun FitCoachAITheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
