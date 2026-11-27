package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.AiScribeRepository
import com.example.model.CharacterProfile
import com.example.model.ExperiencePillar

@Composable
fun CharacterEditorDialog(
    existingCharacter: CharacterProfile? = null,
    onDismiss: () -> Unit,
    onConfirm: (
        name: String,
        archetype: String,
        campaignName: String,
        highConcept: String,
        troubleAspect: String,
        standingTitle: String,
        spoilsSummary: String,
        bioNotes: String,
        openingSessionTitle: String
    ) -> Unit
) {
    var name by remember { mutableStateOf(existingCharacter?.name ?: "") }
    var archetype by remember { mutableStateOf(existingCharacter?.archetype ?: "") }
    var campaignName by remember {
        mutableStateOf(existingCharacter?.campaignName ?: "Æsir Eruption")
    }
    var highConcept by remember { mutableStateOf(existingCharacter?.highConcept ?: "") }
    var troubleAspect by remember { mutableStateOf(existingCharacter?.troubleAspect ?: "") }
    var standingTitle by remember { mutableStateOf(existingCharacter?.standingTitle ?: "") }
    var spoilsSummary by remember { mutableStateOf(existingCharacter?.spoilsSummary ?: "") }
    var bioNotes by remember { mutableStateOf(existingCharacter?.bioNotes ?: "") }
    var openingSessionTitle by remember { mutableStateOf("Hold the Muddy Ford") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = if (existingCharacter == null) "Forge Character Sheet" else "Edit Character Sheet",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(60) },
                    label = { Text("Character Name *") },
                    placeholder = { Text("e.g., Sigrún Ironbound") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("character_name_input")
                )
                OutlinedTextField(
                    value = archetype,
                    onValueChange = { archetype = it.take(60) },
                    label = { Text("Role / Class / Order") },
                    placeholder = { Text("e.g., Vanguard Shield-Captain") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("character_archetype_input")
                )
                OutlinedTextField(
                    value = campaignName,
                    onValueChange = { campaignName = it.take(80) },
                    label = { Text("Campaign / Setting") },
                    placeholder = { Text("e.g., Æsir Eruption · FATE Core") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = highConcept,
                    onValueChange = { highConcept = it.take(120) },
                    label = { Text("FATE High Concept") },
                    placeholder = { Text("e.g., Oathsworn Shield-Bearer of the Ashfall Order") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = troubleAspect,
                    onValueChange = { troubleAspect = it.take(120) },
                    label = { Text("FATE Trouble / Flaw") },
                    placeholder = { Text("e.g., Never Leaves a Fallen Comrade Behind") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = standingTitle,
                    onValueChange = { standingTitle = it.take(80) },
                    label = { Text("Current Title / Standing") },
                    placeholder = { Text("e.g., Auxiliary Corporal") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = spoilsSummary,
                    onValueChange = { spoilsSummary = it.take(160) },
                    label = { Text("Notable Spoils & Gear") },
                    placeholder = { Text("e.g., 120 Crowns, Iron Kite Shield") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = bioNotes,
                    onValueChange = { bioNotes = it.take(1000) },
                    label = { Text("Backstory & Character Notes") },
                    placeholder = { Text("Allies, oaths, scars, guild connections, or custom FATE aspects...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("character_bio_notes_input")
                )
                if (existingCharacter == null) {
                    OutlinedTextField(
                        value = openingSessionTitle,
                        onValueChange = { openingSessionTitle = it.take(100) },
                        label = { Text("Opening Session Title") },
                        placeholder = { Text("e.g., Hold the Muddy Ford") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.trim().isNotEmpty()) {
                        onConfirm(
                            name.trim(),
                            archetype.trim(),
                            campaignName.trim(),
                            highConcept.trim(),
                            troubleAspect.trim(),
                            standingTitle.trim(),
                            spoilsSummary.trim(),
                            bioNotes.trim(),
                            openingSessionTitle.trim()
                        )
                    }
                },
                enabled = name.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_character_button")
            ) {
                Text(if (existingCharacter == null) "Begin Chronicle" else "Save Sheet")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SetColumnValueDialog(
    characterName: String,
    pillar: ExperiencePillar,
    currentValue: Long,
    onDismiss: () -> Unit,
    onConfirmValue: (Long) -> Unit
) {
    var inputText by remember(currentValue) { mutableStateOf(currentValue.toString()) }
    val parsed = inputText.trim().toLongOrNull()
    val isValid = parsed != null && parsed in 0L..99999L

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Set ${pillar.title} Column Value",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Enter the tracked ${pillar.title} (${pillar.subtitle}) total for $characterName.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { raw ->
                        if (raw.length <= 5 && raw.all { it.isDigit() }) {
                            inputText = raw
                        }
                    },
                    label = { Text("${pillar.title} Value (0–99,999)") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("column_exact_value_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(5L, 10L, 25L).forEach { bump ->
                        OutlinedButton(
                            onClick = {
                                val next = ((inputText.toLongOrNull() ?: 0L) + bump).coerceAtMost(99999L)
                                inputText = next.toString()
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("+$bump")
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (isValid && parsed != null) {
                        onConfirmValue(parsed)
                    }
                },
                enabled = isValid,
                modifier = Modifier.testTag("confirm_column_value_button")
            ) {
                Text("Save Value")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun CreateSessionDialog(
    nextSessionNumber: Long,
    onDismiss: () -> Unit,
    onConfirm: (title: String, notes: String) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Open Chapter #$nextSessionNumber",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(100) },
                    label = { Text("Session Title *") },
                    placeholder = { Text("e.g., Siege of the Sunken Causeway") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("session_title_input")
                )
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it.take(500) },
                    label = { Text("Scene Stakes & Context (optional)") },
                    placeholder = { Text("Objectives, enemy commander present, terrain conditions...") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (title.trim().isNotEmpty()) {
                        onConfirm(title.trim(), notes.trim())
                    }
                },
                enabled = title.trim().isNotEmpty(),
                modifier = Modifier.testTag("confirm_session_button")
            ) {
                Text("Open Chapter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun SealSessionDialog(
    sessionTitle: String,
    initialBiography: String,
    onDismiss: () -> Unit,
    onConfirmSeal: (finalBiography: String) -> Unit
) {
    var finalBio by remember { mutableStateOf(initialBiography) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Seal Chronicle Chapter?",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sealing \"$sessionTitle\" archives this chapter as permanent history. Once sealed, the chapter recap cannot be altered.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedTextField(
                    value = finalBio,
                    onValueChange = { finalBio = it.take(4000) },
                    label = { Text("Final Biography Recap") },
                    placeholder = { Text("Summarize or refine your woven session biography...") },
                    minLines = 4,
                    maxLines = 7,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmSeal(finalBio.trim()) },
                modifier = Modifier.testTag("confirm_seal_session_button")
            ) {
                Text("Seal Chapter")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Keep Active")
            }
        }
    )
}

@Composable
fun GmPromptTemplateDialog(
    onDismiss: () -> Unit,
    onCopied: () -> Unit
) {
    val clipboard = LocalClipboardManager.current

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "AI Game Master Prompt",
                style = MaterialTheme.typography.headlineSmall
            )
        },
        text = {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text(
                    text = "Copy this portable Hit Kill Gain Skill system prompt to run live-play tracking at any tabletop or external AI session.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 260.dp)
                ) {
                    Text(
                        text = AiScribeRepository.COPYABLE_TABLETOP_GM_PROMPT,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier
                            .verticalScroll(rememberScrollState())
                            .padding(12.dp)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    clipboard.setText(AnnotatedString(AiScribeRepository.COPYABLE_TABLETOP_GM_PROMPT))
                    onCopied()
                    onDismiss()
                },
                modifier = Modifier.testTag("copy_gm_prompt_confirm")
            ) {
                Icon(
                    imageVector = Icons.Filled.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 6.dp)
                )
                Text("Copy Prompt")
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) {
                Text("Close")
            }
        }
    )
}
