package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoFixHigh
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.CharacterProfile
import com.example.model.EntrySource
import com.example.model.ExperiencePillar
import com.example.model.GainTrack
import com.example.model.GameSession
import com.example.model.LedgerEntry
import com.example.model.SessionStatus
import com.example.model.SkillTier
import com.example.model.computePillarTotals
import com.example.ui.components.ChronicleEmptyState
import com.example.ui.components.EnemyRankBadge
import com.example.ui.components.FourPillarBalanceBar
import com.example.ui.components.PillarCrestBadge
import com.example.ui.components.accentColor
import com.example.ui.components.containerColor
import com.example.ui.components.icon
import com.example.ui.viewmodel.BiographyState
import com.example.ui.viewmodel.HkgsDashboardData

@Composable
fun LedgerScreen(
    data: HkgsDashboardData,
    biographyState: BiographyState,
    onSelectCharacter: (String) -> Unit,
    onSelectSession: (String) -> Unit,
    onOpenNewCharacterDialog: () -> Unit,
    onOpenNewSessionDialog: () -> Unit,
    onOpenQuickLog: (ExperiencePillar) -> Unit,
    onAdjustColumnValue: (CharacterProfile, ExperiencePillar, Long) -> Unit,
    onEditEntry: (LedgerEntry) -> Unit,
    onDeleteEntry: (LedgerEntry) -> Unit,
    onWeaveBiography: (CharacterProfile, GameSession, List<LedgerEntry>) -> Unit,
    onRequestSealSession: (GameSession) -> Unit,
    onNavigateToScribe: () -> Unit,
    modifier: Modifier = Modifier
) {
    var activeFilter by remember { mutableStateOf<ExperiencePillar?>(null) }

    val activeCharacter = data.activeCharacter
    val activeSession = data.activeSession
    val sessionEntries = data.sessionEntries
    val totals = remember(sessionEntries) { sessionEntries.computePillarTotals() }

    val filteredEntries = remember(sessionEntries, activeFilter) {
        if (activeFilter == null) sessionEntries
        else sessionEntries.filter { it.parsedPillar == activeFilter }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 104.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            if (activeCharacter == null) {
                item(key = "welcome_hero") {
                    WelcomeHeroCard(onCreateCharacter = onOpenNewCharacterDialog)
                }
            } else {
                // 1. Character Hero Banner
                item(key = "character_hero") {
                    CharacterHeroBanner(
                        character = activeCharacter,
                        allCharacters = data.characters,
                        onSelectCharacter = onSelectCharacter,
                        onCreateCharacter = onOpenNewCharacterDialog
                    )
                }

                // 2. Active Session Switcher
                item(key = "session_bar") {
                    SessionSelectorBar(
                        sessions = data.characterSessions,
                        activeSession = activeSession,
                        onSelectSession = onSelectSession,
                        onNewSession = onOpenNewSessionDialog
                    )
                }

                if (activeSession == null) {
                    item(key = "no_session") {
                        ChronicleEmptyState(
                            title = "Open Your First Session Chapter",
                            subtitle = "Each tabletop session becomes a chapter in ${activeCharacter.name}'s biography.",
                            actionLabel = "Open Chapter #1",
                            actionTag = "open_first_session_button",
                            onAction = onOpenNewSessionDialog
                        )
                    }
                } else {
                    val isSealed = activeSession.parsedStatus == SessionStatus.ARCHIVED

                    // 3. Four-Pillar Interactive Dashboard (2x2) with live column totals & quick +1
                    item(key = "four_pillars") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "The Four Columns",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                Text(
                                    text = "${activeCharacter.totalColumnValue} CHAR · ${totals.totalWeight} SESS",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PillarActionCard(
                                    pillar = ExperiencePillar.HIT,
                                    columnTotal = activeCharacter.hitValue,
                                    sessionWeight = totals.hitWeight,
                                    metaLine = "${totals.hitStrikes} sess strikes",
                                    enabled = !isSealed,
                                    onQuickPlusOne = {
                                        onAdjustColumnValue(activeCharacter, ExperiencePillar.HIT, 1L)
                                    },
                                    onClick = { onOpenQuickLog(ExperiencePillar.HIT) },
                                    modifier = Modifier.weight(1f)
                                )
                                PillarActionCard(
                                    pillar = ExperiencePillar.KILL,
                                    columnTotal = activeCharacter.killValue,
                                    sessionWeight = totals.killWeight,
                                    metaLine = "${totals.killCount} sess kills",
                                    enabled = !isSealed,
                                    onQuickPlusOne = {
                                        onAdjustColumnValue(activeCharacter, ExperiencePillar.KILL, 1L)
                                    },
                                    onClick = { onOpenQuickLog(ExperiencePillar.KILL) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                PillarActionCard(
                                    pillar = ExperiencePillar.GAIN,
                                    columnTotal = activeCharacter.gainValue,
                                    sessionWeight = totals.gainWeight,
                                    metaLine = "${totals.gainCount} sess spoils",
                                    enabled = !isSealed,
                                    onQuickPlusOne = {
                                        onAdjustColumnValue(activeCharacter, ExperiencePillar.GAIN, 1L)
                                    },
                                    onClick = { onOpenQuickLog(ExperiencePillar.GAIN) },
                                    modifier = Modifier.weight(1f)
                                )
                                PillarActionCard(
                                    pillar = ExperiencePillar.SKILL,
                                    columnTotal = activeCharacter.skillValue,
                                    sessionWeight = totals.skillWeight,
                                    metaLine = "${totals.skillCount} sess stunts",
                                    enabled = !isSealed,
                                    onQuickPlusOne = {
                                        onAdjustColumnValue(activeCharacter, ExperiencePillar.SKILL, 1L)
                                    },
                                    onClick = { onOpenQuickLog(ExperiencePillar.SKILL) },
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            FourPillarBalanceBar(
                                totals = activeCharacter.toColumnPillarTotals(),
                                modifier = Modifier.padding(top = 4.dp)
                            )
                        }
                    }

                    // 4. End-of-Session Narrative Biography Card
                    item(key = "biography_card") {
                        SessionBiographyCard(
                            session = activeSession,
                            entryCount = sessionEntries.size,
                            biographyState = biographyState,
                            onWeave = { onWeaveBiography(activeCharacter, activeSession, sessionEntries) },
                            onSeal = { onRequestSealSession(activeSession) }
                        )
                    }

                    // 5. Filter Strip & Feed Header
                    item(key = "feed_header") {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Session Record (${sessionEntries.size})",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                                if (!isSealed) {
                                    OutlinedButton(
                                        onClick = onNavigateToScribe,
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier
                                            .height(40.dp)
                                            .testTag("launch_ai_scribe_chip")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.AutoFixHigh,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("AI Scribe", style = MaterialTheme.typography.labelMedium)
                                    }
                                }
                            }

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                item {
                                    FilterChip(
                                        selected = activeFilter == null,
                                        onClick = { activeFilter = null },
                                        label = { Text("All (${sessionEntries.size})") }
                                    )
                                }
                                items(ExperiencePillar.entries) { pillar ->
                                    val count = sessionEntries.count { it.parsedPillar == pillar }
                                    val accent = pillar.accentColor()
                                    FilterChip(
                                        selected = activeFilter == pillar,
                                        onClick = {
                                            activeFilter = if (activeFilter == pillar) null else pillar
                                        },
                                        label = { Text("${pillar.title} ($count)") },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = pillar.containerColor(),
                                            selectedLabelColor = accent
                                        )
                                    )
                                }
                            }
                        }
                    }

                    // 6. Entries Feed or Empty State
                    if (filteredEntries.isEmpty()) {
                        item(key = "empty_entries") {
                            ChronicleEmptyState(
                                title = if (activeFilter == null) "The Ledger Page Is Blank"
                                else "No ${activeFilter?.title} Feats Logged Yet",
                                subtitle = if (isSealed) "This session chapter has been sealed in the chronicle."
                                else "Tap any pillar card above or describe the action to the AI GM Scribe to log strikes, enemy kills, spoils, or daring stunts.",
                                actionLabel = if (!isSealed) "Inscribe First Feat" else null,
                                actionTag = "empty_inscribe_button",
                                onAction = if (!isSealed) {
                                    { onOpenQuickLog(activeFilter ?: ExperiencePillar.HIT) }
                                } else null
                            )
                        }
                    } else {
                        items(filteredEntries, key = { it.id }) { entry ->
                            LedgerEntryCard(
                                entry = entry,
                                editable = !isSealed,
                                onEdit = { onEditEntry(entry) },
                                onDelete = { onDeleteEntry(entry) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeHeroCard(onCreateCharacter: () -> Unit) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(180.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.img_chronicle_banner_1795691331879),
                    contentDescription = "Chronicle war table",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.Transparent,
                                    MaterialTheme.colorScheme.surfaceContainer
                                )
                            )
                        )
                )
            }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp)
            ) {
                Text(
                    text = "ÆSIR ERUPTION · FATE CORE LEDGER",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Begin Your Historical Record",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Create your first character dossier to track every meaningful strike, commander outmaneuvered, title won, and Rule of Cool stunt.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onCreateCharacter,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .testTag("create_first_character_button")
                ) {
                    Icon(Icons.Filled.PersonAdd, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Forge First Character")
                }
            }
        }
    }
}

@Composable
private fun CharacterHeroBanner(
    character: CharacterProfile,
    allCharacters: List<CharacterProfile>,
    onSelectCharacter: (String) -> Unit,
    onCreateCharacter: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Box {
            Image(
                painter = painterResource(id = R.drawable.img_chronicle_banner_1795691331879),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                Color.Black.copy(alpha = 0.45f),
                                MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.94f),
                                MaterialTheme.colorScheme.surfaceContainer
                            )
                        )
                    )
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = character.campaignName.ifBlank { "ÆSIR ERUPTION LEDGER" }.uppercase(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = onCreateCharacter,
                        modifier = Modifier.testTag("hero_add_character_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PersonAdd,
                            contentDescription = "New Character",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
                Text(
                    text = character.name,
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (character.highConcept.isNotBlank()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "\"${character.highConcept}\"",
                        style = MaterialTheme.typography.bodyMedium,
                        fontStyle = FontStyle.Italic,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (character.archetype.isNotBlank() || character.standingTitle.isNotBlank() || character.spoilsSummary.isNotBlank()) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (character.archetype.isNotBlank()) {
                            item(key = "hero_archetype") {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.secondaryContainer
                                ) {
                                    Text(
                                        text = character.archetype,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (character.standingTitle.isNotBlank()) {
                            item(key = "hero_standing") {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = character.standingTitle,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                        if (character.spoilsSummary.isNotBlank()) {
                            item(key = "hero_spoils") {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                                ) {
                                    Text(
                                        text = character.spoilsSummary,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    }
                }
                if (allCharacters.size > 1) {
                    Spacer(modifier = Modifier.height(10.dp))
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(allCharacters, key = { it.id }) { item ->
                            FilterChip(
                                selected = item.id == character.id,
                                onClick = { onSelectCharacter(item.id) },
                                label = { Text(item.name, maxLines = 1) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionSelectorBar(
    sessions: List<GameSession>,
    activeSession: GameSession?,
    onSelectSession: (String) -> Unit,
    onNewSession: () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "Active Session Chapter",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            OutlinedButton(
                onClick = onNewSession,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                modifier = Modifier
                    .height(36.dp)
                    .testTag("new_session_button")
            ) {
                Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("New Chapter", style = MaterialTheme.typography.labelMedium)
            }
        }

        if (sessions.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(sessions, key = { it.id }) { sess ->
                    val isSelected = sess.id == activeSession?.id
                    val isSealed = sess.parsedStatus == SessionStatus.ARCHIVED
                    Surface(
                        modifier = Modifier
                            .clickable { onSelectSession(sess.id) }
                            .testTag("session_pill_${sess.sessionNumber}"),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer
                        else MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(
                            width = if (isSelected) 1.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outlineVariant
                        )
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            if (isSealed) {
                                Icon(
                                    imageVector = Icons.Filled.Lock,
                                    contentDescription = "Sealed chapter",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                            Text(
                                text = "Ch.${sess.sessionNumber}: ${sess.title}",
                                style = MaterialTheme.typography.labelLarge,
                                color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer
                                else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PillarActionCard(
    pillar: ExperiencePillar,
    columnTotal: Long,
    sessionWeight: Long,
    metaLine: String,
    enabled: Boolean,
    onQuickPlusOne: () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = pillar.accentColor()
    val container = pillar.containerColor()
    Surface(
        modifier = modifier
            .clip(MaterialTheme.shapes.medium)
            .clickable(enabled = enabled, onClick = onClick)
            .testTag("pillar_card_${pillar.name.lowercase()}"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, accent.copy(alpha = if (enabled) 0.45f else 0.18f))
    ) {
        Column(modifier = Modifier.padding(start = 14.dp, end = 8.dp, top = 8.dp, bottom = 14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = container
                ) {
                    Icon(
                        imageVector = pillar.icon(),
                        contentDescription = pillar.title,
                        tint = accent,
                        modifier = Modifier
                            .padding(6.dp)
                            .size(18.dp)
                    )
                }
                if (enabled) {
                    Box(
                        modifier = Modifier
                            .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable(
                                onClickLabel = "Add 1 to ${pillar.title} column",
                                onClick = onQuickPlusOne
                            )
                            .testTag("quick_plus1_${pillar.name.lowercase()}"),
                        contentAlignment = Alignment.CenterEnd
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = container,
                            border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                        ) {
                            Text(
                                text = "+1",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = accent,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(4.dp))
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = columnTotal.toString(),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "+$sessionWeight sess",
                    style = MaterialTheme.typography.labelSmall,
                    color = accent,
                    modifier = Modifier.padding(bottom = 4.dp)
                )
            }
            Text(
                text = "${pillar.title.uppercase()} · ${pillar.subtitle}",
                style = MaterialTheme.typography.labelSmall,
                color = accent,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = metaLine,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SessionBiographyCard(
    session: GameSession,
    entryCount: Int,
    biographyState: BiographyState,
    onWeave: () -> Unit,
    onSeal: () -> Unit
) {
    val isSealed = session.parsedStatus == SessionStatus.ARCHIVED
    val displayedBio = when (biographyState) {
        is BiographyState.Streaming -> biographyState.text
        is BiographyState.Saved -> biographyState.text
        else -> session.biographyRecap
    }
    val isWeaving = biographyState is BiographyState.Loading || biographyState is BiographyState.Streaming

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(
            1.dp,
            if (isSealed) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
            else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = if (isSealed) Icons.Filled.Verified else Icons.Filled.AutoFixHigh,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (isSealed) "Sealed Chapter Biography" else "Session Biography",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (isSealed) {
                    Text(
                        text = "ARCHIVED",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            if (biographyState is BiographyState.Error) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = MaterialTheme.colorScheme.errorContainer,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    Text(
                        text = biographyState.message,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            if (displayedBio.isNotBlank()) {
                Text(
                    text = displayedBio,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface
                )
            } else {
                Text(
                    text = "Turn this session's Hit, Kill, Gain, and Skill records into a story-driven historical biography instead of a math equation.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            AnimatedVisibility(visible = !isSealed) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 14.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = onWeave,
                        enabled = !isWeaving && entryCount > 0,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .testTag("weave_biography_button")
                    ) {
                        if (isWeaving) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                color = MaterialTheme.colorScheme.onPrimary,
                                strokeWidth = 2.dp
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Weaving...")
                        } else {
                            Icon(
                                imageVector = Icons.Filled.AutoFixHigh,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(if (displayedBio.isBlank()) "Weave Biography" else "Re-Weave")
                        }
                    }

                    OutlinedButton(
                        onClick = onSeal,
                        enabled = !isWeaving,
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("seal_chapter_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Lock,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Seal")
                    }
                }
            }
        }
    }
}

@Composable
private fun LedgerEntryCard(
    entry: LedgerEntry,
    editable: Boolean,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val pillar = entry.parsedPillar
    val accent = pillar.accentColor()

    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("ledger_entry_${entry.id}")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    PillarCrestBadge(pillar = pillar, compact = true)
                    when (pillar) {
                        ExperiencePillar.HIT -> {
                            Text(
                                text = "${entry.hitCount.coerceAtLeast(1)} strikes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ExperiencePillar.KILL -> {
                            EnemyRankBadge(rank = entry.parsedEnemyRank)
                        }
                        ExperiencePillar.GAIN -> {
                            if (entry.parsedGainTrack != GainTrack.NONE) {
                                Text(
                                    text = entry.parsedGainTrack.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }
                        ExperiencePillar.SKILL -> {
                            if (entry.parsedSkillTier != SkillTier.NONE) {
                                Text(
                                    text = entry.parsedSkillTier.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "+${entry.weightPoints} wt",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = entry.summary,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (entry.detail.isNotBlank()) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = entry.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (entry.parsedSource == EntrySource.AI_SCRIBE) "AI GM Scribe" else "Tabletop Log",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (editable) {
                    Row {
                        IconButton(onClick = onEdit, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Filled.Edit,
                                contentDescription = "Edit entry",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(onClick = onDelete, modifier = Modifier.size(40.dp)) {
                            Icon(
                                imageVector = Icons.Filled.DeleteOutline,
                                contentDescription = "Delete entry",
                                tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
