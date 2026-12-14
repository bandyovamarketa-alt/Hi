package com.example.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp

private val DarkColorScheme = darkColorScheme(
    primary = CopperLight,
    onPrimary = OnCopperDark,
    primaryContainer = CopperContainer,
    onPrimaryContainer = OnCopperContainer,
    secondary = MintSage,
    onSecondary = OnMintDark,
    secondaryContainer = MintContainer,
    onSecondaryContainer = OnMintContainer,
    tertiary = OchreContainer,
    onTertiary = OnOchreContainer,
    background = ObsidianBg,
    onBackground = CreamInk,
    surface = ObsidianBg,
    onSurface = CreamInk,
    surfaceVariant = ObsidianSurface,
    onSurfaceVariant = MutedStone,
    surfaceContainerLow = ObsidianSurfaceLow,
    surfaceContainer = ObsidianSurface,
    surfaceContainerHigh = ObsidianSurfaceHigh,
    outline = DarkOutline
)

private val LightColorScheme = lightColorScheme(
    primary = Terracotta,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainer,
    onPrimaryContainer = OnTerracottaContainer,
    secondary = ForestSage,
    onSecondary = Color.White,
    secondaryContainer = ForestSageContainer,
    onSecondaryContainer = OnForestSageContainer,
    tertiary = OchreAccent,
    onTertiary = Color.White,
    tertiaryContainer = OchreContainer,
    onTertiaryContainer = OnOchreContainer,
    background = WarmIvory,
    onBackground = CharcoalInk,
    surface = WarmIvory,
    onSurface = CharcoalInk,
    surfaceVariant = WarmSand,
    onSurfaceVariant = WarmSlate,
    surfaceContainerLow = WarmPaper,
    surfaceContainer = WarmSand,
    surfaceContainerHigh = WarmSandDeep,
    outline = WarmOutline
)

private val KlubikShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(18.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun KlubikTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = false,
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
        shapes = KlubikShapes,
        content = content
    )
}
