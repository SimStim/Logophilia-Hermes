package eu.logophilia.hermes.ui

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import eu.logophilia.hermes.BuildConfig
import eu.logophilia.hermes.R
import eu.logophilia.hermes.api.GreetingResult
import eu.logophilia.hermes.sync.Category
import eu.logophilia.hermes.sync.ContentLayout
import eu.logophilia.hermes.sync.SyncCoordinator
import eu.logophilia.hermes.sync.SyncOutcome
import eu.logophilia.hermes.sync.SyncPhase
import eu.logophilia.hermes.sync.SyncProgress
import eu.logophilia.hermes.sync.SyncResult
import eu.logophilia.hermes.sync.SyncStatus
import eu.logophilia.hermes.sync.WifiIndicator
import eu.logophilia.hermes.ui.theme.IndicatorAmber
import eu.logophilia.hermes.ui.theme.IndicatorBlue
import eu.logophilia.hermes.ui.theme.IndicatorGreen
import eu.logophilia.hermes.ui.theme.LocalHermesDarkTheme
import eu.logophilia.hermes.ui.theme.ThemeMode
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import java.io.File
import java.text.DateFormat
import java.util.Date
import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class Section(val labelRes: Int, val iconRes: Int) {
    Home(R.string.tab_home, R.drawable.ic_tab_home),
    Library(R.string.tab_library, R.drawable.ic_tab_library),
    Sync(R.string.tab_sync, R.drawable.ic_tab_sync),
    Settings(R.string.tab_settings, R.drawable.ic_tab_settings),
}

private fun Category.pluralLabelRes(): Int = when (this) {
    Category.Books -> R.plurals.category_books
    Category.Music -> R.plurals.category_music
    Category.Documents -> R.plurals.category_documents
    Category.Other -> R.plurals.category_other
}

/**
 * The four category chips in the Vault (§8).
 *
 * The label reads one step down the Material 3 label scale — labelMedium
 * (12 sp) instead of the component default labelLarge (14 sp). On real
 * screens the wider Comfortaa at 14 sp pushed "Other" onto its own line;
 * the weight, tracking and family stay at the theme's label role.
 */
@Composable
private fun CategoryChip(
    category: Category,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        label = {
            Text(
                quantityLabel(category.pluralLabelRes(), count),
                style = MaterialTheme.typography.labelMedium,
            )
        },
    )
}

/**
 * Application shell with the four destinations from SPECIFICATION.md §8
 * (Home, Library, Sync, Settings — the former About tab became the info
 * popup). All state flows from the [SyncCoordinator]; the filesystem is only
 * read off the main thread. The theme choice is owned by [ThemeStore] and
 * passed in by MainActivity.
 */
@Composable
fun HermesApp(
    coordinator: SyncCoordinator,
    contentLayout: ContentLayout,
    showAboutPopupOnStart: Boolean = false,
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    onThemeModeChange: (ThemeMode) -> Unit = {},
    autoSyncOnStart: Boolean = true,
    onAutoSyncOnStartChange: (Boolean) -> Unit = {},
) {
    var current by rememberSaveable { mutableStateOf(Section.Home) }
    var libraryCategory by rememberSaveable { mutableStateOf(Category.Books.name) }
    // §8: the folder currently browsed inside the Library — hoisted here so
    // Home and the Vault's own folder taps share one browse level.
    var libraryBrowse by remember { mutableStateOf<LibraryItem.FolderItem?>(null) }
    // §8: the Home recent tapped last, revealed and marked in the Vault until
    // the user navigates away. `rememberSaveable`: a rotation recreates the
    // activity, and the marker should survive that untouched (the reveal
    // re-scroll then brings the marked row back into view). Still one-time
    // in the spec's sense — every navigation away below clears it — and a
    // process death only restores it alongside the rest of the saved state.
    var revealedItem by rememberSaveable { mutableStateOf<String?>(null) }
    // §8: a storage-state change repaints the row (grey off / cobalt pending),
    // so the one-time reveal marker on that same row must go — otherwise its
    // container background and ink keep masking the new colors. Only called
    // on confirmation: cancelling a dialog must change nothing.
    fun dropRevealFor(item: LibraryItem) {
        if (revealedItem == item.name) revealedItem = null
    }
    val status by coordinator.status.collectAsState()
    val wifi by coordinator.wifi.collectAsState()
    val wifiDetail by coordinator.wifiDetail.collectAsState()

    // Home's vault read-out (0.0.6 housekeeping): seeded with zeros so the
    // first frame already paints the complete counts list — no placeholder
    // flashes before the first analysis, and an empty vault keeps showing
    // the zeros list. Hoisted to the shell so returning to Home shows the
    // last known values at once; every status change — including each
    // per-file phase signal (§5) — re-reads, so recently added fills live
    // while a synchronization runs.
    val homeData by produceState(HomeData.ZERO, contentLayout, status) {
        value = withContext(Dispatchers.IO) {
            val counts = LibraryContent.counts(contentLayout)
            HomeData(
                counts.books,
                counts.albums,
                counts.documents,
                counts.other,
                LibraryContent.recent(contentLayout),
            )
        }
    }

    var showWifiPopup by remember { mutableStateOf(false) }
    var showSyncPopup by remember { mutableStateOf(false) }
    // §8: pressing back on Home offers to close the app instead of leaving
    // without a word. rememberSaveable so the dialog survives a rotation.
    var showExitPopup by rememberSaveable { mutableStateOf(false) }
    // §8: the About popup — opens by tapping the logophilia logo on Home,
    // and is seeded by the application's cold-start check so a new version
    // (or a first install) shows it automatically, once. rememberSaveable:
    // the popup survives a rotation while it is open.
    var showAboutPopup by rememberSaveable { mutableStateOf(showAboutPopupOnStart) }
    // §14: the item awaiting the Remove confirmation, and a counter that
    // makes the Library re-read after a flag flip or a deletion.
    var pendingRemove by remember { mutableStateOf<LibraryItem?>(null) }
    var refreshToken by remember { mutableLongStateOf(0L) }
    val context = LocalContext.current
    val opener = remember { FileOpener(context) }
    val scope = rememberCoroutineScope()
    var pendingMissing by remember { mutableStateOf<MissingOpen?>(null) }
    // §13: the item whose download glyph was tapped, held while the system
    // folder picker is on screen; the chosen tree drives the copy.
    var pendingExport by remember { mutableStateOf<LibraryItem?>(null) }
    var exportState by remember { mutableStateOf<ExportState?>(null) }
    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocumentTree(),
    ) { uri ->
        val item = pendingExport
        pendingExport = null
        if (item != null && uri != null) {
            exportState = ExportState.Running(done = 0, total = 0, current = "")
            scope.launch {
                val outcome = withContext(Dispatchers.IO) {
                    // The plan is a vault walk, so it happens off the main
                    // thread like every other vault read.
                    val plan = Exporter.plan(item)
                    exportState = ExportState.Running(
                        done = 0,
                        total = plan.size,
                        current = plan.firstOrNull()?.source?.name ?: "",
                    )
                    Exporter.execute(
                        context = context,
                        treeUri = uri,
                        plan = plan,
                    ) { progress ->
                        exportState = ExportState.Running(
                            done = progress.done,
                            total = progress.total,
                            current = progress.current,
                        )
                    }
                }
                exportState = when (outcome) {
                    is Exporter.Outcome.Success ->
                        ExportState.Done(outcome.copied, outcome.alreadyThere)
                    is Exporter.Outcome.Failure -> ExportState.Failed(outcome.message)
                }
            }
        }
    }

    fun open(file: File) {
        scope.launch {
            val outcome = withContext(Dispatchers.IO) { opener.open(file) }
            val missing = outcome as? OpenOutcome.MissingHandler
            if (missing != null) pendingMissing = MissingOpen(file, missing)
        }
    }

    // §8: navigation follows the standard Android back gesture/button.
    // Inside the Vault it first pops one browsed folder level; anywhere else
    // outside Home it returns to Home; on Home it asks before closing.
    BackHandler {
        val browsing = libraryBrowse
        when {
            showExitPopup -> showExitPopup = false
            current == Section.Library && browsing != null -> {
                revealedItem = null // going up a level is navigating away
                libraryBrowse = LibraryContent.parent(
                    browsing,
                    contentLayout,
                    Category.valueOf(libraryCategory),
                )
            }
            current != Section.Home -> {
                revealedItem = null // leaving the Vault is navigating away
                current = Section.Home
            }
            else -> showExitPopup = true
        }
    }

    Scaffold(
        bottomBar = {
            NavigationBar {
                Section.entries.forEach { section ->
                    NavigationBarItem(
                        selected = current == section,
                        onClick = {
                            // §8: leaving the Vault is navigating away — the
                            // one-time reveal marker must not greet us on
                            // return; tap the Home recent again to redo it.
                            if (current != section) revealedItem = null
                            current = section
                        },
                        icon = {
                            // §8: the bottom navigation's Sync icon plays the
                            // rotation animation while a synchronization runs.
                            // When the last attempt failed it turns the same
                            // failure red as the Sync page — a pointer to the
                            // detail popup — and stays neutral otherwise
                            // (success is never green here).
                            val rotation = rememberSyncRotation(
                                animate = section == Section.Sync && status.running,
                            )
                            val failed = section == Section.Sync &&
                                !status.running &&
                                status.lastOutcome is SyncOutcome.Failure
                            Icon(
                                painterResource(section.iconRes),
                                contentDescription = stringResource(section.labelRes),
                                tint = if (failed) {
                                    MaterialTheme.colorScheme.error
                                } else {
                                    LocalContentColor.current
                                },
                                modifier = Modifier.rotate(rotation),
                            )
                        },
                        label = { Text(stringResource(section.labelRes)) },
                    )
                }
            }
        },
    ) { innerPadding ->
        val category = Category.valueOf(libraryCategory)
        // Every category selection lands at the category's top level (§8) —
        // the chips, the Home quick access, and Home's recently added all
        // route through this.
        val selectCategory: (Category) -> Unit = { selected ->
            revealedItem = null // another category = navigated away
            libraryBrowse = null
            libraryCategory = selected.name
        }
        when (current) {
            Section.Home -> HomeScreen(
                home = homeData,
                wifi = wifi,
                onWifiTap = { showWifiPopup = true },
                onAboutTap = { showAboutPopup = true },
                onOpenCategory = { chosen ->
                    selectCategory(chosen)
                    current = Section.Library
                },
                onOpenRecent = { category, item ->
                    // §8: every recently-added item lands at its category's
                    // top level — files and OST albums alike — and is revealed
                    // in the long list: the Vault scrolls it into view and
                    // paints that one row until we navigate away. A folder
                    // tap there still browses one level down (§8).
                    selectCategory(category) // clears browse + any old mark
                    revealedItem = item.name
                    current = Section.Library
                },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            Section.Library -> LibraryScreen(
                contentLayout = contentLayout,
                counts = homeData,
                selected = category,
                browse = libraryBrowse,
                highlightName = revealedItem,
                status = status,
                onSelect = selectCategory,
                onBrowse = {
                    revealedItem = null // going down or up a level is navigating away
                    libraryBrowse = it
                },
                onOpenFile = { file -> open(file) },
                onExport = { item ->
                    pendingExport = item
                    exportLauncher.launch(null)
                },
                onRemove = { item -> pendingRemove = item },
                onRetrieve = { item ->
                    // Flip only — the next sync redownloads, so a hasty
                    // on/off/on never starts an immediate transfer (§14).
                    dropRevealFor(item) // let the cobalt text show, not the marker
                    VaultControl.requestRetrieval(item)
                    refreshToken++ // cobalt row replaces the grey one at once
                },
                onCancelRetrieval = { item ->
                    // Flag back off while the content is still absent: the
                    // greyed tombstone returns and no download is queued.
                    dropRevealFor(item) // let the grey text show, not the marker
                    VaultControl.cancelRetrieval(item)
                    refreshToken++
                },
                refresh = refreshToken,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            Section.Sync -> SyncScreen(
                coordinator = coordinator,
                status = status,
                onSyncTap = { showSyncPopup = true },
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
            Section.Settings -> SettingsScreen(
                themeMode = themeMode,
                onThemeModeChange = onThemeModeChange,
                autoSyncOnStart = autoSyncOnStart,
                onAutoSyncOnStartChange = onAutoSyncOnStartChange,
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        }
    }

    if (showExitPopup) {
        // §8: back on Home asks before closing; No (or a tap outside / the
        // dialog's own back handling) only dismisses this modal.
        AlertDialog(
            onDismissRequest = { showExitPopup = false },
            title = { Text(stringResource(R.string.exit_title)) },
            text = {
                Text(
                    stringResource(R.string.exit_message),
                    style = MaterialTheme.typography.bodyLarge,
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    showExitPopup = false
                    context.findActivity()?.finish()
                }) {
                    Text(stringResource(R.string.exit_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showExitPopup = false }) {
                    Text(stringResource(R.string.exit_no))
                }
            },
        )
    }
    if (showWifiPopup) {
        AlertDialog(
            onDismissRequest = { showWifiPopup = false },
            title = { Text(stringResource(R.string.popup_wifi_title)) },
            text = { Text(wifiDetailText(wifi, wifiDetail)) },
            confirmButton = {
                TextButton(onClick = { showWifiPopup = false }) {
                    Text(stringResource(R.string.popup_ok))
                }
            },
        )
    }
    if (showSyncPopup) {
        // §8: a short report, not a copy of the Sync page — what the last
        // attempt did, whether the vault is complete enough to export, and
        // live progress while an attempt runs.
        AlertDialog(
            onDismissRequest = { showSyncPopup = false },
            title = { Text(stringResource(R.string.popup_sync_title)) },
            text = {
                SyncDetailContent(
                    coordinator = coordinator,
                    status = status,
                )
            },
            confirmButton = {
                TextButton(onClick = { showSyncPopup = false }) {
                    Text(stringResource(R.string.popup_ok))
                }
            },
        )
    }
    if (showAboutPopup) {
        // §8: the info popup that replaced the About tab. The same
        // AlertDialog as every other popup in the app; the Home logo's tap
        // opens it and the application's cold-start check seeds it once per
        // new version. The logophilia logo is not repeated inside, so the
        // full name titles the popup.
        AlertDialog(
            onDismissRequest = { showAboutPopup = false },
            title = { Text(stringResource(R.string.app_name)) },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(stringResource(R.string.about_version, BuildConfig.VERSION_NAME))
                    Text(stringResource(R.string.about_description))
                    Text(
                        text = stringResource(R.string.about_latest_features),
                        style = MaterialTheme.typography.titleSmall,
                    )
                    Text(stringResource(R.string.about_release_notes))
                }
            },
            confirmButton = {
                TextButton(onClick = { showAboutPopup = false }) {
                    Text(stringResource(R.string.popup_ok))
                }
            },
        )
    }
    exportState?.let { state ->
        // §13: the export popup — progress while copying (not dismissable,
        // so no half-copied state is left behind by an accidental tap), the
        // idempotent counts when finished, the failure like the sync detail.
        AlertDialog(
            onDismissRequest = {
                if (state !is ExportState.Running) exportState = null
            },
            title = { Text(stringResource(R.string.export_title)) },
            text = {
                when (state) {
                    is ExportState.Running -> Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.export_running))
                        Text(
                            stringResource(
                                R.string.export_progress,
                                state.done,
                                state.total,
                            ),
                        )
                        if (state.current.isNotEmpty()) Text(state.current)
                    }
                    is ExportState.Done -> Column(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(stringResource(R.string.export_done))
                        Text(quantityString(R.plurals.export_count_copied, state.copied))
                        Text(
                            quantityString(R.plurals.export_count_already, state.alreadyThere),
                        )
                    }
                    is ExportState.Failed ->
                        Text(stringResource(R.string.export_error, state.message))
                }
            },
            confirmButton = {
                if (state !is ExportState.Running) {
                    TextButton(onClick = { exportState = null }) {
                        Text(stringResource(R.string.popup_ok))
                    }
                }
            },
        )
    }
    pendingRemove?.let { item ->
        // §14: the one destructive-looking action — explicit OK/Cancel.
        // On OK the flag is written first, then content deleted; Cancel
        // changes nothing in the vault or the sidecar.
        AlertDialog(
            onDismissRequest = { pendingRemove = null },
            title = { Text(stringResource(R.string.library_remove_title)) },
            text = { Text(stringResource(R.string.library_remove_message)) },
            dismissButton = {
                TextButton(onClick = { pendingRemove = null }) {
                    Text(stringResource(R.string.open_cancel))
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    dropRevealFor(item) // the greyed row must not stay marked
                    VaultControl.markOff(
                        contentLayout,
                        Category.valueOf(libraryCategory),
                        item,
                    )
                    pendingRemove = null
                    refreshToken++ // the greyed row replaces the live one
                }) {
                    Text(stringResource(R.string.popup_ok))
                }
            },
        )
    }
    pendingMissing?.let { missing ->
        MissingHandlerDialog(
            missing = missing,
            onDismiss = { pendingMissing = null },
            // §7: offer to retry after installation — the intent is resolved
            // again; when it now starts, the dialog goes away.
            onRetry = { open(missing.file) },
        )
    }
}

/** A file whose open attempt found no installed application (§7). */
private data class MissingOpen(val file: File, val outcome: OpenOutcome.MissingHandler)

/**
 * The §13 export popup's states: the running copy (progress, not
 * dismissable — §13 leaves no half-copied decisions to the user), the
 * finished copy (idempotent counts), or a failure (shown like the sync
 * failure detail).
 */
private sealed interface ExportState {
    data class Running(val done: Int, val total: Int, val current: String) : ExportState
    data class Done(val copied: Int, val alreadyThere: Int) : ExportState
    data class Failed(val message: String) : ExportState
}

/**
 * §7 Missing-handler handling: a concise installation suggestion, a direct
 * Google Play link where an appropriate application exists (otherwise a Play
 * search), and a retry after installation. Tapping Install keeps the dialog
 * open on purpose so the user can come back to Retry.
 */
@Composable
private fun MissingHandlerDialog(
    missing: MissingOpen,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.open_missing_title)) },
        text = { Text(missingHandlerText(missing.outcome.suggestion)) },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.open_cancel))
            }
        },
        confirmButton = {
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = onRetry) {
                    Text(stringResource(R.string.open_retry))
                }
                TextButton(
                    onClick = {
                        val url = missing.outcome.suggestion?.playUrl
                            ?: OpenWith.searchUrlFor(missing.outcome.mimeType)
                        context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
                    },
                ) {
                    Text(installButtonText(missing.outcome.suggestion))
                }
            }
        },
    )
}

@Composable
private fun missingHandlerText(suggestion: InstallSuggestion?): String =
    if (suggestion != null) {
        stringResource(R.string.open_missing_with_suggestion, stringResource(suggestion.appNameRes))
    } else {
        stringResource(R.string.open_missing_generic)
    }

@Composable
private fun installButtonText(suggestion: InstallSuggestion?): String =
    if (suggestion != null) {
        stringResource(R.string.open_install, stringResource(suggestion.appNameRes))
    } else {
        stringResource(R.string.open_search)
    }

/**
 * An ICU plural as display text (§8 User-facing copy): "1 document" vs
 * "N documents". The count is passed both as the quantity selector and as the
 * pattern argument.
 */
@Composable
private fun quantityString(pluralsRes: Int, count: Int): String =
    LocalContext.current.resources.getQuantityString(pluralsRes, count, count)

/** Word-only ICU plural label (e.g. "OST" vs "OSTs" for Vault chips). */
@Composable
private fun quantityLabel(pluralsRes: Int, count: Int): String =
    LocalContext.current.resources.getQuantityString(pluralsRes, count)

/** Re-composes once per second while its screen is visible. */
@Composable
private fun rememberTickSeconds(): Long {
    var tick by remember { mutableLongStateOf(0L) }
    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            tick++
        }
    }
    return tick
}

private fun formatCooldown(millis: Long): String {
    val totalSeconds = millis / 1000
    return "%d:%02d".format(totalSeconds / 60, totalSeconds % 60)
}

/**
 * The Sync page's and popup's constant last line (§8, 0.0.6 housekeeping):
 * "running" while an attempt is in flight, the cooldown timer while it runs,
 * the manual-availability note whenever neither is the case. One source for
 * the page and the detail popup, so the two can never drift apart.
 */
@Composable
private fun syncCooldownLine(status: SyncStatus, remainingMillis: Long): String = when {
    status.running -> stringResource(R.string.sync_manual_running)
    remainingMillis > 0 -> stringResource(R.string.sync_cooldown, formatCooldown(remainingMillis))
    else -> stringResource(R.string.sync_manual_available)
}

/** Formats a journal timestamp the same way the Sync page does (§8). */
private fun formatSyncTimestamp(millis: Long): String =
    DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(millis))

/**
 * The sync detail popup (§8). It answers what the page cannot: whether the
 * vault is complete enough to export right now, what the last attempt did and
 * when, how far a running attempt has progressed, and whether a successful
 * synchronization is on record. Live fields come from [SyncStatus]; the last
 * attempt and last success survive a restart.
 */
@Composable
private fun SyncDetailContent(
    coordinator: SyncCoordinator,
    status: SyncStatus,
) {
    Column(
        modifier = Modifier.verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // `status` is a key on purpose (0.0.6): the moment an attempt ends,
        // the remaining time is read fresh — not up to a second later on the
        // next tick — so the line never falls back to "Manual synchronization
        // available." after a completed synchronization.
        val tick = rememberTickSeconds()
        val remaining = remember(tick, status) { coordinator.cooldownRemainingMillis() }

        Text(
            text = syncDetailHeading(status),
            style = MaterialTheme.typography.titleMedium,
        )
        Text(
            text = syncVaultVerdict(status),
            style = MaterialTheme.typography.bodyLarge,
        )

        if (status.running) {
            SyncProgressLines(status.progress)
        }

        val record = status.attempt
        if (!status.running && record?.result == SyncResult.SUCCESS) {
            Text(
                quantityString(R.plurals.sync_count_new, record.added),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                quantityString(R.plurals.sync_count_updated, record.updated),
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                quantityString(R.plurals.sync_count_removed, record.removed),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        if (!status.running) {
            (status.lastOutcome as? SyncOutcome.Failure)?.let { failure ->
                Text(
                    stringResource(R.string.sync_detail_error, failure.message),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }

        if (record?.result != SyncResult.SUCCESS) {
            val lastSuccess = status.lastSuccessAtMillis
            Text(
                text = lastSuccess?.let {
                    stringResource(R.string.sync_last_success, formatSyncTimestamp(it))
                } ?: stringResource(R.string.sync_last_success_never),
                style = MaterialTheme.typography.bodyLarge,
            )
        }

        // The same constant line as the Sync page (0.0.6 housekeeping), from
        // the same single source.
        Text(
            text = syncCooldownLine(status, remaining),
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** The attempt state in one line: in progress, completed at, failed at, never (§8). */
@Composable
private fun syncDetailHeading(status: SyncStatus): String {
    if (status.running) return stringResource(R.string.sync_detail_in_progress)
    val record = status.attempt ?: return stringResource(R.string.sync_never_attempted)
    val time = formatSyncTimestamp(record.finishedAtMillis ?: record.startedAtMillis)
    return when (record.result) {
        SyncResult.SUCCESS -> stringResource(R.string.sync_detail_completed, time)
        SyncResult.FAILURE -> stringResource(R.string.sync_detail_failed, time)
        null -> stringResource(R.string.sync_detail_in_progress)
    }
}

/** The plain-language answer to "can I export now?" (§8). */
@Composable
private fun syncVaultVerdict(status: SyncStatus): String = when {
    status.running -> stringResource(R.string.sync_vault_running)
    status.attempt?.result == SyncResult.SUCCESS -> stringResource(R.string.sync_vault_ready)
    status.attempt == null -> stringResource(R.string.sync_vault_never)
    else -> stringResource(R.string.sync_vault_incomplete)
}

/** Live file progress while an attempt runs (§8). */
@Composable
private fun SyncProgressLines(progress: SyncProgress?) {
    when {
        progress == null -> Text(
            stringResource(R.string.sync_progress_preparing),
            style = MaterialTheme.typography.bodyLarge,
        )
        progress.total <= 0 -> Text(
            stringResource(R.string.sync_progress_none),
            style = MaterialTheme.typography.bodyLarge,
        )
        else -> {
            Text(
                stringResource(R.string.sync_progress_files, progress.done, progress.total),
                style = MaterialTheme.typography.bodyLarge,
            )
            progress.current?.let { current ->
                Text(
                    stringResource(R.string.sync_progress_current, current),
                    style = MaterialTheme.typography.bodyLarge,
                )
            }
        }
    }
}

@Composable
private fun wifiDetailText(wifi: WifiIndicator, detail: GreetingResult?): String = when (wifi) {
    WifiIndicator.NEUTRAL -> stringResource(R.string.wifi_desc_neutral)
    WifiIndicator.RED -> stringResource(R.string.wifi_detail_red)
    WifiIndicator.AMBER -> stringResource(
        R.string.wifi_detail_amber,
        detail?.let { result ->
            when (result) {
                GreetingResult.UNREACHABLE -> stringResource(R.string.wifi_reason_unreachable)
                GreetingResult.AUTH_REJECTED -> stringResource(R.string.wifi_reason_auth)
                else -> stringResource(R.string.wifi_reason_server)
            }
        } ?: stringResource(R.string.wifi_reason_unreachable),
    )
    WifiIndicator.GREEN -> stringResource(R.string.wifi_detail_green)
}

/**
 * The synchronization state as displayed text (§8). A fixed skeleton paints
 * the same lines in every state (0.0.6 housekeeping): the state heading,
 * then the new/updated/retired counts — always visible, showing the last
 * successful outcome's values (zeros before the first outcome); they stay
 * on while an attempt runs, fails, or cools down, so no text pops in or out
 * between states. With [centered] every line fills the width and centers,
 * so even a wrapped line stays centered on the Sync page.
 */
@Composable
private fun SyncStateLines(
    status: SyncStatus,
    modifier: Modifier = Modifier,
    centered: Boolean = false,
    coolingDown: Boolean = false,
) {
    val alignment = if (centered) TextAlign.Center else null
    Column(
        modifier = if (centered) modifier.fillMaxWidth() else modifier,
        horizontalAlignment = if (centered) Alignment.CenterHorizontally else Alignment.Start,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = if (status.running) {
                when (status.phase) {
                    SyncPhase.TRANSFERRING -> stringResource(R.string.sync_state_receiving)
                    SyncPhase.COMMITTING -> stringResource(R.string.sync_state_committing)
                    // MANIFEST_REQUESTED and null both read as the wait for
                    // the server's answer (§8).
                    else -> stringResource(R.string.sync_state_contacting)
                }
            } else {
                when (val outcome = status.lastOutcome) {
                    is SyncOutcome.Success -> stringResource(R.string.sync_state_success)
                    is SyncOutcome.Failure -> stringResource(R.string.sync_state_failure)
                    // Skipped attempts and the fresh start read as idle; §8
                    // Sync: the idle page must not claim readiness while the
                    // persisted cooldown still gates the button — it says so
                    // instead.
                    else -> stringResource(
                        if (coolingDown) R.string.sync_state_cooldown else R.string.sync_state_idle,
                    )
                }
            },
            style = MaterialTheme.typography.titleMedium,
            textAlign = alignment,
        )
        // The counts never leave the screen: the last successful outcome's
        // values, zeros before the first outcome (0.0.6 housekeeping). They
        // read in the body face (EB Garamond, 16 sp) like the rest of the
        // page's main text.
        val success = status.lastOutcome as? SyncOutcome.Success
        Text(
            quantityString(R.plurals.sync_count_new, success?.added ?: 0),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = alignment,
        )
        Text(
            quantityString(R.plurals.sync_count_updated, success?.updated ?: 0),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = alignment,
        )
        Text(
            quantityString(R.plurals.sync_count_removed, success?.removed ?: 0),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = alignment,
        )
    }
}

@Composable
private fun syncStateDescription(status: SyncStatus): String = when {
    status.running -> stringResource(R.string.sync_desc_running)
    status.lastOutcome is SyncOutcome.Failure -> stringResource(R.string.sync_desc_failed)
    status.lastOutcome is SyncOutcome.Success -> stringResource(R.string.sync_desc_done)
    else -> stringResource(R.string.sync_desc_idle)
}

// ---------------------------------------------------------------------------
// Home (§8)
// ---------------------------------------------------------------------------

/**
 * Home (§8). The counts arrive ready-made in [home] — read off the main
 * thread by the app shell and seeded with zeros, so the list is complete
 * from the very first frame and no placeholder text ever flashes.
 */
@Composable
private fun HomeScreen(
    home: HomeData,
    wifi: WifiIndicator,
    onWifiTap: () -> Unit,
    onAboutTap: () -> Unit,
    onOpenCategory: (Category) -> Unit,
    onOpenRecent: (Category, LibraryItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    // §8: portrait keeps the vertical stack (logo + Wi-Fi, category buttons,
    // up to 5 recently retrieved items) inside a scroll container; landscape
    // splits into three columns — logo + Wi-Fi | category buttons | recently
    // retrieved — so all five recent items are visible without scrolling.
    BoxWithConstraints(modifier = modifier) {
        val landscape = maxWidth > maxHeight && maxWidth >= 480.dp
        if (landscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.7f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    HomeIdentity(
                        wifi = wifi,
                        onWifiTap = onWifiTap,
                        onAboutTap = onAboutTap,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(0.9f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    HomeCounts(
                        home = home,
                        onOpenCategory = onOpenCategory,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1.4f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    HomeRecents(
                        recent = home.recent,
                        onOpenRecent = onOpenRecent,
                        compact = true,
                    )
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                HomeIdentity(
                    wifi = wifi,
                    onWifiTap = onWifiTap,
                    onAboutTap = onAboutTap,
                )
                Spacer(Modifier.height(16.dp))
                HomeCounts(
                    home = home,
                    onOpenCategory = onOpenCategory,
                )
                if (home.recent.isNotEmpty()) {
                    Spacer(Modifier.height(16.dp))
                    HomeRecents(
                        recent = home.recent,
                        onOpenRecent = onOpenRecent,
                        compact = false,
                    )
                }
            }
        }
    }
}

@Composable
private fun HomeIdentity(
    wifi: WifiIndicator,
    onWifiTap: () -> Unit,
    onAboutTap: () -> Unit,
) {
    Image(
        painter = painterResource(
            if (LocalHermesDarkTheme.current) R.drawable.app_logo_dark else R.drawable.app_logo_light,
        ),
        contentDescription = stringResource(R.string.app_name),
        modifier = Modifier
            .size(120.dp)
            // §8: the logophilia logo opens the info popup — the About
            // content found its home here when the About tab retired.
            .clickable(onClick = onAboutTap),
    )
    Spacer(Modifier.height(8.dp))
    // §8: Home shows the Wi-Fi indicator as a large symbol — the same
    // size as the synchronization symbol on the Sync page — and no
    // separate sync symbol and no colored status circle: sync status
    // lives in the bottom navigation's animated Sync icon and on the
    // Sync page; each indicator has exactly one visual home.
    WifiSymbol(state = wifi, onClick = onWifiTap)
}

@Composable
private fun HomeCounts(
    home: HomeData,
    onOpenCategory: (Category) -> Unit,
) {
    // §8 Home: the counts as a vertical column of equal-width OutlinedButtons,
    // each opening the matching Vault category at its top level. Painted in
    // every state — zeros until the first vault read lands, then the found
    // values (0.0.6 housekeeping), so nothing swaps for a placeholder.
    val entries = listOf(
        Triple(Category.Books, R.plurals.home_count_books, home.books),
        Triple(Category.Music, R.plurals.home_count_albums, home.albums),
        Triple(Category.Documents, R.plurals.home_count_documents, home.documents),
        Triple(Category.Other, R.plurals.home_count_other, home.other),
    )
    Column(
        modifier = Modifier.width(IntrinsicSize.Max),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        entries.forEach { (category, pluralsRes, count) ->
            OutlinedButton(
                onClick = { onOpenCategory(category) },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = quantityString(pluralsRes, count),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HomeRecents(
    recent: List<Pair<Category, LibraryItem>>,
    onOpenRecent: (Category, LibraryItem) -> Unit,
    compact: Boolean,
) {
    if (recent.isEmpty()) return
    Text(
        text = stringResource(R.string.home_recently_added),
        style = MaterialTheme.typography.titleMedium,
        textAlign = TextAlign.Center,
        modifier = Modifier.fillMaxWidth(),
    )
    if (compact) Spacer(Modifier.height(4.dp))
    // In landscape, 8 dp vertical padding + single-line ellipsis keeps all
    // five rows visible together without scrolling; portrait keeps the
    // 12 dp padding (48 dp touch target matching Library rows).
    val rowPadding = if (compact) 8.dp else 12.dp
    recent.forEach { (category, item) ->
        // §8: every recent tap opens the Vault at the category's
        // top level, where the item is listed — OSTs included.
        // The Vault's own filename tap then opens or browses it.
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            maxLines = if (compact) 1 else Int.MAX_VALUE,
            overflow = if (compact) TextOverflow.Ellipsis else TextOverflow.Clip,
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onOpenRecent(category, item) }
                .padding(vertical = rowPadding),
        )
    }
}

private data class HomeData(
    val books: Int,
    val albums: Int,
    val documents: Int,
    val other: Int,
    val recent: List<Pair<Category, LibraryItem>>,
) {
    fun countFor(category: Category): Int = when (category) {
        Category.Books -> books
        Category.Music -> albums
        Category.Documents -> documents
        Category.Other -> other
    }

    companion object {
        /**
         * The seeded start state (0.0.6 housekeeping): zeros everywhere, so
         * the Home counts list is complete from the first frame — the vault
         * read then overwrites it with the found values.
         */
        val ZERO = HomeData(0, 0, 0, 0, emptyList())
    }
}

// ---------------------------------------------------------------------------
// Library (§8)
// ---------------------------------------------------------------------------

@Composable
private fun LibraryScreen(
    contentLayout: ContentLayout,
    counts: HomeData,
    selected: Category,
    browse: LibraryItem.FolderItem?,
    highlightName: String?,
    status: SyncStatus,
    onSelect: (Category) -> Unit,
    onBrowse: (LibraryItem.FolderItem?) -> Unit,
    onOpenFile: (File) -> Unit,
    onExport: (LibraryItem) -> Unit,
    onRemove: (LibraryItem) -> Unit,
    onRetrieve: (LibraryItem.MarkedItem) -> Unit,
    onCancelRetrieval: (LibraryItem.MarkedItem) -> Unit,
    refresh: Long,
    modifier: Modifier = Modifier,
) {
    // §8: the browsed directory — an extracted archive at the top level, or a
    // subdirectory inside one — is hoisted to the app shell, so Home's
    // recently-added items can open the Library one level deep.
    // §8/§14: one menu at a time, hoisted so tapping another row's ⋮
    // switches menus in one tap instead of dismissing then reopening.
    var openMenu by remember { mutableStateOf<String?>(null) }
    // §8: the Vault's own scroll position, controlled below when a Home
    // "Recently retrieved" tap asks us to reveal an item in a long list.
    val listState = rememberLazyListState()
    // §14: a synchronization can start while a ⋮ menu is open — the §4
    // open/network triggers fire independently of the Vault. Close it
    // the instant a run begins; combined with `expanded = ... && !busy` and
    // the disabled menu items below, no action stays tappable mid-sync, so
    // a retrieval can never be cancelled while the engine is in flight.
    LaunchedEffect(status.running) {
        if (status.running) openMenu = null
    }
    Column(modifier = modifier.padding(16.dp)) {
        // Centered category chips with 4 dp compact spacing (§8). Every tap
        // returns to the chosen category's top level — including a tap on the
        // already-active chip — so the top row always answers while an
        // archive is browsed.
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
        ) {
            Category.entries.forEach { category ->
                CategoryChip(
                    category = category,
                    count = counts.countFor(category),
                    selected = category == selected,
                    onClick = { onSelect(category) },
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        // Keyed on the whole status: every phase signal re-reads the content
        // directories, so the Library fills while a synchronization runs.
        // Seeded with null (0.0.6 housekeeping): while the listing is being
        // read, nothing is printed — no placeholder text flashes before the
        // real list or the empty message appears.
        val listing by produceState<List<LibraryItem>?>(
            initialValue = null,
            contentLayout,
            selected,
            browse,
            status,
            refresh, // §14: re-read after a flag flip or a removal
        ) {
            value = withContext(Dispatchers.IO) {
                val inside = browse?.directory
                if (inside == null) {
                    LibraryContent.topLevel(contentLayout, selected)
                } else {
                    LibraryContent.contents(inside)
                }
            }
        }
        // §8: reveal the Home recent that brought us here. The listing is
        // read asynchronously, so wait for it, find the row by its clean
        // name and animate it into view — Material's legible programmatic
        // scroll, rather than a jump that loses the surrounding context.
        // One shot only: the list re-reads on every sync phase and flag
        // flip, so re-scrolling then would yank the view back every time.
        var revealed by remember(highlightName) { mutableStateOf(false) }
        LaunchedEffect(highlightName, listing) {
            val items = listing
            val name = highlightName
            if (name == null || revealed || items == null) return@LaunchedEffect
            val index = items.indexOfFirst { it.name == name }
            if (index >= 0) listState.animateScrollToItem(index)
            revealed = true // consume once, even if the item is already gone
        }
        when (val items = listing) {
            // 0.0.6 housekeeping: no placeholder while the directory is being
            // read — the area stays blank for the fraction of a second the
            // listing takes, then the list or the empty message appears.
            null -> Unit
            else -> if (items.isEmpty()) {
                // §8, 0.0.6 housekeeping: the empty message is centered
                // horizontally and vertically, so it cannot be mistaken for
                // a list row, and it reads at the common main-text size (§8).
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = stringResource(R.string.library_empty),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                }
            } else {
                LazyColumn(state = listState) {
                    itemsIndexed(items) { index, item ->
                        LibraryRow(
                            item = item,
                            canMark = browse == null, // only manifest items can be marked off
                            highlighted = highlightName == item.name,
                            busy = status.running,
                            // Mild tonal alternation keeps each ⋮ tied to its
                            // row when names are short; theme handles light
                            // and dark automatically (Material surface roles).
                            shade = index % 2 == 1,
                            menuExpanded = openMenu == item.name,
                            onMenuToggle = {
                                openMenu = if (openMenu == item.name) null else item.name
                            },
                            onMenuDismiss = {
                                if (openMenu == item.name) openMenu = null
                            },
                            onBrowse = onBrowse,
                            onOpenFile = onOpenFile,
                            onExport = onExport,
                            onRemove = onRemove,
                            onRetrieve = onRetrieve,
                            onCancelRetrieval = onCancelRetrieval,
                        )
                    }
                }
            }
        }
    }
}

/**
 * One Vault row (§8, §13, §14): the name and a ⋮ menu — Export everywhere
 * (including inside extracted albums, where a single track can be saved),
 * plus Remove for top-level manifest items. Off-marked tombstones are greyed
 * with Material's 38% disabled-content alpha and offer Retrieve; once the
 * request is made the same row turns cobalt (IndicatorBlue) and offers
 * Cancel retrieval until the content is back. They are still officially in
 * the vault, just not stored locally. The whole menu is disabled while a
 * synchronization runs, so the flag cannot change mid-flight. [highlighted]
 * paints a one-time Material `primaryContainer` row with `onPrimaryContainer`
 * ink for the Home recent that brought the user here, overriding both the
 * tombstone colors and the alternating shade until the view is left. The
 * theme's own roles keep the contrast right in light and dark (§8).
 */
@Composable
private fun LibraryRow(
    item: LibraryItem,
    canMark: Boolean,
    highlighted: Boolean,
    busy: Boolean,
    shade: Boolean,
    menuExpanded: Boolean,
    onMenuToggle: () -> Unit,
    onMenuDismiss: () -> Unit,
    onBrowse: (LibraryItem.FolderItem) -> Unit,
    onOpenFile: (File) -> Unit,
    onExport: (LibraryItem) -> Unit,
    onRemove: (LibraryItem) -> Unit,
    onRetrieve: (LibraryItem.MarkedItem) -> Unit,
    onCancelRetrieval: (LibraryItem.MarkedItem) -> Unit,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .then(
                when {
                    // Material's own selected-container roles: contrast is
                    // guaranteed by the theme in both light and dark (§8).
                    highlighted -> Modifier.background(MaterialTheme.colorScheme.primaryContainer)
                    shade -> Modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest)
                    else -> Modifier
                },
            )
            // Material list-item inset for the name — 20 dp lands the
            // name on the same keyline as the centered chip row. No end
            // inset: the IconButton already centers its 24 dp glyph
            // inside a 48 dp box (~12 dp built-in), so extra padding
            // there would double the right gap and shift the block left.
            .padding(start = 20.dp),
    ) {
        Text(
            text = item.name,
            style = MaterialTheme.typography.bodyLarge,
            // §8: the reveal marker reads in the theme's matching on-container
            // role. §14: otherwise cobalt text means "retrieval requested,
            // download pending" and grey means "off, nothing requested" —
            // both are tombstones.
            color = when {
                highlighted -> MaterialTheme.colorScheme.onPrimaryContainer
                item is LibraryItem.MarkedItem && item.awaitingRetrieval -> IndicatorBlue
                item is LibraryItem.MarkedItem ->
                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                else -> Color.Unspecified
            },
            modifier = Modifier
                .weight(1f)
                .then(
                    if (item is LibraryItem.MarkedItem) Modifier
                    else Modifier.clickable(enabled = !busy) {
                        when (item) {
                            is LibraryItem.FolderItem -> onBrowse(item)
                            is LibraryItem.FileItem -> onOpenFile(item.file)
                            else -> {}
                        }
                    }
                )
                .padding(vertical = 12.dp),
        )
        // The Box anchors the popup to this icon (the right edge), not to
        // the whole row's left edge. focusable=false makes the popup
        // non-modal: a tap on another ⋮ goes straight through and switches
        // menus in one tap (state is hoisted in LibraryScreen).
        Box {
            IconButton(onClick = onMenuToggle, enabled = !busy) {
                Icon(
                    painterResource(R.drawable.ic_more),
                    contentDescription = stringResource(R.string.library_more),
                    // The marker's container background needs its matching
                    // on-container ink on both controls, not just the name.
                    tint = if (highlighted) {
                        MaterialTheme.colorScheme.onPrimaryContainer
                    } else {
                        LocalContentColor.current
                    },
                )
            }
            DropdownMenu(
                // `busy` also gates expansion: if a sync starts with the
                // popup already open, it disappears in the same frame the
                // row's ⋮ button becomes disabled (§14).
                expanded = menuExpanded && !busy,
                onDismissRequest = onMenuDismiss,
                // Opens immediately to the LEFT of the ⋮ column so the
                // icons of the rows below stay reachable — one tap
                // switches menus instead of hitting this one.
                offset = DpOffset((-140).dp, 0.dp),
                properties = PopupProperties(focusable = false),
            ) {
                // Every item is explicitly disabled while a sync runs — a
                // second guard in case a popup is still on screen for the
                // frame in which the status flips (§14).
                when {
                    item is LibraryItem.MarkedItem -> {
                        val awaiting = item.awaitingRetrieval
                        DropdownMenuItem(
                            enabled = !busy,
                            text = {
                                Text(
                                    stringResource(
                                        if (awaiting) R.string.library_cancel_retrieval
                                        else R.string.library_sync_on,
                                    ),
                                )
                            },
                            onClick = {
                                onMenuDismiss()
                                if (awaiting) onCancelRetrieval(item) else onRetrieve(item)
                            },
                        )
                    }
                    canMark -> {
                        DropdownMenuItem(
                            enabled = !busy,
                            text = { Text(stringResource(R.string.library_export)) },
                            onClick = {
                                onMenuDismiss()
                                onExport(item)
                            },
                        )
                        DropdownMenuItem(
                            enabled = !busy,
                            text = { Text(stringResource(R.string.library_remove)) },
                            onClick = {
                                onMenuDismiss()
                                onRemove(item)
                            },
                        )
                    }
                    else -> DropdownMenuItem( // browsed row: no manifest item to remove
                        enabled = !busy,
                        text = { Text(stringResource(R.string.library_export)) },
                        onClick = {
                            onMenuDismiss()
                            onExport(item)
                        },
                    )
                }
            }
        }
    }
}

// ---------------------------------------------------------------------------
// Sync (§8)
// ---------------------------------------------------------------------------

/**
 * The Sync page (§8). The text block below the glyph is a fixed skeleton
 * (0.0.6 housekeeping): the same lines in every state — the state heading,
 * the three counts, the last attempt, and the cooldown/manual-availability
 * line — so no text pops in or out between states. Only the failure detail
 * card is conditional; it sits below the button, outside the fixed block,
 * which therefore keeps its shape in every state.
 */
@Composable
private fun SyncScreen(
    coordinator: SyncCoordinator,
    status: SyncStatus,
    onSyncTap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tick = rememberTickSeconds()
    // The cooldown is read first so the state line can react to it (§8):
    // a fresh app open within five minutes of the last attempt must not
    // claim readiness while the button is still gated. `status` is a key
    // on purpose (0.0.6): the moment an attempt ends, the remaining time
    // is read fresh — not up to a second later on the next tick.
    val remaining = remember(tick, status) { coordinator.cooldownRemainingMillis() }
    // The journal knows when the last finished attempt ended even when the
    // process that ran it is gone; the legacy timestamp covers records
    // written before the journal existed.
    val lastAttempt = status.attempt?.finishedAtMillis ?: coordinator.lastSyncAttemptMillis()
    val formattedLastAttempt = lastAttempt?.let(::formatSyncTimestamp)

    BoxWithConstraints(modifier = modifier) {
        val landscape = maxWidth > maxHeight && maxWidth >= 480.dp
        if (landscape) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SyncGlyph(
                        status = status,
                        onClick = onSyncTap,
                    )
                    Spacer(Modifier.height(16.dp))
                    Button(
                        enabled = !status.running && remaining <= 0,
                        onClick = { coordinator.requestSync() },
                    ) {
                        Text(stringResource(R.string.sync_manual))
                    }
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    SyncStateLines(
                        status = status,
                        modifier = Modifier.fillMaxWidth(),
                        centered = true,
                        coolingDown = remaining > 0,
                    )
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .verticalScroll(rememberScrollState()),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = stringResource(R.string.sync_last_attempt_label),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = formattedLastAttempt ?: stringResource(R.string.sync_never_attempted),
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                        color = lastAttemptInk(status),
                    )
                    Spacer(Modifier.height(12.dp))
                    Text(
                        text = stringResource(R.string.sync_manual_label),
                        style = MaterialTheme.typography.titleMedium,
                        textAlign = TextAlign.Center,
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = when {
                            status.running -> stringResource(R.string.sync_status_running)
                            remaining > 0 -> stringResource(
                                R.string.sync_status_cooldown,
                                formatCooldown(remaining),
                            )
                            else -> stringResource(R.string.sync_status_available)
                        },
                        style = MaterialTheme.typography.bodyLarge,
                        textAlign = TextAlign.Center,
                    )
                    SyncFailureCard(status.lastOutcome as? SyncOutcome.Failure)
                }
            }
        } else {
            val lastAttemptText = formattedLastAttempt?.let {
                stringResource(R.string.sync_last_attempt, it)
            } ?: stringResource(R.string.sync_never_attempted)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                SyncGlyph(
                    status = status,
                    onClick = onSyncTap,
                )
                Spacer(Modifier.height(12.dp))
                SyncStatusDetails(
                    status = status,
                    remaining = remaining,
                    lastAttemptText = lastAttemptText,
                )
                Spacer(Modifier.height(16.dp))
                Button(
                    enabled = !status.running && remaining <= 0,
                    onClick = { coordinator.requestSync() },
                ) {
                    Text(stringResource(R.string.sync_manual))
                }
                SyncFailureCard(status.lastOutcome as? SyncOutcome.Failure)
            }
        }
    }
}

/**
 * The ink of the "Last attempt" line (§8): the theme's default, but the
 * failure red — the same `colorScheme.error` the glyph turns — while the
 * last attempt failed. The outcome is part of the persisted journal (§2), so
 * the red survives a restart until the next attempt overwrites the record.
 */
@Composable
private fun lastAttemptInk(status: SyncStatus): Color =
    if (status.lastOutcome is SyncOutcome.Failure) MaterialTheme.colorScheme.error
    else Color.Unspecified

@Composable
private fun SyncStatusDetails(
    status: SyncStatus,
    remaining: Long,
    lastAttemptText: String,
) {
    SyncStateLines(
        status = status,
        modifier = Modifier.fillMaxWidth(),
        centered = true,
        coolingDown = remaining > 0,
    )
    Spacer(Modifier.height(8.dp))
    Text(
        text = lastAttemptText,
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        color = lastAttemptInk(status),
    )
    Spacer(Modifier.height(12.dp))
    // The cooldown line never leaves (0.0.6 housekeeping): "running"
    // while an attempt is in flight, the timer while it runs, the
    // manual-availability note otherwise.
    Text(
        text = syncCooldownLine(status, remaining),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun SyncFailureCard(failure: SyncOutcome.Failure?) {
    // The failure detail appears and disappears with a failure; below the
    // button in portrait it never interrupts the fixed text block above (0.0.6).
    failure ?: return
    Spacer(Modifier.height(12.dp))
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
        ),
    ) {
        Text(
            text = failure.message,
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(12.dp),
        )
    }
}

// ---------------------------------------------------------------------------
// Status indicators (§8)
// ---------------------------------------------------------------------------

// The fixed indicator colors (green/amber/blue) live in ui/theme/IndicatorColors.kt
// — the single place to tune their exact hex values.

/**
 * The Wi-Fi indicator (§8): the Wi-Fi symbol on Home, rendered at the same
 * size as the Sync page's synchronization symbol; its color encodes
 * reachability — red without a validated unmetered network, amber when the
 * greeting did not answer successfully, green on success, neutral only
 * before the very first probe. Tapping it opens the detail popup.
 */
@Composable
private fun WifiSymbol(state: WifiIndicator, onClick: () -> Unit) {
    val color = when (state) {
        WifiIndicator.NEUTRAL -> MaterialTheme.colorScheme.outline
        WifiIndicator.RED -> MaterialTheme.colorScheme.error
        WifiIndicator.AMBER -> IndicatorAmber
        WifiIndicator.GREEN -> IndicatorGreen
    }
    val description = wifiDescription(state)
    Icon(
        painter = painterResource(R.drawable.ic_wifi),
        contentDescription = description,
        tint = color,
        modifier = Modifier
            .size(48.dp)
            .clickable(onClick = onClick),
    )
}

/** The short server-status wording shared by the Wi-Fi symbol and the sync popup (§8). */
@Composable
private fun wifiDescription(state: WifiIndicator): String = when (state) {
    WifiIndicator.NEUTRAL -> stringResource(R.string.wifi_desc_neutral)
    WifiIndicator.RED -> stringResource(R.string.wifi_desc_red)
    WifiIndicator.AMBER -> stringResource(R.string.wifi_desc_amber)
    WifiIndicator.GREEN -> stringResource(R.string.wifi_desc_green)
}

/**
 * The synchronization indicator: the two-arrow circular sync symbol (§8),
 * the only color-coded sync indicator in the app — blue static while no
 * content flows (the manifest request wait and the committing/cleanup
 * phases: bookkeeping, not transfer), green animated only while content
 * actually flows, green static on success, red on failure, neutral before
 * the first attempt (0.0.6: committing is no longer green/spinning). Tapping
 * it opens the sync detail popup.
 */
@Composable
private fun SyncGlyph(status: SyncStatus, onClick: () -> Unit) {
    val color = when {
        status.running && status.phase == SyncPhase.TRANSFERRING -> IndicatorGreen
        status.running -> IndicatorBlue
        status.lastOutcome is SyncOutcome.Success -> IndicatorGreen
        status.lastOutcome is SyncOutcome.Failure -> MaterialTheme.colorScheme.error
        else -> MaterialTheme.colorScheme.outline
    }
    val animated = status.running && status.phase == SyncPhase.TRANSFERRING
    Icon(
        painter = painterResource(R.drawable.ic_tab_sync),
        contentDescription = syncStateDescription(status),
        tint = color,
        modifier = Modifier
            .size(48.dp)
            .rotate(rememberSyncRotation(animated))
            .clickable(onClick = onClick),
    )
}

/** Continuous 0→360° rotation while [animate] holds; 0 otherwise (§8). */
@Composable
private fun rememberSyncRotation(animate: Boolean): Float =
    if (animate) {
        rememberInfiniteTransition(label = "sync-rotation").animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 1500, easing = LinearEasing),
                repeatMode = RepeatMode.Restart,
            ),
            label = "sync-angle",
        ).value
    } else {
        0f
    }

/** Unwraps the composition's context to the hosting Activity (§8 exit popup). */
private fun Context.findActivity(): Activity? {
    var context: Context? = this
    while (context is ContextWrapper) {
        if (context is Activity) return context
        context = context.baseContext
    }
    return null
}
