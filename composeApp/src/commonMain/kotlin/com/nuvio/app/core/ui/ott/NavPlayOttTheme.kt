package com.nuvio.app.core.ui.ott

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.serialization.KSerializer
import kotlinx.serialization.Serializable
import kotlinx.serialization.descriptors.PrimitiveKind
import kotlinx.serialization.descriptors.PrimitiveSerialDescriptor
import kotlinx.serialization.descriptors.SerialDescriptor
import kotlinx.serialization.encoding.Decoder
import kotlinx.serialization.encoding.Encoder

/**
 * Unified NavPlay OTT palette — JioHotstar-inspired deep dark navy-black aesthetic
 * with authentic NavPlay electric sapphire / periwinkle-violet / cyan branding.
 */
object NavPlayOttColors {
    val Background = Color(0xFF09090B)
    val BackgroundSecondary = Color(0xFF111113)
    val NavBarBackground = Color(0xFF111113)
    val Card = Color(0xFF18181B)
    val Elevated = Color(0xFF27272A)
    val Divider = Color(0xFF27272A)
    val BorderSubtle = Color(0x14FFFFFF) // ~8% white
    val BorderStrong = Color(0x28FFFFFF) // ~16% white
    val ChipInactiveBg = Color(0xFF18181B)
    val ChipActiveBg = Color(0xFF27272A)
    val ChipActiveBorder = Color(0xCCFFFFFF)

    val TextPrimary = Color(0xFFFAFAFA)
    val TextSecondary = Color(0xFFA1A1AA)
    val TextMuted = Color(0xFF71717A)

    // CinemaOS Blackish Zinc Accents
    val BrandBlue = Color(0xFFFAFAFA)
    val BrandCyan = Color(0xFFE4E4E7)
    val BrandViolet = Color(0xFFD4D4D8)
    val BrandIndigo = Color(0xFFA1A1AA)
    val CosmicTop = Color(0xFF18181B)

    // Semantic Status Colors
    val LiveRed = Color(0xFFE5283B)
    val Success = Color(0xFF22C55E)
    val Warning = Color(0xFFF59E0B)
    val Destructive = Color(0xFFEF4444)

    val AccentGradient: Brush
        get() = Brush.horizontalGradient(listOf(BrandBlue, BrandViolet))

    val BrandGlowGradient: Brush
        get() = Brush.horizontalGradient(listOf(BrandCyan, BrandBlue, BrandViolet))

    val CosmicHeaderWash: Brush
        get() = Brush.verticalGradient(
            colorStops = arrayOf(
                0.0f to Color(0xFF18181B),
                0.35f to Color(0xFF111113),
                0.78f to Background,
                1.0f to Background,
            ),
        )
}

object NavPlayOttDimens {
    val ScreenHorizontal = 16.dp
    val SectionGap = 24.dp
    val CarouselItemGap = 8.dp
    val PosterCornerRadius = 10.dp
    val LandscapeCornerRadius = 10.dp
    val HeroCornerRadius = 22.dp
    val CardCornerRadius = 14.dp
    val InputCornerRadius = 12.dp
    val ChipCornerRadius = 8.dp
    val SheetCornerRadius = 24.dp
    val DialogCornerRadius = 20.dp
    val ButtonHeight = 48.dp
    val CompactButtonHeight = 40.dp
    val NavBarHeight = 64.dp
    val SettingsRowMinHeight = 68.dp
}

@Serializable(with = NavPlayOttExperienceSerializer::class)
enum class NavPlayOttExperience(
    val id: String,
    val displayName: String,
    val description: String,
    val tagline: String,
) {
    NAVPLAY(
        id = "navplay",
        displayName = "NavPlay OTT",
        description = "Cinematic deep-black OTT interface tailored for NavPlay.",
        tagline = "Obsidian Navy • Electric Sapphire & Indigo",
    ),
}

internal object NavPlayOttExperienceSerializer : KSerializer<NavPlayOttExperience> {
    override val descriptor: SerialDescriptor =
        PrimitiveSerialDescriptor("NavPlayOttExperience", PrimitiveKind.STRING)

    override fun serialize(encoder: Encoder, value: NavPlayOttExperience) {
        encoder.encodeString(value.name)
    }

    override fun deserialize(decoder: Decoder): NavPlayOttExperience {
        runCatching { decoder.decodeString() }
        return NavPlayOttExperience.NAVPLAY
    }
}

@Immutable
data class OttThemeTokens(
    val experience: NavPlayOttExperience,
    val background: Color,
    val surfaceElevated: Color,
    val surfaceCard: Color,
    val surfaceNav: Color,
    val accent: Color,
    val accentSecondary: Color,
    val onAccent: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val borderSubtle: Color,
    val focusRing: Color,
    val heroGradientBottom: Color,
    val cardCornerRadius: Dp,
    val buttonCornerRadius: Dp,
    val showTopCategoryBar: Boolean,
    val preferLandscapeFeatured: Boolean,
    val playerOverlayTint: Color,
    val playerScrubberColor: Color,
) {
    companion object {
        val NavPlay = OttThemeTokens(
            experience = NavPlayOttExperience.NAVPLAY,
            background = NavPlayOttColors.Background,
            surfaceElevated = NavPlayOttColors.Elevated,
            surfaceCard = NavPlayOttColors.Card,
            surfaceNav = NavPlayOttColors.NavBarBackground,
            accent = NavPlayOttColors.BrandBlue,
            accentSecondary = NavPlayOttColors.BrandCyan,
            onAccent = Color(0xFF09090B),
            textPrimary = NavPlayOttColors.TextPrimary,
            textSecondary = NavPlayOttColors.TextSecondary,
            textMuted = NavPlayOttColors.TextMuted,
            borderSubtle = NavPlayOttColors.BorderSubtle,
            focusRing = NavPlayOttColors.BrandCyan,
            heroGradientBottom = NavPlayOttColors.Background,
            cardCornerRadius = NavPlayOttDimens.PosterCornerRadius,
            buttonCornerRadius = 12.dp,
            showTopCategoryBar = true,
            preferLandscapeFeatured = false,
            playerOverlayTint = Color(0xFF09090B).copy(alpha = 0.80f),
            playerScrubberColor = NavPlayOttColors.BrandBlue,
        )

        fun forExperience(experience: NavPlayOttExperience): OttThemeTokens = NavPlay
    }
}

val LocalOttExperience = staticCompositionLocalOf { NavPlayOttExperience.NAVPLAY }
val LocalOttThemeTokens = staticCompositionLocalOf { OttThemeTokens.NavPlay }
