package io.appfactory.tapebrief.ui

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.VerticalDivider
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.appfactory.tapebrief.AppContainer
import io.appfactory.tapebrief.domain.model.TapeKind
import io.appfactory.tapebrief.platform.recorder.RecorderService
import io.appfactory.tapebrief.ui.screens.DeckScreen
import io.appfactory.tapebrief.ui.screens.LiveRecorderScreen
import io.appfactory.tapebrief.ui.screens.SettingsScreen
import io.appfactory.tapebrief.ui.screens.StartRecordingSheet
import io.appfactory.tapebrief.ui.screens.TapeDetailScreen
import io.appfactory.tapebrief.ui.screens.VoiceVaultScreen
import io.appfactory.tapebrief.ui.theme.LocalStudioExtras
import io.appfactory.tapebrief.ui.theme.TapeBriefTheme
import io.appfactory.tapebrief.ui.viewmodels.DeckUiState
import io.appfactory.tapebrief.ui.viewmodels.SettingsUiState
import io.appfactory.tapebrief.ui.viewmodels.SettingsViewModel
import io.appfactory.tapebrief.ui.viewmodels.StudioDeckViewModel
import io.appfactory.tapebrief.ui.viewmodels.StudioViewModelFactory
import io.appfactory.tapebrief.ui.viewmodels.TapeDetailUiState
import io.appfactory.tapebrief.ui.viewmodels.TapeDetailViewModel
import io.appfactory.tapebrief.ui.viewmodels.VaultUiState
import io.appfactory.tapebrief.ui.viewmodels.VoiceVaultViewModel

enum class StudioDestination(val label: String) {
    DECK("Deck"),
    VAULT("Vault"),
    SETTINGS("Settings"),
}

sealed interface LaunchCommand {
    data object StartInstantMemo : LaunchCommand

    data object OpenVault : LaunchCommand

    data class OpenTape(val tapeId: Long) : LaunchCommand

    data class ImportAudio(val uri: Uri) : LaunchCommand
}

@Composable
fun AppRoot(
    container: AppContainer? = null,
    launchCommand: LaunchCommand? = null,
    onConsumeLaunchCommand: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val resolvedContainer = remember(container, context) { container ?: AppContainer(context.applicationContext) }
    val factory = remember(resolvedContainer) { StudioViewModelFactory(resolvedContainer) }
    val deckVm: StudioDeckViewModel = viewModel(factory = factory)
    val detailVm: TapeDetailViewModel = viewModel(factory = factory)
    val vaultVm: VoiceVaultViewModel = viewModel(factory = factory)
    val settingsVm: SettingsViewModel = viewModel(factory = factory)

    val deckState by deckVm.uiState.collectAsStateWithLifecycle()
    val detailState by detailVm.uiState.collectAsStateWithLifecycle()
    val vaultState by vaultVm.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsVm.uiState.collectAsStateWithLifecycle()

    var destination by remember { mutableStateOf(StudioDestination.DECK) }
    var selectedTapeId by remember { mutableStateOf<Long?>(null) }
    var showRecordSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val launchers =
        rememberStudioLaunchers(
            context = context,
            deckVm = deckVm,
            onImported = { id ->
                selectedTapeId = id
                detailVm.openTape(id)
            },
            onDeniedShowSheet = { showRecordSheet = true },
            onStartedRecording = { showRecordSheet = false },
        )

    HandleLaunchCommandEffect(
        launchCommand = launchCommand,
        onConsume = onConsumeLaunchCommand,
        onStartMemo = { launchers.startMic(TapeKind.MEMO, "") },
        onOpenVault = {
            destination = StudioDestination.VAULT
            vaultVm.refreshCorpus()
        },
        onOpenTape = { id ->
            destination = StudioDestination.DECK
            selectedTapeId = id
            detailVm.openTape(id)
        },
        onImportUri = { uri ->
            destination = StudioDestination.DECK
            deckVm.importAudio(uri) { importedId ->
                selectedTapeId = importedId
                detailVm.openTape(importedId)
            }
        },
    )
    SnackbarMessageEffect(deckState.message, detailState.message, settingsState.message, snackbarHostState) {
        deckVm.consumeMessage()
        detailVm.consumeMessage()
        settingsVm.consumeMessage()
    }

    TapeBriefTheme(deckState.preferences.themeMode, deckState.preferences.dynamicColor) {
        AppRootBody(
            destination, selectedTapeId, showRecordSheet, snackbarHostState,
            deckState, detailState, vaultState, settingsState, launchers,
            onDestinationChange = { dest ->
                destination = dest
                if (dest == StudioDestination.VAULT) vaultVm.refreshCorpus()
            },
            onSelectedTapeChange = { selectedTapeId = it },
            onShowRecordSheetChange = { showRecordSheet = it },
            deckVm = deckVm, detailVm = detailVm, vaultVm = vaultVm, settingsVm = settingsVm, modifier = modifier,
        )
    }
}

@Composable
private fun AppRootBody(
    destination: StudioDestination,
    selectedTapeId: Long?,
    showRecordSheet: Boolean,
    snackbarHostState: SnackbarHostState,
    deckState: DeckUiState,
    detailState: TapeDetailUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    launchers: StudioActivityLaunchers,
    onDestinationChange: (StudioDestination) -> Unit,
    onSelectedTapeChange: (Long?) -> Unit,
    onShowRecordSheetChange: (Boolean) -> Unit,
    deckVm: StudioDeckViewModel,
    detailVm: TapeDetailViewModel,
    vaultVm: VoiceVaultViewModel,
    settingsVm: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    if (deckState.recording.active) {
        LiveRecorderScreen(
            state = deckState.recording,
            onUpdateMetadata = deckVm::updateLiveMetadata,
            onDropBookmark = { label -> deckVm.sendRecorderCommand(RecorderService.ACTION_BOOKMARK, label) },
            onTogglePause = { deckVm.sendRecorderCommand(RecorderService.ACTION_PAUSE_RESUME) },
            onStopAndSave = { deckVm.sendRecorderCommand(RecorderService.ACTION_STOP) },
            modifier = modifier,
        )
        return
    }
    StudioShellScaffold(
        destination = destination,
        selectedTapeId = selectedTapeId,
        snackbarHostState = snackbarHostState,
        deckState = deckState,
        detailState = detailState,
        vaultState = vaultState,
        settingsState = settingsState,
        onSelectDestination = onDestinationChange,
        onSelectTape = { id, seekMs ->
            onSelectedTapeChange(id)
            detailVm.openTape(id, seekMs)
        },
        onClearSelection = { onSelectedTapeChange(null) },
        onOpenStartSheet = { onShowRecordSheetChange(true) },
        onRequestImportAudio = launchers.pickAudio,
        deckVm = deckVm,
        detailVm = detailVm,
        vaultVm = vaultVm,
        settingsVm = settingsVm,
        modifier = modifier,
    )
    if (showRecordSheet) {
        StartRecordingSheet(
            onDismiss = { onShowRecordSheetChange(false) },
            onStartMicRecording = launchers.startMic,
            onStartBenchRecording = { kind, title, benchKey ->
                onShowRecordSheetChange(false)
                deckVm.startRecording(kind, title, isBench = true, benchKey = benchKey)
            },
        )
    }
}

private class StudioActivityLaunchers(val startMic: (TapeKind, String) -> Unit, val pickAudio: () -> Unit)

@Composable
private fun rememberStudioLaunchers(
    context: android.content.Context,
    deckVm: StudioDeckViewModel,
    onImported: (Long) -> Unit,
    onDeniedShowSheet: () -> Unit,
    onStartedRecording: () -> Unit,
): StudioActivityLaunchers {
    var pendingMicStart by remember { mutableStateOf<Pair<TapeKind, String>?>(null) }
    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { _ -> }
    val audioPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            val pending = pendingMicStart
            pendingMicStart = null
            if (granted && pending != null) {
                requestNotificationsIfNeeded(context, notificationLauncher::launch)
                deckVm.startRecording(pending.first, pending.second, isBench = false)
                onStartedRecording()
            } else if (!granted) {
                onDeniedShowSheet()
            }
        }
    val audioImportLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri != null) {
                deckVm.importAudio(uri, onImported = onImported)
            }
        }

    return remember(context, deckVm) {
        StudioActivityLaunchers(
            startMic = { kind, title ->
                val granted =
                    ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                        PackageManager.PERMISSION_GRANTED
                if (granted) {
                    requestNotificationsIfNeeded(context, notificationLauncher::launch)
                    onStartedRecording()
                    deckVm.startRecording(kind, title, isBench = false)
                } else {
                    pendingMicStart = kind to title
                    audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                }
            },
            pickAudio = { audioImportLauncher.launch(arrayOf("audio/*")) },
        )
    }
}

@Composable
private fun StudioShellScaffold(
    destination: StudioDestination,
    selectedTapeId: Long?,
    snackbarHostState: SnackbarHostState,
    deckState: DeckUiState,
    detailState: TapeDetailUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    onSelectDestination: (StudioDestination) -> Unit,
    onSelectTape: (Long, Long?) -> Unit,
    onClearSelection: () -> Unit,
    onOpenStartSheet: () -> Unit,
    onRequestImportAudio: () -> Unit,
    deckVm: StudioDeckViewModel,
    detailVm: TapeDetailViewModel,
    vaultVm: VoiceVaultViewModel,
    settingsVm: SettingsViewModel,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp
        val showingSingleDetail = !isExpanded && destination == StudioDestination.DECK && selectedTapeId != null
        BackHandler(enabled = showingSingleDetail, onBack = onClearSelection)

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            floatingActionButton = {
                if (destination == StudioDestination.DECK && !showingSingleDetail) {
                    val extras = LocalStudioExtras.current
                    FloatingActionButton(
                        onClick = onOpenStartSheet,
                        shape = CircleShape,
                        containerColor = extras.recLamp,
                        contentColor = extras.recContent,
                    ) {
                        Icon(Icons.Rounded.Mic, contentDescription = "Start new tape recording")
                    }
                }
            },
            bottomBar = {
                if (!isExpanded && !showingSingleDetail) {
                    StudioBottomBar(destination = destination, onSelect = onSelectDestination)
                }
            },
        ) { innerPadding ->
            Row(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                if (isExpanded) {
                    StudioNavRail(destination = destination, onSelect = onSelectDestination)
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    StudioDestinationBody(
                        destination = destination,
                        isExpanded = isExpanded,
                        deckState = deckState,
                        detailState = detailState,
                        vaultState = vaultState,
                        settingsState = settingsState,
                        selectedTapeId = selectedTapeId,
                        onSelectTape = onSelectTape,
                        onBack = onClearSelection,
                        onOpenModelHub = { onSelectDestination(StudioDestination.SETTINGS) },
                        onOpenVaultCitation = { id, ms ->
                            onSelectDestination(StudioDestination.DECK)
                            onSelectTape(id, ms)
                        },
                        onRequestImportAudio = onRequestImportAudio,
                        onOpenStartSheet = onOpenStartSheet,
                        deckVm = deckVm,
                        detailVm = detailVm,
                        vaultVm = vaultVm,
                        settingsVm = settingsVm,
                    )
                }
            }
        }
    }
}

@Composable
private fun StudioDestinationBody(
    destination: StudioDestination,
    isExpanded: Boolean,
    deckState: DeckUiState,
    detailState: TapeDetailUiState,
    vaultState: VaultUiState,
    settingsState: SettingsUiState,
    selectedTapeId: Long?,
    onSelectTape: (Long, Long?) -> Unit,
    onBack: () -> Unit,
    onOpenModelHub: () -> Unit,
    onOpenVaultCitation: (Long, Long) -> Unit,
    onRequestImportAudio: () -> Unit,
    onOpenStartSheet: () -> Unit,
    deckVm: StudioDeckViewModel,
    detailVm: TapeDetailViewModel,
    vaultVm: VoiceVaultViewModel,
    settingsVm: SettingsViewModel,
) {
    when (destination) {
        StudioDestination.DECK ->
            DeckDestinationContent(
                isExpanded = isExpanded,
                deckState = deckState,
                detailState = detailState,
                selectedTapeId = selectedTapeId,
                onSelectTape = onSelectTape,
                onBack = onBack,
                deckVm = deckVm,
                detailVm = detailVm,
                onRequestImportAudio = onRequestImportAudio,
                onOpenStartSheet = onOpenStartSheet,
                onOpenModelHub = onOpenModelHub,
            )
        StudioDestination.VAULT ->
            VoiceVaultScreen(
                state = vaultState,
                onQuestionChange = vaultVm::setQuestion,
                onAsk = vaultVm::ask,
                onEnableProPreview = vaultVm::enableProPreview,
                onOpenCitation = onOpenVaultCitation,
            )
        StudioDestination.SETTINGS ->
            SettingsScreen(
                state = settingsState,
                onSetPreviewTier = settingsVm::setPreviewTier,
                onUpdatePreference = settingsVm::updatePreference,
                onModelAction = settingsVm::handleModelAction,
                onProcessQueuedNow = settingsVm::processQueuedNow,
                onLoadDemoBench = settingsVm::loadDemoBench,
                onSignIn = settingsVm::signIn,
                onSignOut = settingsVm::signOut,
                onUpdateByok = settingsVm::updateByok,
            )
    }
}

@Composable
private fun DeckDestinationContent(
    isExpanded: Boolean,
    deckState: DeckUiState,
    detailState: TapeDetailUiState,
    selectedTapeId: Long?,
    onSelectTape: (Long, Long?) -> Unit,
    onBack: () -> Unit,
    deckVm: StudioDeckViewModel,
    detailVm: TapeDetailViewModel,
    onRequestImportAudio: () -> Unit,
    onOpenStartSheet: () -> Unit,
    onOpenModelHub: () -> Unit,
) {
    if (isExpanded) {
        Row(modifier = Modifier.fillMaxSize()) {
            DeckScreen(
                state = deckState,
                selectedTapeId = selectedTapeId,
                onSelectTape = onSelectTape,
                onSetKindFilter = deckVm::setKindFilter,
                onSetSearchQuery = deckVm::setSearchQuery,
                onLoadDemoBench = { deckVm.loadDemoBench { id -> onSelectTape(id, null) } },
                onRequestImportAudio = onRequestImportAudio,
                onOpenStartRecorderSheet = onOpenStartSheet,
                onProcessQueuedNow = deckVm::processQueuedNow,
                onDismissRecovered = deckVm::dismissRecovered,
                modifier = Modifier.weight(0.42f).fillMaxHeight(),
            )
            VerticalDivider(thickness = 1.dp, color = MaterialTheme.colorScheme.outlineVariant)
            TapeDetailPane(
                detailState = detailState,
                showBack = false,
                onBack = onBack,
                detailVm = detailVm,
                onOpenModelHub = onOpenModelHub,
                modifier = Modifier.weight(0.58f).fillMaxHeight(),
            )
        }
    } else if (selectedTapeId != null) {
        TapeDetailPane(
            detailState = detailState,
            showBack = true,
            onBack = onBack,
            detailVm = detailVm,
            onOpenModelHub = onOpenModelHub,
        )
    } else {
        DeckScreen(
            state = deckState,
            selectedTapeId = null,
            onSelectTape = onSelectTape,
            onSetKindFilter = deckVm::setKindFilter,
            onSetSearchQuery = deckVm::setSearchQuery,
            onLoadDemoBench = { deckVm.loadDemoBench { id -> onSelectTape(id, null) } },
            onRequestImportAudio = onRequestImportAudio,
            onOpenStartRecorderSheet = onOpenStartSheet,
            onProcessQueuedNow = deckVm::processQueuedNow,
            onDismissRecovered = deckVm::dismissRecovered,
        )
    }
}

@Composable
private fun TapeDetailPane(
    detailState: TapeDetailUiState,
    showBack: Boolean,
    onBack: () -> Unit,
    detailVm: TapeDetailViewModel,
    onOpenModelHub: () -> Unit,
    modifier: Modifier = Modifier,
) {
    TapeDetailScreen(
        state = detailState,
        showBack = showBack,
        onBack = onBack,
        onTogglePlayPause = detailVm.player::togglePlayPause,
        onSeekTo = detailVm.player::seekTo,
        onToggleSkipSilence = { detailVm.player.setSkipSilence(!detailState.playback.skipSilence) },
        onCycleSpeed = detailVm.player::cycleSpeed,
        onAddBookmark = { tapeId, posMs, label ->
            detailVm.mutateBookmark(tapeId = tapeId, positionMs = posMs, label = label)
        },
        onDeleteBookmark = { bookmarkId ->
            detailVm.mutateBookmark(tapeId = 0L, deleteId = bookmarkId)
        },
        onRenameTape = detailVm::renameTape,
        onDeleteTape = { id -> detailVm.deleteTape(id, onBack) },
        onTranscribeNow = detailVm::enqueueTranscription,
        onGenerateBrief = { id -> detailVm.generateOrToggleBrief(id, null) },
        onToggleActionItem = { id, idx -> detailVm.generateOrToggleBrief(id, idx) },
        onExport = { fmt -> detailVm.shareExport(fmt) },
        onExportIcs = { detailVm.shareExport(null) },
        onEnableProPreview = detailVm::enableProPreview,
        onOpenModelHub = onOpenModelHub,
        onInTapeFilterChange = detailVm::setInTapeFilter,
        modifier = modifier,
    )
}

@Composable
private fun HandleLaunchCommandEffect(
    launchCommand: LaunchCommand?,
    onConsume: () -> Unit,
    onStartMemo: () -> Unit,
    onOpenVault: () -> Unit,
    onOpenTape: (Long) -> Unit,
    onImportUri: (Uri) -> Unit,
) {
    LaunchedEffect(launchCommand) {
        when (launchCommand) {
            LaunchCommand.StartInstantMemo -> {
                onStartMemo()
                onConsume()
            }
            LaunchCommand.OpenVault -> {
                onOpenVault()
                onConsume()
            }
            is LaunchCommand.OpenTape -> {
                onOpenTape(launchCommand.tapeId)
                onConsume()
            }
            is LaunchCommand.ImportAudio -> {
                onImportUri(launchCommand.uri)
                onConsume()
            }
            null -> Unit
        }
    }
}

@Composable
private fun SnackbarMessageEffect(
    deckMsg: String?,
    detailMsg: String?,
    settingsMsg: String?,
    hostState: SnackbarHostState,
    onClearAll: () -> Unit,
) {
    LaunchedEffect(deckMsg, detailMsg, settingsMsg) {
        val msg = deckMsg ?: detailMsg ?: settingsMsg
        if (msg != null) {
            hostState.showSnackbar(msg)
            onClearAll()
        }
    }
}

private fun requestNotificationsIfNeeded(context: android.content.Context, launchPermission: (String) -> Unit) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
        PackageManager.PERMISSION_GRANTED
    ) {
        launchPermission(Manifest.permission.POST_NOTIFICATIONS)
    }
}

@Composable
private fun StudioBottomBar(destination: StudioDestination, onSelect: (StudioDestination) -> Unit) {
    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
        StudioDestination.entries.forEach { dest ->
            NavigationBarItem(
                selected = destination == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(destinationIcon(dest), contentDescription = dest.label) },
                label = { Text(dest.label) },
            )
        }
    }
}

@Composable
private fun StudioNavRail(destination: StudioDestination, onSelect: (StudioDestination) -> Unit) {
    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
        StudioDestination.entries.forEach { dest ->
            NavigationRailItem(
                selected = destination == dest,
                onClick = { onSelect(dest) },
                icon = { Icon(destinationIcon(dest), contentDescription = dest.label) },
                label = { Text(dest.label) },
            )
        }
    }
}

private fun destinationIcon(dest: StudioDestination) = when (dest) {
    StudioDestination.DECK -> Icons.Rounded.GraphicEq
    StudioDestination.VAULT -> Icons.Rounded.AutoAwesome
    StudioDestination.SETTINGS -> Icons.Rounded.Settings
}
