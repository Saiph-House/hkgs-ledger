package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.model.EnemyRank
import com.example.model.ExperiencePillar
import com.example.model.GainTrack
import com.example.model.LedgerEntry
import com.example.model.SkillTier
import kotlin.math.roundToLong

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuickLogBottomSheet(
    initialPillar: ExperiencePillar,
    editingEntry: LedgerEntry? = null,
    onDismiss: () -> Unit,
    onSubmit: (
        pillar: ExperiencePillar,
        summary: String,
        detail: String,
        weightPoints: Long,
        enemyRank: EnemyRank,
        gainTrack: GainTrack,
        skillTier: SkillTier,
        hitCount: Long
    ) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isEditing = editingEntry != null

    var selectedPillar by remember {
        mutableStateOf(editingEntry?.parsedPillar ?: initialPillar)
    }
    var summary by remember { mutableStateOf(editingEntry?.summary ?: "") }
    var detail by remember { mutableStateOf(editingEntry?.detail ?: "") }
    var hitCount by remember {
        mutableLongStateOf(
            if (editingEntry != null && editingEntry.parsedPillar == ExperiencePillar.HIT) {
                editingEntry.hitCount.coerceAtLeast(1L)
            } else {
                3L
            }
        )
    }
    var enemyRank by remember {
        mutableStateOf(
            if (editingEntry != null && editingEntry.parsedEnemyRank != EnemyRank.NONE) {
                editingEntry.parsedEnemyRank
            } else {
                EnemyRank.TROOPER
            }
        )
    }
    var gainTrack by remember {
        mutableStateOf(
            if (editingEntry != null && editingEntry.parsedGainTrack != GainTrack.NONE) {
                editingEntry.parsedGainTrack
            } else {
                GainTrack.WEALTH
            }
        )
    }
    var skillTier by remember {
        mutableStateOf(
            if (editingEntry != null && editingEntry.parsedSkillTier != SkillTier.NONE) {
                editingEntry.parsedSkillTier
            } else {
                SkillTier.DARING
            }
        )
    }
    var weightPoints by remember {
        mutableLongStateOf(
            editingEntry?.weightPoints ?: when (initialPillar) {
                ExperiencePillar.HIT -> 3L
                ExperiencePillar.KILL -> EnemyRank.TROOPER.recommendedWeight
                ExperiencePillar.GAIN -> GainTrack.WEALTH.defaultWeight
                ExperiencePillar.SKILL -> SkillTier.DARING.recommendedWeight
            }
        )
    }

    val accent = selectedPillar.accentColor()

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .padding(bottom = 24.dp)
        ) {
            Text(
                text = if (isEditing) "Edit ${selectedPillar.title} Record" else "Inscribe to Chronicle Ledger",
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = selectedPillar.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Pillar switcher (disabled when editing because pillar is immutable in Firestore rules)
            if (!isEditing) {
                Spacer(modifier = Modifier.height(16.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ExperiencePillar.entries.forEach { pillar ->
                        val isSelected = pillar == selectedPillar
                        val pAccent = pillar.accentColor()
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clickable {
                                    selectedPillar = pillar
                                    weightPoints = when (pillar) {
                                        ExperiencePillar.HIT -> hitCount.coerceIn(1L, 30L)
                                        ExperiencePillar.KILL -> enemyRank.recommendedWeight
                                        ExperiencePillar.GAIN -> gainTrack.defaultWeight
                                        ExperiencePillar.SKILL -> skillTier.recommendedWeight
                                    }
                                }
                                .testTag("sheet_pillar_${pillar.name.lowercase()}"),
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) pillar.containerColor() else MaterialTheme.colorScheme.surfaceContainer,
                            border = BorderStroke(
                                width = if (isSelected) 1.5.dp else 1.dp,
                                color = if (isSelected) pAccent else MaterialTheme.colorScheme.outlineVariant
                            )
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 4.dp),
                                verticalArrangement = Arrangement.Center,
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = pillar.icon(),
                                    contentDescription = pillar.title,
                                    tint = if (isSelected) pAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(16.dp)
                                )
                                Text(
                                    text = pillar.title.uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isSelected) pAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            // Pillar-specific controls
            when (selectedPillar) {
                ExperiencePillar.HIT -> {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        border = BorderStroke(1.dp, accent.copy(alpha = 0.35f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Meaningful Strikes",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Solid blows, frontline holds, and combat persistence",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilledTonalIconButton(
                                    onClick = {
                                        if (hitCount > 1L) {
                                            hitCount -= 1L
                                            weightPoints = hitCount.coerceIn(1L, 100L)
                                        }
                                    },
                                    modifier = Modifier.testTag("hit_decrement_button")
                                ) {
                                    Icon(Icons.Filled.Remove, contentDescription = "Decrease strikes")
                                }
                                Text(
                                    text = hitCount.toString(),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = accent
                                )
                                FilledTonalIconButton(
                                    onClick = {
                                        if (hitCount < 99L) {
                                            hitCount += 1L
                                            weightPoints = hitCount.coerceIn(1L, 100L)
                                        }
                                    },
                                    modifier = Modifier.testTag("hit_increment_button")
                                ) {
                                    Icon(Icons.Filled.Add, contentDescription = "Increase strikes")
                                }
                            }
                        }
                    }
                }

                ExperiencePillar.KILL -> {
                    Text(
                        text = "Hierarchy of Challenge (Enemy Rank)",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        EnemyRank.combatLadder.forEach { rank ->
                            val isPicked = rank == enemyRank
                            val rankAccent = rank.accentColor()
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        enemyRank = rank
                                        weightPoints = rank.recommendedWeight
                                    }
                                    .testTag("rank_${rank.name.lowercase()}"),
                                shape = MaterialTheme.shapes.medium,
                                color = if (isPicked) rankAccent.copy(alpha = 0.16f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isPicked) 1.5.dp else 1.dp,
                                    color = if (isPicked) rankAccent else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "${rank.tierCode} · ${rank.label}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isPicked) rankAccent else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = rank.roleSummary,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "+${rank.recommendedWeight}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = rankAccent,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                ExperiencePillar.GAIN -> {
                    Text(
                        text = "Progression Track",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        GainTrack.activeTracks.forEach { track ->
                            val isPicked = track == gainTrack
                            Surface(
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        gainTrack = track
                                        weightPoints = track.defaultWeight
                                    }
                                    .testTag("gain_${track.name.lowercase()}"),
                                shape = MaterialTheme.shapes.medium,
                                color = if (isPicked) accent.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isPicked) 1.5.dp else 1.dp,
                                    color = if (isPicked) accent else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Text(
                                        text = track.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isPicked) accent else MaterialTheme.colorScheme.onSurface
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = track.description,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                ExperiencePillar.SKILL -> {
                    Text(
                        text = "Ingenuity & Rule of Cool Tier",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SkillTier.activeTiers.forEach { tier ->
                            val isPicked = tier == skillTier
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        skillTier = tier
                                        weightPoints = tier.recommendedWeight
                                    }
                                    .testTag("skill_${tier.name.lowercase()}"),
                                shape = MaterialTheme.shapes.medium,
                                color = if (isPicked) accent.copy(alpha = 0.18f)
                                else MaterialTheme.colorScheme.surfaceContainer,
                                border = BorderStroke(
                                    width = if (isPicked) 1.5.dp else 1.dp,
                                    color = if (isPicked) accent else MaterialTheme.colorScheme.outlineVariant
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = tier.label,
                                            style = MaterialTheme.typography.titleSmall,
                                            color = if (isPicked) accent else MaterialTheme.colorScheme.onSurface
                                        )
                                        Text(
                                            text = tier.description,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    Text(
                                        text = "+${tier.recommendedWeight}",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = accent
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            val summaryPlaceholder = when (selectedPillar) {
                ExperiencePillar.HIT -> "e.g., Held the muddy ford with 6 shield-wall strikes"
                ExperiencePillar.KILL -> "e.g., Outsmarted and felled the Vanguard Sergeant"
                ExperiencePillar.GAIN -> "e.g., Earned promotion to Auxiliary Shield-Captain"
                ExperiencePillar.SKILL -> "e.g., Acrobatic vault over flaming cart to pull ally clear"
            }

            OutlinedTextField(
                value = summary,
                onValueChange = { summary = it.take(180) },
                label = { Text("What happened in the chronicle?") },
                placeholder = { Text(summaryPlaceholder) },
                singleLine = false,
                maxLines = 2,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_summary_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            OutlinedTextField(
                value = detail,
                onValueChange = { detail = it.take(400) },
                label = { Text("Tactical context or FATE aspect invoked (optional)") },
                placeholder = { Text("Add terrain, witness, gear, or dramatic stakes...") },
                minLines = 2,
                maxLines = 4,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("entry_detail_input")
            )

            Spacer(modifier = Modifier.height(14.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Chronicle Weight",
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "+$weightPoints wt",
                    style = MaterialTheme.typography.labelLarge,
                    color = accent,
                    fontWeight = FontWeight.Bold
                )
            }
            Slider(
                value = weightPoints.toFloat(),
                onValueChange = { weightPoints = it.roundToLong().coerceIn(1L, 40L) },
                valueRange = 1f..40f,
                colors = SliderDefaults.colors(
                    thumbColor = accent,
                    activeTrackColor = accent
                )
            )

            Spacer(modifier = Modifier.height(16.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("Cancel")
                }
                Button(
                    onClick = {
                        if (summary.trim().isNotEmpty()) {
                            onSubmit(
                                selectedPillar,
                                summary.trim(),
                                detail.trim(),
                                weightPoints,
                                if (selectedPillar == ExperiencePillar.KILL) enemyRank else EnemyRank.NONE,
                                if (selectedPillar == ExperiencePillar.GAIN) gainTrack else GainTrack.NONE,
                                if (selectedPillar == ExperiencePillar.SKILL) skillTier else SkillTier.NONE,
                                if (selectedPillar == ExperiencePillar.HIT) hitCount else 0L
                            )
                        }
                    },
                    enabled = summary.trim().isNotEmpty(),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = accent,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.4f)
                        .height(48.dp)
                        .testTag("save_ledger_entry_button")
                ) {
                    Text(if (isEditing) "Update Record" else "Inscribe ${selectedPillar.title}")
                }
            }
        }
    }
}
