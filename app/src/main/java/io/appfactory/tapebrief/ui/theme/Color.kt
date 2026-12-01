package io.appfactory.tapebrief.ui.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Analog Tape & Precision Studio palette tokens (docs/DESIGN_IDENTITY.md)
val ObsidianBg = Color(0xFF0B0C0F)
val CharcoalSurface = Color(0xFF111317)
val BrushedSlate = Color(0xFF181B20)
val RaisedSlate = Color(0xFF20242A)
val HighSlate = Color(0xFF282D35)
val DarkOutline = Color(0xFF3A3F47)
val DarkOutlineSubtle = Color(0xFF272B32)
val BurntVermilion = Color(0xFFE84A27)
val VermilionContainerDark = Color(0xFF3D1710)
val VermilionOnContainerDark = Color(0xFFFFDAD2)
val TapeOxideBrass = Color(0xFFD9B26F)
val BrassContainerDark = Color(0xFF322714)
val BrassOnContainerDark = Color(0xFFF5DCB0)
val PhosphorTeal = Color(0xFF7FB7A6)
val TealContainerDark = Color(0xFF19302A)
val TealOnContainerDark = Color(0xFFBCE8DA)
val WarmIvoryInk = Color(0xFFE9E6E0)
val MutedStudioAsh = Color(0xFFA7A39B)
val StudioErrorDark = Color(0xFFFF6B5E)

val BonePaperBg = Color(0xFFF3F0EA)
val DaylightSurface = Color(0xFFFBF9F5)
val DaylightContainer = Color(0xFFECE8E0)
val DaylightHigh = Color(0xFFE3DED4)
val DaylightHighest = Color(0xFFDAD4C8)
val LightOutline = Color(0xFFB8B2A6)
val LightOutlineSubtle = Color(0xFFD5CFC4)
val DaylightVermilion = Color(0xFFC23A1A)
val VermilionContainerLight = Color(0xFFFADBD3)
val VermilionOnContainerLight = Color(0xFF410E04)
val DaylightBrass = Color(0xFF8A6A2E)
val BrassContainerLight = Color(0xFFF3E4C6)
val BrassOnContainerLight = Color(0xFF2D2007)
val DaylightTeal = Color(0xFF2F6F5F)
val TealContainerLight = Color(0xFFD1EAE2)
val TealOnContainerLight = Color(0xFF0C2620)
val GraphiteInk = Color(0xFF1B1D21)
val WarmSlateMuted = Color(0xFF4A4740)
val StudioErrorLight = Color(0xFFB3261E)

val TapeBriefDarkColors =
    darkColorScheme(
        primary = TapeOxideBrass,
        onPrimary = Color(0xFF1E170B),
        primaryContainer = BrassContainerDark,
        onPrimaryContainer = BrassOnContainerDark,
        secondary = PhosphorTeal,
        onSecondary = Color(0xFF0A201A),
        secondaryContainer = TealContainerDark,
        onSecondaryContainer = TealOnContainerDark,
        tertiary = TapeOxideBrass,
        onTertiary = Color(0xFF1E170B),
        tertiaryContainer = BrassContainerDark,
        onTertiaryContainer = BrassOnContainerDark,
        background = ObsidianBg,
        onBackground = WarmIvoryInk,
        surface = CharcoalSurface,
        onSurface = WarmIvoryInk,
        surfaceVariant = BrushedSlate,
        onSurfaceVariant = MutedStudioAsh,
        surfaceContainerLowest = Color(0xFF08090C),
        surfaceContainerLow = Color(0xFF0F1115),
        surfaceContainer = BrushedSlate,
        surfaceContainerHigh = RaisedSlate,
        surfaceContainerHighest = HighSlate,
        outline = DarkOutline,
        outlineVariant = DarkOutlineSubtle,
        error = StudioErrorDark,
        onError = Color(0xFF2B0705),
    )

val TapeBriefLightColors =
    lightColorScheme(
        primary = DaylightTeal,
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = TealContainerLight,
        onPrimaryContainer = TealOnContainerLight,
        secondary = DaylightBrass,
        onSecondary = Color(0xFFFFFFFF),
        secondaryContainer = BrassContainerLight,
        onSecondaryContainer = BrassOnContainerLight,
        tertiary = DaylightBrass,
        onTertiary = Color(0xFFFFFFFF),
        tertiaryContainer = BrassContainerLight,
        onTertiaryContainer = BrassOnContainerLight,
        background = BonePaperBg,
        onBackground = GraphiteInk,
        surface = DaylightSurface,
        onSurface = GraphiteInk,
        surfaceVariant = DaylightContainer,
        onSurfaceVariant = WarmSlateMuted,
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF5F2EC),
        surfaceContainer = DaylightContainer,
        surfaceContainerHigh = DaylightHigh,
        surfaceContainerHighest = DaylightHighest,
        outline = LightOutline,
        outlineVariant = LightOutlineSubtle,
        error = StudioErrorLight,
        onError = Color(0xFFFFFFFF),
    )

@Immutable
data class StudioPaletteExtras(
    val recLamp: Color,
    val recContent: Color,
    val brassDetent: Color,
    val brassBorder: Color,
    val playheadNeedle: Color,
    val vuTick: Color,
    val waveformBar: Color,
    val waveformActive: Color,
    val silenceMask: Color,
)

val DarkStudioExtras =
    StudioPaletteExtras(
        recLamp = BurntVermilion,
        recContent = Color(0xFF0B0C0F),
        brassDetent = TapeOxideBrass,
        brassBorder = TapeOxideBrass.copy(alpha = 0.40f),
        playheadNeedle = PhosphorTeal,
        vuTick = DarkOutline,
        waveformBar = WarmIvoryInk.copy(alpha = 0.28f),
        waveformActive = WarmIvoryInk.copy(alpha = 0.85f),
        silenceMask = DarkOutline.copy(alpha = 0.24f),
    )

val LightStudioExtras =
    StudioPaletteExtras(
        recLamp = DaylightVermilion,
        recContent = Color(0xFFFFFFFF),
        brassDetent = DaylightBrass,
        brassBorder = DaylightBrass.copy(alpha = 0.40f),
        playheadNeedle = DaylightTeal,
        vuTick = LightOutline,
        waveformBar = GraphiteInk.copy(alpha = 0.25f),
        waveformActive = GraphiteInk.copy(alpha = 0.82f),
        silenceMask = LightOutline.copy(alpha = 0.26f),
    )

val LocalStudioExtras = staticCompositionLocalOf { DarkStudioExtras }
