package com.epn.miapp.ui.theme

import android.app.Activity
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

private val DarkColorScheme = darkColorScheme(
    primary = LightBlue,
    secondary = AmberAccent,
    tertiary = TealAccent,
    background = DeepNavyDark,
    surface = DarkNavy,
    surfaceVariant = MediumBlue,
    onPrimary = PremiumWhite,
    onSecondary = PremiumBlack,
    onTertiary = PremiumWhite,
    onBackground = Color.White,
    onSurface = Color.White,
    onSurfaceVariant = PaleBlue,
    outline = PaleBlue.copy(alpha = 0.3f)
)

private val LightColorScheme = lightColorScheme(
    primary = PrimaryBlue,
    onPrimary = PremiumWhite,
    primaryContainer = SoftBlueBg,
    onPrimaryContainer = DeepNavy,
    secondary = AmberAccent,
    onSecondary = PremiumWhite,
    secondaryContainer = AmberLight,
    onSecondaryContainer = PremiumBlack,
    tertiary = TealAccent,
    onTertiary = PremiumWhite,
    tertiaryContainer = TealLight,
    onTertiaryContainer = PremiumBlack,
    background = GrayBg,
    onBackground = PremiumBlack,
    surface = PremiumWhite,
    onSurface = PremiumBlack,
    surfaceVariant = GrayBg,
    onSurfaceVariant = GrayTextSecondary,
    outline = GrayCardBorder,
    outlineVariant = Color(0xFFF0F0F0)
)

@Composable
fun MiAppTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content
    )
}
