package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddTask
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.CharacterProfile
import com.example.model.ExperiencePillar
import com.example.model.GainTrack
import com.example.model.GameSession
import com.example.model.ProposedLedgerEntry
import com.example.model.ScribeTurn
import com.example.model.SessionStatus
import com.example.model.SkillTier
import com.example.ui.components.ChronicleEmptyState
import com.example.ui.components.EnemyRankBadge
import com.example.ui.components.PillarCrestBadge
import com.example.ui.components.accentColor
import com.example.ui.viewmodel.HkgsDashboardData
import com.example.ui.viewmodel.ScribeUiState

private val QUICK_SCENE_EXAMPLES = listOf(
    "Muddy Ford Clash" to "I held the muddy river ford for three rounds, landing 5 shield-wall strikes and finally cutting down a durable Vanguard Sergeant.",
    "Commander Outplayed" to "Using a rope line from the rafters, I swung behind the enemy Captain, disarmed him in mid-air, and seized his war-chest cipher.",
    "Order Promotion" to "Brokered a ceasefire with the iron guild, earning the rank of Auxiliary Shield-Captain and 150 silver crowns in war stipends.",
    "Acrobatic Rescue" to "Leapt across the collapsing stone bridge under arrow fire to haul our wounded scout to cover while dropping two levy skirmishers."
)

@Composable
fun AiScribeScreen(
    data: HkgsDashboardData,
    scribeState: ScribeUiState,
    scribeTurns: List<ScribeTurn>,
    onAnalyzeScene: (CharacterProfile, GameSession, String) -> Unit,
    onRecordProposed: (String, String, String, ProposedLedgerEntry) -> Unit,
    onRecordAll: (String, String, ScribeTurn) -> Unit,
    onDismissError: () -> Unit,
    onOpenPromptDialog: () -> Unit,
    onCreateCharacter: () -> Unit,
    onCreateSession: () -> Unit,
    modifier: Modifier = Modifier
) {
    var sceneInput by remember { mutableStateOf("") }
    val activeCharacter = data.activeCharacter
    val activeSession = data.activeSession
    val isAnalyzing = scribeState is ScribeUiState.Analyzing

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 96.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header Banner
            item(key = "scribe_header") {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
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
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = "AI Game Master Scribe",
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            OutlinedButton(
                                onClick = onOpenPromptDialog,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .testTag("open_gm_prompt_dialog")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.ContentCopy,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("Prompt", style = MaterialTheme.typography.labelSmall)
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "Narrate what just happened at the table in plain English. The Scribe maps every strike, enemy rank, spoil, title, and Rule of Cool stunt into structured Four-Pillar entries.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (activeCharacter != null && activeSession != null) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "Recording for ${activeCharacter.name} · Ch.${activeSession.sessionNumber}: ${activeSession.title}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }
            }

            if (activeCharacter == null) {
                item(key = "scribe_need_char") {
                    ChronicleEmptyState(
                        title = "Create a Character First",
                        subtitle = "Forge a character dossier so the AI GM Scribe knows whose chronicle to record into.",
                        actionLabel = "Forge Character",
                        actionTag = "scribe_create_char_button",
                        onAction = onCreateCharacter
                    )
                }
            } else if (activeSession == null || activeSession.parsedStatus == SessionStatus.ARCHIVED) {
                item(key = "scribe_need_session") {
                    ChronicleEmptyState(
                        title = if (activeSession == null) "Open an Active Session" else "Active Chapter Is Sealed",
                        subtitle = "Open a new active session chapter so the AI GM Scribe can inscribe live-play feats.",
                        actionLabel = "Open New Chapter",
                        actionTag = "scribe_create_session_button",
                        onAction = onCreateSession
                    )
                }
            } else {
                // Quick example scene chips
                item(key = "quick_prompts") {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = "Try a live-play action report",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(QUICK_SCENE_EXAMPLES) { (label, promptText) ->
                                Surface(
                                    modifier = Modifier
                                        .clickable(enabled = !isAnalyzing) { sceneInput = promptText },
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Text(
                                        text = label,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Input Card
                item(key = "scribe_input") {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            OutlinedTextField(
                                value = sceneInput,
                                onValueChange = { sceneInput = it.take(800) },
                                label = { Text("Describe the tabletop scene or turn...") },
                                placeholder = {
                                    Text("e.g., Landed 4 strikes on shield-bearers, outsmarted the enemy Captain, and won a new title...")
                                },
                                minLines = 3,
                                maxLines = 6,
                                enabled = !isAnalyzing,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("scribe_scene_input")
                            )

                            if (scribeState is ScribeUiState.Error) {
                                Spacer(modifier = Modifier.height(10.dp))
                                Surface(
                                    shape = MaterialTheme.shapes.small,
                                    color = MaterialTheme.colorScheme.errorContainer,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = scribeState.message,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onErrorContainer,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = onDismissError) {
                                            Text("Dismiss")
                                        }
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    val textToSend = sceneInput.trim()
                                    if (textToSend.isNotEmpty()) {
                                        onAnalyzeScene(activeCharacter, activeSession, textToSend)
                                        sceneInput = ""
                                    }
                                },
                                enabled = !isAnalyzing && sceneInput.trim().isNotEmpty(),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("analyze_scene_button")
                            ) {
                                if (isAnalyzing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        strokeWidth = 2.dp
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Text("Scribe Evaluating Four Pillars...")
                                } else {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Send,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Extract Hit · Kill · Gain · Skill")
                                }
                            }
                        }
                    }
                }

                // Scribe Turns Output
                if (scribeTurns.isEmpty() && !isAnalyzing) {
                    item(key = "scribe_empty") {
                        ChronicleEmptyState(
                            title = "Awaiting Your Next Turn",
                            subtitle = "Describe any combat exchange, enemy defeat, negotiation, or stunt above. You approve every extracted feat before it enters your permanent ledger."
                        )
                    }
                } else {
                    items(scribeTurns, key = { it.id }) { turn ->
                        ScribeTurnCard(
                            turn = turn,
                            onRecordSingle = { proposed ->
                                onRecordProposed(activeCharacter.id, activeSession.id, turn.id, proposed)
                            },
                            onRecordAll = {
                                onRecordAll(activeCharacter.id, activeSession.id, turn)
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ScribeTurnCard(
    turn: ScribeTurn,
    onRecordSingle: (ProposedLedgerEntry) -> Unit,
    onRecordAll: () -> Unit
) {
    val unrecordedCount = turn.proposedEntries.count { !it.recorded }

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                text = "TABLETOP REPORT",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "\"${turn.playerPrompt}\"",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(12.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.height(12.dp))

            Text(
                text = "GM SCRIBE RULING",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = turn.gmRuling,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (turn.proposedEntries.isNotEmpty()) {
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Proposed Ledger Entries (${turn.proposedEntries.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (unrecordedCount > 1) {
                        Button(
                            onClick = onRecordAll,
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                            modifier = Modifier
                                .height(36.dp)
                                .testTag("record_all_proposed_button")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.AddTask,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text("Record All ($unrecordedCount)", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    turn.proposedEntries.forEach { proposed ->
                        ProposedEntryRow(
                            proposed = proposed,
                            onRecord = { onRecordSingle(proposed) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProposedEntryRow(
    proposed: ProposedLedgerEntry,
    onRecord: () -> Unit
) {
    val accent = proposed.pillar.accentColor()
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        border = BorderStroke(
            1.dp,
            if (proposed.recorded) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.5f)
            else accent.copy(alpha = 0.4f)
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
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
                    PillarCrestBadge(pillar = proposed.pillar, compact = true)
                    when (proposed.pillar) {
                        ExperiencePillar.HIT -> {
                            Text(
                                text = "${proposed.hitCount} strikes",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        ExperiencePillar.KILL -> EnemyRankBadge(rank = proposed.enemyRank)
                        ExperiencePillar.GAIN -> {
                            if (proposed.gainTrack != GainTrack.NONE) {
                                Text(
                                    text = proposed.gainTrack.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }
                        ExperiencePillar.SKILL -> {
                            if (proposed.skillTier != SkillTier.NONE) {
                                Text(
                                    text = proposed.skillTier.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = accent
                                )
                            }
                        }
                    }
                }
                Text(
                    text = "+${proposed.weightPoints} wt",
                    style = MaterialTheme.typography.labelMedium,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = proposed.summary,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (proposed.detail.isNotBlank()) {
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = proposed.detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (proposed.recorded) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Filled.CheckCircle,
                        contentDescription = "Recorded",
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "Inscribed in Session Ledger",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.tertiary
                    )
                }
            } else {
                Button(
                    onClick = onRecord,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier
                        .height(40.dp)
                        .testTag("record_proposed_${proposed.pillar.name.lowercase()}")
                ) {
                    Text("Record to Ledger", style = MaterialTheme.typography.labelMedium)
                }
            }
        }
    }
}
