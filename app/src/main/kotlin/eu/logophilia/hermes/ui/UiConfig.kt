package eu.logophilia.hermes.ui

/**
 * Hand-tunable UI knobs — the single place to adjust the few numbers that
 * shape the screens. Edit a value, then reinstall: `./gradlew installDebug`.
 *
 * Like the indicator colors in `ui/theme/IndicatorColors.kt`, this is the
 * counterpart to §2's "no settings screens": nothing is stored in preferences
 * and nothing is offered to the user in the app — the values are compiled in.
 */
object UiConfig {

    /**
     * How many Home "Recently retrieved" rows to show (§8): top-level items
     * only, newest first. Five fits cleanly in both portrait and the
     * three-column landscape layout; raise or lower it here to taste.
     */
    const val HOME_RECENT_LIMIT = 5
}
