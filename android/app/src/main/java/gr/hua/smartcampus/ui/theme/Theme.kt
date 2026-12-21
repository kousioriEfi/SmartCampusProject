package gr.hua.smartcampus.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val AppColors = lightColorScheme(
    primary = Blue,
    onPrimary = Color.White,
    primaryContainer = BlueLight,
    onPrimaryContainer = BlueDark,
    secondaryContainer = BlueLight,
    background = AppBackground,
    onBackground = TextDark,
    surface = AppBackground,
    onSurface = TextDark,
    onSurfaceVariant = TextGrey,
    surfaceContainer = Color.White,
    surfaceContainerHighest = Color.White
)

@Composable
fun SmartCampusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AppColors,
        typography = Typography,
        content = content
    )
}