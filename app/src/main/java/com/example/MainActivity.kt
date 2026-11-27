package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.automirrored.outlined.MenuBook
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.HistoryEdu
import androidx.compose.material.icons.outlined.Shield
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.AiScribeRepository
import com.example.data.LedgerRepository
import com.example.firebase.configureAppCheck
import com.example.firebase.signOutUser
import com.example.model.CharacterProfile
import com.example.model.ExperiencePillar
import com.example.model.GameSession
import com.example.model.LedgerEntry
import com.example.model.SessionStatus
import com.example.ui.components.CharacterEditorDialog
import com.example.ui.components.ChronicleEmptyState
import com.example.ui.components.CreateSessionDialog
import com.example.ui.components.GmPromptTemplateDialog
import com.example.ui.components.QuickLogBottomSheet
import com.example.ui.components.SealSessionDialog
import com.example.ui.screens.AiScribeScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChronicleScreen
import com.example.ui.screens.CodexScreen
import com.example.ui.screens.LedgerScreen
import com.example.ui.theme.HkgsLedgerTheme
import com.example.ui.viewmodel.LedgerViewModel
import com.example.ui.viewmodel.UiState
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore

private enum class HkgsDestination(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
) {
    LEDGER("ledger", "Ledger", Icons.Filled.Shield, Icons.Outlined.Shield),
    CHRONICLE("characters", "Characters", Icons.Filled.HistoryEdu, Icons.Outlined.HistoryEdu),
    AI_SCRIBE("ai_scribe", "AI Scribe", Icons.Filled.AutoAwesome, Icons.Outlined.AutoAwesome),
    CODEX("codex", "Codex", Icons.AutoMirrored.Filled.MenuBook, Icons.AutoMirrored.Outlined.MenuBook)
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent BEFORE UI, ViewModels, or Firebase calls
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            var useDarkTheme by rememberSaveable { mutableStateOf(true) }
            HkgsLedgerTheme(darkTheme = useDarkTheme) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    HkgsRootGate(
                        useDarkTheme = useDarkTheme,
                        onToggleTheme = { useDarkTheme = !useDarkTheme }
                    )
                }
            }
        }
    }
}

@Composable
private fun HkgsRootGate(
    useDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        key(user.uid) {
            AuthenticatedHkgsShell(
                currentUserId = user.uid,
                userDisplayName = user.displayName ?: user.email ?: "Chronicler",
                useDarkTheme = useDarkTheme,
                onToggleTheme = onToggleTheme
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedHkgsShell(
    currentUserId: String,
    userDisplayName: String,
    useDarkTheme: Boolean,
    onToggleTheme: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LedgerViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val db = FirebaseFirestore.getInstance(databaseId)
                LedgerViewModel(
                    ledgerRepository = LedgerRepository(db),
                    aiScribeRepository = AiScribeRepository(),
                    currentUserId = currentUserId
                )
            }
        }
    )

    val dashboardState by viewModel.dashboardState.collectAsStateWithLifecycle()
    val biographyState by viewModel.biographyState.collectAsStateWithLifecycle()
    val scribeState by viewModel.scribeState.collectAsStateWithLifecycle()
    val scribeTurns by viewModel.scribeTurns.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    var currentDestination by rememberSaveable { mutableStateOf(HkgsDestination.LEDGER) }

    // Return to primary Ledger destination on system back from secondary tabs
    BackHandler(enabled = currentDestination != HkgsDestination.LEDGER) {
        currentDestination = HkgsDestination.LEDGER
    }

    // Modal & dialog state
    var quickLogPillar by remember { mutableStateOf<ExperiencePillar?>(null) }
    var editingEntry by remember { mutableStateOf<LedgerEntry?>(null) }
    var showCreateCharacterDialog by remember { mutableStateOf(false) }
    var editingCharacter by remember { mutableStateOf<CharacterProfile?>(null) }
    var exactColumnTarget by remember { mutableStateOf<Pair<CharacterProfile, ExperiencePillar>?>(null) }
    var showCreateSessionDialog by remember { mutableStateOf(false) }
    var sealingSession by remember { mutableStateOf<GameSession?>(null) }
    var showGmPromptDialog by remember { mutableStateOf(false) }

    val successData = (dashboardState as? UiState.Success)?.data
    val canQuickLog = currentDestination == HkgsDestination.LEDGER &&
        successData?.activeCharacter != null &&
        successData.activeSession != null &&
        successData.activeSession.parsedStatus == SessionStatus.ACTIVE

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isExpanded = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            if (isExpanded) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surface,
                    modifier = Modifier.fillMaxHeight()
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                    HkgsDestination.entries.forEach { dest ->
                        val selected = dest == currentDestination
                        NavigationRailItem(
                            selected = selected,
                            onClick = { currentDestination = dest },
                            icon = {
                                Icon(
                                    imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                    contentDescription = dest.label
                                )
                            },
                            label = { Text(dest.label) },
                            modifier = Modifier.testTag("nav_${dest.route}")
                        )
                    }
                }
            }

            Scaffold(
                modifier = Modifier.weight(1f),
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
                topBar = {
                    TopAppBar(
                        title = {
                            Column {
                                Text(
                                    text = "HKGS Ledger",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = userDisplayName,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        actions = {
                            IconButton(
                                onClick = onToggleTheme,
                                modifier = Modifier.testTag("toggle_theme_button")
                            ) {
                                Icon(
                                    imageVector = if (useDarkTheme) Icons.Filled.LightMode else Icons.Filled.DarkMode,
                                    contentDescription = "Toggle theme",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            IconButton(
                                onClick = {
                                    signOutUser(
                                        credentialManager = credentialManager,
                                        scope = scope
                                    )
                                },
                                modifier = Modifier.testTag("sign_out_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = "Sign out",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        },
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.background
                        )
                    )
                },
                bottomBar = {
                    if (!isExpanded) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surface,
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            HkgsDestination.entries.forEach { dest ->
                                val selected = dest == currentDestination
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { currentDestination = dest },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label, style = MaterialTheme.typography.labelSmall) },
                                    modifier = Modifier.testTag("nav_${dest.route}")
                                )
                            }
                        }
                    }
                },
                floatingActionButton = {
                    if (canQuickLog) {
                        ExtendedFloatingActionButton(
                            onClick = {
                                editingEntry = null
                                quickLogPillar = ExperiencePillar.HIT
                            },
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.testTag("fab_inscribe_feat")
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null)
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Inscribe Feat")
                        }
                    }
                }
            ) { innerPadding ->
                val contentModifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)

                when (val state = dashboardState) {
                    is UiState.Loading -> {
                        Box(
                            modifier = contentModifier,
                            contentAlignment = Alignment.Center
                        ) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(36.dp),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "Opening Chronicle Ledger...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    is UiState.Error -> {
                        Box(
                            modifier = contentModifier.padding(20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            ChronicleEmptyState(
                                title = "Chronicle Sync Interrupted",
                                subtitle = state.message
                            )
                        }
                    }

                    is UiState.Success -> {
                        val data = state.data
                        when (currentDestination) {
                            HkgsDestination.LEDGER -> LedgerScreen(
                                data = data,
                                biographyState = biographyState,
                                onSelectCharacter = viewModel::selectCharacter,
                                onSelectSession = viewModel::selectSession,
                                onOpenNewCharacterDialog = { showCreateCharacterDialog = true },
                                onOpenNewSessionDialog = { showCreateSessionDialog = true },
                                onOpenQuickLog = { pillar ->
                                    editingEntry = null
                                    quickLogPillar = pillar
                                },
                                onAdjustColumnValue = viewModel::adjustColumnValue,
                                onEditEntry = { entry ->
                                    editingEntry = entry
                                    quickLogPillar = entry.parsedPillar
                                },
                                onDeleteEntry = { entry -> viewModel.deleteEntry(entry.id) },
                                onWeaveBiography = viewModel::weaveSessionBiography,
                                onRequestSealSession = { sess -> sealingSession = sess },
                                onNavigateToScribe = { currentDestination = HkgsDestination.AI_SCRIBE },
                                modifier = contentModifier
                            )

                            HkgsDestination.AI_SCRIBE -> AiScribeScreen(
                                data = data,
                                scribeState = scribeState,
                                scribeTurns = scribeTurns,
                                onAnalyzeScene = viewModel::analyzeSceneWithScribe,
                                onRecordProposed = viewModel::recordProposedEntry,
                                onRecordAll = viewModel::recordAllProposedEntries,
                                onDismissError = viewModel::dismissScribeError,
                                onOpenPromptDialog = { showGmPromptDialog = true },
                                onCreateCharacter = { showCreateCharacterDialog = true },
                                onCreateSession = { showCreateSessionDialog = true },
                                modifier = contentModifier
                            )

                            HkgsDestination.CHRONICLE -> ChronicleScreen(
                                data = data,
                                onSelectCharacter = viewModel::selectCharacter,
                                onNewCharacter = { showCreateCharacterDialog = true },
                                onEditCharacter = { char -> editingCharacter = char },
                                onDeleteCharacter = { char -> viewModel.deleteCharacter(char.id) },
                                onAdjustColumnValue = viewModel::adjustColumnValue,
                                onRequestExactColumnValue = { char, pillar ->
                                    exactColumnTarget = char to pillar
                                },
                                onAdjustEnemyRankKill = viewModel::adjustEnemyRankKill,
                                onAdjustGainTrack = viewModel::adjustGainTrackValue,
                                onSelectSessionAndOpenLedger = { sessionId ->
                                    viewModel.selectSession(sessionId)
                                    currentDestination = HkgsDestination.LEDGER
                                },
                                onNewSession = { showCreateSessionDialog = true },
                                onDeleteSession = { sess -> viewModel.deleteSession(sess.id) },
                                modifier = contentModifier
                            )

                            HkgsDestination.CODEX -> CodexScreen(
                                onOpenGmPromptDialog = { showGmPromptDialog = true },
                                modifier = contentModifier
                            )
                        }
                    }
                }
            }
        }
    }

    // --- MODALS & DIALOGS ---

    val activeChar = successData?.activeCharacter
    val activeSess = successData?.activeSession

    val targetPillar = quickLogPillar
    if (targetPillar != null && activeChar != null && activeSess != null) {
        QuickLogBottomSheet(
            initialPillar = targetPillar,
            editingEntry = editingEntry,
            onDismiss = {
                quickLogPillar = null
                editingEntry = null
            },
            onSubmit = { pillar, summary, detail, weight, rank, track, tier, hits ->
                val currentEditing = editingEntry
                if (currentEditing != null) {
                    viewModel.updateEntry(
                        entryId = currentEditing.id,
                        pillar = currentEditing.parsedPillar,
                        summary = summary,
                        detail = detail,
                        weightPoints = weight,
                        enemyRank = rank,
                        gainTrack = track,
                        skillTier = tier,
                        hitCount = hits
                    )
                } else {
                    viewModel.logEntry(
                        characterId = activeChar.id,
                        sessionId = activeSess.id,
                        pillar = pillar,
                        summary = summary,
                        detail = detail,
                        weightPoints = weight,
                        enemyRank = rank,
                        gainTrack = track,
                        skillTier = tier,
                        hitCount = hits
                    )
                }
                quickLogPillar = null
                editingEntry = null
            }
        )
    }

    if (showCreateCharacterDialog) {
        CharacterEditorDialog(
            existingCharacter = null,
            onDismiss = { showCreateCharacterDialog = false },
            onConfirm = { name, archetype, campaign, concept, trouble, standing, spoils, notes, openingTitle ->
                viewModel.createCharacterWithOpeningSession(
                    name = name,
                    archetype = archetype,
                    campaignName = campaign,
                    highConcept = concept,
                    troubleAspect = trouble,
                    standingTitle = standing,
                    spoilsSummary = spoils,
                    bioNotes = notes,
                    openingSessionTitle = openingTitle
                )
                showCreateCharacterDialog = false
            }
        )
    }

    val charToEdit = editingCharacter
    if (charToEdit != null) {
        CharacterEditorDialog(
            existingCharacter = charToEdit,
            onDismiss = { editingCharacter = null },
            onConfirm = { name, archetype, campaign, concept, trouble, standing, spoils, notes, _ ->
                viewModel.updateCharacter(
                    characterId = charToEdit.id,
                    name = name,
                    archetype = archetype,
                    campaignName = campaign,
                    highConcept = concept,
                    troubleAspect = trouble,
                    standingTitle = standing,
                    spoilsSummary = spoils,
                    bioNotes = notes
                )
                editingCharacter = null
            }
        )
    }

    val colTarget = exactColumnTarget
    if (colTarget != null) {
        val (targetChar, pillar) = colTarget
        com.example.ui.components.SetColumnValueDialog(
            characterName = targetChar.name,
            pillar = pillar,
            currentValue = targetChar.columnValueFor(pillar),
            onDismiss = { exactColumnTarget = null },
            onConfirmValue = { newVal ->
                viewModel.setColumnValue(targetChar, pillar, newVal)
                exactColumnTarget = null
            }
        )
    }

    if (showCreateSessionDialog && activeChar != null) {
        val nextNum = (successData?.characterSessions?.maxOfOrNull { it.sessionNumber } ?: 0L) + 1L
        CreateSessionDialog(
            nextSessionNumber = nextNum,
            onDismiss = { showCreateSessionDialog = false },
            onConfirm = { title, notes ->
                viewModel.createSession(
                    characterId = activeChar.id,
                    nextSessionNumber = nextNum,
                    title = title,
                    notes = notes
                )
                showCreateSessionDialog = false
            }
        )
    }

    val sessToSeal = sealingSession
    if (sessToSeal != null) {
        SealSessionDialog(
            sessionTitle = sessToSeal.title,
            initialBiography = sessToSeal.biographyRecap,
            onDismiss = { sealingSession = null },
            onConfirmSeal = { finalBio ->
                viewModel.sealSession(sessToSeal.id, finalBio)
                sealingSession = null
            }
        )
    }

    if (showGmPromptDialog) {
        GmPromptTemplateDialog(
            onDismiss = { showGmPromptDialog = false },
            onCopied = {}
        )
    }
}
