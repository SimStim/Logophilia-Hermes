package eu.logophilia.hermes.ui.theme

import androidx.compose.ui.graphics.Color

/**
 * The fixed colors of the status indicators (SPECIFICATION.md §8 Status
 * indicators) — the one place to tune their exact appearance. Edit a hex
 * value, then reinstall: `./gradlew installWebsiteDebug`.
 *
 * - [IndicatorGreen] — the synchronization symbol while content flows and
 *   after a successful attempt, and the Wi-Fi symbol when the server is
 *   reachable.
 * - [IndicatorAmber] — the Wi-Fi symbol when the greeting did not answer
 *   successfully on an unmetered network.
 * - [IndicatorBlue] — bright cobalt: the synchronization symbol while the
 *   manifest request waits for the server ("Contacting server…"), and the
 *   Vault row of an item whose retrieval was requested but not yet
 *   downloaded (§14). One cobalt for both "pending" states.
 *
 * The one-time reveal marker (§8) is deliberately not listed here: it uses
 * the theme's `primaryContainer` / `onPrimaryContainer` roles, so its
 * contrast follows the light/dark color scheme.
 *
 * The failure red and the neutral placeholder are deliberately not fixed
 * here: they use MaterialTheme.colorScheme.error and .outline so they always
 * contrast with the surrounding light/dark theme. Every other color in the
 * app (backgrounds, text, chips, surfaces) follows the fixed light and dark
 * brand palettes in `HermesTheme`.
 */
val IndicatorGreen = Color(0xFF36482e)
val IndicatorAmber = Color(0xFFc8b273)
val IndicatorBlue = Color(0xFF416392)
