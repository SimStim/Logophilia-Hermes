package eu.logophilia.hermes.ui

/**
 * Hand-tunable UI knobs — the single place to adjust the few numbers that
 * shape the screens. Edit a value, then reinstall: `./gradlew installWebsiteDebug`.
 *
 * Like the indicator colors in `ui/theme/IndicatorColors.kt`, this is the
 * compile-time counterpart to Settings: unlike the theme choice, these values
 * are not stored in preferences and nothing is offered to the user in the app.
 */
object UiConfig {

    /**
     * How many Home "Recently retrieved" rows to show (§8): top-level items
     * only, newest first. Five fits cleanly in both portrait and the
     * three-column landscape layout; raise or lower it here to taste.
     */
    const val HOME_RECENT_LIMIT = 5
}
