package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.model.CharacterProfile
import com.example.model.EnemyRank
import com.example.model.ExperiencePillar
import com.example.model.GainTrack
import com.example.model.GameSession
import com.example.model.SessionStatus
import com.example.model.computePillarTotals
import com.example.ui.components.ChronicleEmptyState
import com.example.ui.components.FourPillarBalanceBar
import com.example.ui.components.accentColor
import com.example.ui.components.containerColor
import com.example.ui.components.icon
import com.example.ui.viewmodel.HkgsDashboardData

@Composable
fun ChronicleScreen(
    data: HkgsDashboardData,
    onSelectCharacter: (String) -> Unit,
    onNewCharacter: () -> Unit,
    onEditCharacter: (CharacterProfile) -> Unit,
    onDeleteCharacter: (CharacterProfile) -> Unit,
    onAdjustColumnValue: (CharacterProfile, ExperiencePillar, Long) -> Unit,
    onRequestExactColumnValue: (CharacterProfile, ExperiencePillar) -> Unit,
    onAdjustEnemyRankKill: (CharacterProfile, EnemyRank, Long) -> Unit,
    onAdjustGainTrack: (CharacterProfile, GainTrack, Long) -> Unit,
    onSelectSessionAndOpenLedger: (String) -> Unit,
    onNewSession: () -> Unit,
    onDeleteSession: (GameSession) -> Unit,
    modifier: Modifier = Modifier
) {
    val activeCharacter = data.activeCharacter

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Characters & Roster Header
            item(key = "roster_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Characters & Columns",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = "Store character sheets and track Hit, Kill, Gain, and Skill values",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Button(
                        onClick = onNewCharacter,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier
                            .height(44.dp)
                            .testTag("chronicle_new_character_button")
                    ) {
                        Icon(Icons.Filled.PersonAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("New")
                    }
                }
            }

            if (data.characters.isEmpty()) {
                item(key = "empty_roster") {
                    ChronicleEmptyState(
                        title = "No Characters Stored Yet",
                        subtitle = "Create a character sheet to store their profile, aspects, spoils, and track values across Hit, Kill, Gain, and Skill.",
                        actionLabel = "Create First Character",
                        actionTag = "chronicle_empty_create_char",
                        onAction = onNewCharacter
                    )
                }
            } else {
                // Multi-Character 4-Column Summary Table
                item(key = "roster_column_matrix") {
                    RosterColumnMatrixCard(
                        characters = data.characters,
                        activeCharacterId = activeCharacter?.id,
                        onSelectCharacter = onSelectCharacter
                    )
                }
            }

            if (activeCharacter != null) {
                // Section 2: Active Character Sheet / Dossier
                item(key = "active_character_sheet") {
                    CharacterSheetDossierCard(
                        character = activeCharacter,
                        onEdit = { onEditCharacter(activeCharacter) },
                        onDelete = { onDeleteCharacter(activeCharacter) }
                    )
                }

                // Section 3: Interactive 4-Column Value Tracker (Hit | Kill | Gain | Skill)
                item(key = "column_value_tracker") {
                    ColumnValueTrackerCard(
                        character = activeCharacter,
                        onAdjustColumn = { pillar, delta ->
                            onAdjustColumnValue(activeCharacter, pillar, delta)
                        },
                        onEditExactColumn = { pillar ->
                            onRequestExactColumnValue(activeCharacter, pillar)
                        },
                        onAdjustRankKill = { rank, delta ->
                            onAdjustEnemyRankKill(activeCharacter, rank, delta)
                        },
                        onAdjustGainTrack = { track, delta ->
                            onAdjustGainTrack(activeCharacter, track, delta)
                        }
                    )
                }

                // Section 4: Session Chapters Archive
                item(key = "chapters_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Chronicle Chapters (${data.characterSessions.size})",
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        OutlinedButton(
                            onClick = onNewSession,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(40.dp)
                        ) {
                            Icon(Icons.Filled.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("Chapter")
                        }
                    }
                }

                if (data.characterSessions.isEmpty()) {
                    item(key = "no_chapters") {
                        ChronicleEmptyState(
                            title = "No Chapters Recorded Yet",
                            subtitle = "Open a session chapter to log narrative feats and weave ${activeCharacter.name}'s biography.",
                            actionLabel = "Open First Chapter",
                            onAction = onNewSession
                        )
                    }
                } else {
                    items(data.characterSessions, key = { it.id }) { session ->
                        val sessionEntries = remember(data.characterEntries, session.id) {
                            data.characterEntries.filter { it.sessionId == session.id }
                        }
                        val sessTotals = remember(sessionEntries) { sessionEntries.computePillarTotals() }
                        val isSealed = session.parsedStatus == SessionStatus.ARCHIVED

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSessionAndOpenLedger(session.id) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                1.dp,
                                if (isSealed) MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)
                                else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        if (isSealed) {
                                            Icon(
                                                imageVector = Icons.Filled.Lock,
                                                contentDescription = "Sealed",
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                        Text(
                                            text = "Chapter ${session.sessionNumber} · ${session.title}",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    IconButton(
                                        onClick = { onDeleteSession(session) },
                                        modifier = Modifier.size(40.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Filled.DeleteOutline,
                                            contentDescription = "Delete session",
                                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.8f),
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }

                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "${sessionEntries.size} feats · ${sessTotals.totalWeight} wt (H:${sessTotals.hitWeight} K:${sessTotals.killWeight} G:${sessTotals.gainWeight} S:${sessTotals.skillWeight})",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )

                                if (session.biographyRecap.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(8.dp))
                                    Text(
                                        text = session.biographyRecap,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                } else if (session.notes.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = session.notes,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RosterColumnMatrixCard(
    characters: List<CharacterProfile>,
    activeCharacterId: String?,
    onSelectCharacter: (String) -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("roster_column_matrix")
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "CHARACTER",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1.9f)
                )
                ExperiencePillar.entries.forEach { pillar ->
                    Text(
                        text = pillar.title.uppercase(),
                        style = MaterialTheme.typography.labelSmall,
                        color = pillar.accentColor(),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(0.8f)
                    )
                }
                Text(
                    text = "TOT",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.End,
                    modifier = Modifier.weight(0.85f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            characters.forEachIndexed { idx, character ->
                val isSelected = character.id == activeCharacterId
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                            else MaterialTheme.colorScheme.surfaceContainer
                        )
                        .clickable { onSelectCharacter(character.id) }
                        .padding(horizontal = 6.dp, vertical = 12.dp)
                        .testTag("roster_row_${character.id}"),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1.9f)) {
                        Text(
                            text = character.name,
                            style = MaterialTheme.typography.titleSmall,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (character.archetype.isNotBlank() || character.standingTitle.isNotBlank()) {
                            Text(
                                text = character.archetype.ifBlank { character.standingTitle },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    ExperiencePillar.entries.forEach { pillar ->
                        Text(
                            text = character.columnValueFor(pillar).toString(),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(0.8f)
                        )
                    }
                    Text(
                        text = character.totalColumnValue.toString(),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.End,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(0.85f)
                    )
                }
                if (idx < characters.lastIndex) {
                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                    )
                }
            }
        }
    }
}

@Composable
private fun CharacterSheetDossierCard(
    character: CharacterProfile,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("character_dossier_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.Top
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = buildString {
                            append(character.campaignName.ifBlank { "ÆSIR ERUPTION" }.uppercase())
                            if (character.archetype.isNotBlank()) {
                                append(" · ")
                                append(character.archetype.uppercase())
                            }
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = character.name,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                Row {
                    IconButton(
                        onClick = onEdit,
                        modifier = Modifier.testTag("edit_character_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.Edit,
                            contentDescription = "Edit character sheet",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                    IconButton(
                        onClick = onDelete,
                        modifier = Modifier.testTag("delete_character_sheet_button")
                    ) {
                        Icon(
                            imageVector = Icons.Filled.DeleteOutline,
                            contentDescription = "Delete character",
                            tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            DossierFieldRow(label = "HIGH CONCEPT", value = character.highConcept.ifBlank { "Not set — tap edit to add FATE High Concept" }, italic = true)
            if (character.troubleAspect.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                DossierFieldRow(label = "TROUBLE ASPECT", value = character.troubleAspect, italic = true)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "STANDING / TITLE",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = character.standingTitle.ifBlank { "Unranked" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
                Surface(
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh
                ) {
                    Column(modifier = Modifier.padding(10.dp)) {
                        Text(
                            text = "SPOILS & GEAR",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                        Spacer(modifier = Modifier.height(3.dp))
                        Text(
                            text = character.spoilsSummary.ifBlank { "No spoils listed" },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }

            if (character.bioNotes.isNotBlank()) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "CHARACTER NOTES & BACKSTORY",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = character.bioNotes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DossierFieldRow(label: String, value: String, italic: Boolean = false) {
    Column {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontStyle = if (italic) FontStyle.Italic else FontStyle.Normal,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun ColumnValueTrackerCard(
    character: CharacterProfile,
    onAdjustColumn: (ExperiencePillar, Long) -> Unit,
    onEditExactColumn: (ExperiencePillar) -> Unit,
    onAdjustRankKill: (EnemyRank, Long) -> Unit,
    onAdjustGainTrack: (GainTrack, Long) -> Unit
) {
    val totals = remember(
        character.hitValue,
        character.killValue,
        character.gainValue,
        character.skillValue,
        character.fodderKills,
        character.trooperKills,
        character.sergeantKills,
        character.captainKills,
        character.wealthGain,
        character.standingGain
    ) {
        character.toColumnPillarTotals()
    }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("column_value_tracker_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Four-Column Value Tracker",
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap any number to set an exact value, or use quick steppers",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = "${character.totalColumnValue} TOTAL",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 4 Interactive Column Rows (Hit, Kill, Gain, Skill)
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                ExperiencePillar.entries.forEach { pillar ->
                    val accent = pillar.accentColor()
                    val container = pillar.containerColor()
                    val value = character.columnValueFor(pillar)

                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.weight(1f)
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
                                            .padding(7.dp)
                                            .size(18.dp)
                                    )
                                }
                                Column {
                                    Text(
                                        text = pillar.title.uppercase(),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = pillar.subtitle,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = { onAdjustColumn(pillar, -1L) },
                                    enabled = value > 0L,
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("col_dec_${pillar.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Remove,
                                        contentDescription = "Decrease ${pillar.title}",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onEditExactColumn(pillar) }
                                        .testTag("col_val_${pillar.name.lowercase()}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = container,
                                    border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
                                ) {
                                    Text(
                                        text = value.toString(),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = accent,
                                        fontWeight = FontWeight.Bold,
                                        textAlign = TextAlign.Center,
                                        modifier = Modifier
                                            .widthIn(min = 52.dp)
                                            .padding(horizontal = 10.dp, vertical = 8.dp)
                                    )
                                }

                                FilledTonalIconButton(
                                    onClick = { onAdjustColumn(pillar, 1L) },
                                    modifier = Modifier
                                        .size(40.dp)
                                        .testTag("col_inc_${pillar.name.lowercase()}")
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Add,
                                        contentDescription = "Increase ${pillar.title}",
                                        modifier = Modifier.size(18.dp)
                                    )
                                }

                                Surface(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .clickable { onAdjustColumn(pillar, 5L) }
                                        .testTag("col_plus5_${pillar.name.lowercase()}"),
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainer,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = "+5",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))
            FourPillarBalanceBar(totals = totals)

            // Sub-Column: Kill Chain of Command Quick Tally
            Spacer(modifier = Modifier.height(16.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "KILL SUB-COLUMNS · CHAIN OF COMMAND (AUTO-ADDS WEIGHT)",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EnemyRankStepperTile(
                        rank = EnemyRank.FODDER,
                        count = character.fodderKills,
                        onDecrement = { onAdjustRankKill(EnemyRank.FODDER, -1L) },
                        onIncrement = { onAdjustRankKill(EnemyRank.FODDER, 1L) },
                        modifier = Modifier.weight(1f)
                    )
                    EnemyRankStepperTile(
                        rank = EnemyRank.TROOPER,
                        count = character.trooperKills,
                        onDecrement = { onAdjustRankKill(EnemyRank.TROOPER, -1L) },
                        onIncrement = { onAdjustRankKill(EnemyRank.TROOPER, 1L) },
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    EnemyRankStepperTile(
                        rank = EnemyRank.SERGEANT,
                        count = character.sergeantKills,
                        onDecrement = { onAdjustRankKill(EnemyRank.SERGEANT, -1L) },
                        onIncrement = { onAdjustRankKill(EnemyRank.SERGEANT, 1L) },
                        modifier = Modifier.weight(1f)
                    )
                    EnemyRankStepperTile(
                        rank = EnemyRank.CAPTAIN,
                        count = character.captainKills,
                        onDecrement = { onAdjustRankKill(EnemyRank.CAPTAIN, -1L) },
                        onIncrement = { onAdjustRankKill(EnemyRank.CAPTAIN, 1L) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // Sub-Column: Gain Split Tracks (Wealth vs Standing)
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "GAIN SUB-COLUMNS · SPOILS & STANDING",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                GainSubTrackTile(
                    track = GainTrack.WEALTH,
                    value = character.wealthGain,
                    onDecrement = { onAdjustGainTrack(GainTrack.WEALTH, -1L) },
                    onIncrement = { onAdjustGainTrack(GainTrack.WEALTH, 1L) },
                    modifier = Modifier.weight(1f)
                )
                GainSubTrackTile(
                    track = GainTrack.STANDING,
                    value = character.standingGain,
                    onDecrement = { onAdjustGainTrack(GainTrack.STANDING, -1L) },
                    onIncrement = { onAdjustGainTrack(GainTrack.STANDING, 1L) },
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun EnemyRankStepperTile(
    rank: EnemyRank,
    count: Long,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = rank.accentColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = rank.name.lowercase().replaceFirstChar { it.uppercase() },
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "+${rank.recommendedWeight}wt",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onDecrement,
                    enabled = count > 0L,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("rank_dec_${rank.name.lowercase()}")
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Remove ${rank.label}", modifier = Modifier.size(16.dp))
                }
                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalIconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("rank_inc_${rank.name.lowercase()}")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Add ${rank.label}", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
private fun GainSubTrackTile(
    track: GainTrack,
    value: Long,
    onDecrement: () -> Unit,
    onIncrement: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = ExperiencePillar.GAIN.accentColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f))
    ) {
        Column(modifier = Modifier.padding(10.dp)) {
            Text(
                text = track.label,
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilledTonalIconButton(
                    onClick = onDecrement,
                    enabled = value > 0L,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("gain_dec_${track.name.lowercase()}")
                ) {
                    Icon(Icons.Filled.Remove, contentDescription = "Decrease ${track.label}", modifier = Modifier.size(16.dp))
                }
                Text(
                    text = value.toString(),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.Bold
                )
                FilledTonalIconButton(
                    onClick = onIncrement,
                    modifier = Modifier
                        .size(36.dp)
                        .testTag("gain_inc_${track.name.lowercase()}")
                ) {
                    Icon(Icons.Filled.Add, contentDescription = "Increase ${track.label}", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}
