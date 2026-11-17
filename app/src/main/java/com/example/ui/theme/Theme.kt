package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.dp

private val BrandDarkColorScheme = darkColorScheme(
    primary = BrandCyan,
    onPrimary = BrandBlack,
    primaryContainer = BrandCyanDarker,
    onPrimaryContainer = BrandCyanSoft,
    secondary = BrandSilverGrey,
    onSecondary = BrandBlack,
    secondaryContainer = BrandCharcoal,
    onSecondaryContainer = BrandWhite,
    tertiary = BrandWhite,
    onTertiary = BrandBlack,
    background = BrandBlack,
    onBackground = BrandWhite,
    surface = BrandObsidian,
    onSurface = BrandWhite,
    surfaceVariant = BrandCharcoal,
    onSurfaceVariant = BrandSilverGrey,
    surfaceContainerLowest = BrandBlack,
    surfaceContainerLow = BrandObsidian,
    surfaceContainer = BrandCharcoal,
    surfaceContainerHigh = BrandSteelGrey,
    outline = BrandSteelGrey,
    outlineVariant = BrandSlateGrey,
    error = BrandErrorDark,
    onError = BrandBlack
)

private val BrandLightColorScheme = lightColorScheme(
    primary = BrandCyanDeep,
    onPrimary = BrandWhite,
    primaryContainer = BrandCyanContainerLight,
    onPrimaryContainer = BrandCyanOnContainerLight,
    secondary = BrandSlateGrey,
    onSecondary = BrandWhite,
    secondaryContainer = BrandCoolGreyLight,
    onSecondaryContainer = BrandBlack,
    tertiary = BrandBlack,
    onTertiary = BrandWhite,
    background = BrandOffWhite,
    onBackground = BrandBlack,
    surface = BrandWhite,
    onSurface = BrandBlack,
    surfaceVariant = BrandCoolGreyLight,
    onSurfaceVariant = BrandSlateGrey,
    surfaceContainerLowest = BrandWhite,
    surfaceContainerLow = BrandOffWhite,
    surfaceContainer = BrandCoolGreyLight,
    surfaceContainerHigh = BrandBorderLight,
    outline = BrandBorderLight,
    outlineVariant = BrandSilverGrey,
    error = BrandErrorLight,
    onError = BrandWhite
)

val BrandIdShapes = Shapes(
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(14.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

@Composable
fun BrandIdTheme(
    darkTheme: Boolean = true,
    content: @Composable () -> Unit
) {
    val colorScheme = if (darkTheme) BrandDarkColorScheme else BrandLightColorScheme

    MaterialTheme(
        colorScheme = colorScheme,
        typography = BrandIdTypography,
        shapes = BrandIdShapes,
        content = content
    )
}
