package eu.logophilia.hermes.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * Fixed brand palettes (SPECIFICATION.md §8 Visual identity). Light mode is
 * based on the Embers app: Pearled Ivory background, warm surface ladder,
 * and the company brand colors mapped to Material 3 roles. Dark mode is the
 * brand dark scheme: jet-black background, Pearled Ivory ink, Pantone
 * Anthracite raised surfaces, and Rich Gold highlights.
 */
val PearledIvory = Color(0xFFF0E4D2)
val Ink = Color(0xFF1C1B1F)
val BrightCobalt = Color(0xFF416392)
val RichGold = Color(0xFFC8B273)
val Anthracite = Color(0xFF28282D) // Pantone Anthracite approximation
val Copper = Color(0xFFC47E5A)

val LightPrimary = Color(0xFF6F43A8)
val LightPrimaryContainer = Color(0xFFE9DDFF)
val LightOnPrimaryContainer = Color(0xFF2A0A4A)
val LightSecondary = BrightCobalt
val LightSecondaryContainer = Color(0xFFD7E3F7)
val LightOnSecondaryContainer = Color(0xFF0B2440)
val LightTertiary = Color(0xFF7A4A2E)
val LightTertiaryContainer = Color(0xFFF6D9C8)
val LightOnTertiaryContainer = Color(0xFF2E1406)
val LightError = Color(0xFFA81F5E)
val LightSurface = Color(0xFFFAF4EA)
val LightSurfaceVariant = Color(0xFFE7DCCB)
// Deliberately dimmer than Embers' #FFFDF8: Hermes uses surfaceContainerLowest
// as the Vault's alternating row shade, which read too strong against Pearled
// Ivory (kept halfway to the background so stripes stay easy to follow).
val LightSurfaceContainerLowest = Color(0xFFF8F0E5)
val LightSurfaceContainerLow = Color(0xFFF6EFE4)
val LightSurfaceContainer = Color(0xFFF3EBDE)
val LightSurfaceContainerHigh = Color(0xFFEFE6D7)
val LightSurfaceContainerHighest = Color(0xFFECE2D1)
val LightOnSurfaceVariant = Color(0xFF5F5A53)
val LightOutline = Color(0xFF8A8075)
val LightOutlineVariant = Color(0xFFD6C8B4)

// Dark scheme roles (user-chosen): the Vault's alternating rows use
// surfaceContainerLowest = Anthracite, and its highlight row uses
// primaryContainer = Rich Gold with black ink.
val DarkBackground = Color(0xFF000000)
val DarkSurface = Color(0xFF111114)
val DarkSurfaceVariant = Anthracite
val DarkOnSurfaceVariant = Color(0xFFD8CBB8) // close to Pearled Ivory, slightly muted
val DarkSurfaceContainerLowest = Anthracite
val DarkSurfaceContainerLow = Color(0xFF0C0C0E)
val DarkSurfaceContainer = Color(0xFF111114)
val DarkSurfaceContainerHigh = Color(0xFF1C1C20)
val DarkSurfaceContainerHighest = Anthracite
val DarkPrimary = RichGold
val DarkPrimaryContainer = RichGold
val DarkSecondary = PearledIvory
val DarkSecondaryContainer = Anthracite
val DarkTertiary = Copper
val DarkTertiaryContainer = Color(0xFF3A2A1C)
val DarkError = Color(0xFFFFB1CE)
val DarkOnError = Color(0xFF4A0025)
val DarkErrorContainer = Color(0xFF5A0F2C)
val DarkOnErrorContainer = Color(0xFFFFD9E3)
val DarkOutline = Color(0xFF8A8075)
val DarkOutlineVariant = Color(0xFF4A4640)
