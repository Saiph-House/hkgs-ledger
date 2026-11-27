package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.MilitaryTech
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.WorkspacePremium
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.model.EnemyRank
import com.example.model.ExperiencePillar
import com.example.model.PillarTotals
import com.example.ui.theme.PillarGainAccent
import com.example.ui.theme.PillarGainContainer
import com.example.ui.theme.PillarHitAccent
import com.example.ui.theme.PillarHitContainer
import com.example.ui.theme.PillarKillAccent
import com.example.ui.theme.PillarKillContainer
import com.example.ui.theme.PillarSkillAccent
import com.example.ui.theme.PillarSkillContainer
import com.example.ui.theme.RankCaptain
import com.example.ui.theme.RankFodder
import com.example.ui.theme.RankSergeant
import com.example.ui.theme.RankTrooper

fun ExperiencePillar.accentColor(): Color = when (this) {
    ExperiencePillar.HIT -> PillarHitAccent
    ExperiencePillar.KILL -> PillarKillAccent
    ExperiencePillar.GAIN -> PillarGainAccent
    ExperiencePillar.SKILL -> PillarSkillAccent
}

fun ExperiencePillar.containerColor(): Color = when (this) {
    ExperiencePillar.HIT -> PillarHitContainer
    ExperiencePillar.KILL -> PillarKillContainer
    ExperiencePillar.GAIN -> PillarGainContainer
    ExperiencePillar.SKILL -> PillarSkillContainer
}

fun ExperiencePillar.icon(): ImageVector = when (this) {
    ExperiencePillar.HIT -> Icons.Filled.Bolt
    ExperiencePillar.KILL -> Icons.Filled.MilitaryTech
    ExperiencePillar.GAIN -> Icons.Filled.WorkspacePremium
    ExperiencePillar.SKILL -> Icons.Filled.AutoAwesome
}

fun EnemyRank.accentColor(): Color = when (this) {
    EnemyRank.NONE -> RankFodder
    EnemyRank.FODDER -> RankFodder
    EnemyRank.TROOPER -> RankTrooper
    EnemyRank.SERGEANT -> RankSergeant
    EnemyRank.CAPTAIN -> RankCaptain
}

@Composable
fun PillarCrestBadge(
    pillar: ExperiencePillar,
    modifier: Modifier = Modifier,
    compact: Boolean = false
) {
    val accent = pillar.accentColor()
    val container = pillar.containerColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = container,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.45f))
    ) {
        Row(
            modifier = Modifier.padding(
                horizontal = if (compact) 8.dp else 10.dp,
                vertical = if (compact) 4.dp else 5.dp
            ),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = pillar.icon(),
                contentDescription = "${pillar.title} pillar",
                tint = accent,
                modifier = Modifier.size(if (compact) 14.dp else 16.dp)
            )
            Text(
                text = pillar.title.uppercase(),
                style = MaterialTheme.typography.labelMedium,
                color = accent,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

@Composable
fun EnemyRankBadge(
    rank: EnemyRank,
    modifier: Modifier = Modifier
) {
    if (rank == EnemyRank.NONE) return
    val accent = rank.accentColor()
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(6.dp),
        color = accent.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.4f))
    ) {
        Text(
            text = "${rank.tierCode} · ${rank.label}",
            style = MaterialTheme.typography.labelSmall,
            color = accent,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

/**
 * Custom Canvas bar visualizing the proportional weight across Hit, Kill, Gain, and Skill.
 */
@Composable
fun FourPillarBalanceBar(
    totals: PillarTotals,
    modifier: Modifier = Modifier
) {
    val total = totals.totalWeight.coerceAtLeast(1L).toFloat()
    val hasData = totals.totalWeight > 0L
    val trackColor = MaterialTheme.colorScheme.surfaceContainerHighest

    Column(modifier = modifier.fillMaxWidth()) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
        ) {
            drawRoundRect(
                color = trackColor,
                size = size,
                cornerRadius = CornerRadius(size.height / 2f, size.height / 2f)
            )
            if (hasData) {
                val segments = listOf(
                    totals.hitWeight to PillarHitAccent,
                    totals.killWeight to PillarKillAccent,
                    totals.gainWeight to PillarGainAccent,
                    totals.skillWeight to PillarSkillAccent
                ).filter { it.first > 0L }

                var currentX = 0f
                val gapPx = 3.dp.toPx()
                val usableWidth = (size.width - gapPx * (segments.size - 1).coerceAtLeast(0))
                    .coerceAtLeast(1f)

                segments.forEachIndexed { index, (weight, color) ->
                    val segWidth = (weight / total) * usableWidth
                    drawRoundRect(
                        color = color,
                        topLeft = Offset(currentX, 0f),
                        size = Size(segWidth.coerceAtLeast(4f), size.height),
                        cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                    )
                    currentX += segWidth + if (index < segments.lastIndex) gapPx else 0f
                }
            }
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            ExperiencePillar.entries.forEach { pillar ->
                val weight = totals.weightFor(pillar)
                val pct = if (hasData) ((weight * 100) / totals.totalWeight) else 0L
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(pillar.accentColor())
                    )
                    Text(
                        text = "${pillar.title} ${pct}%",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun ChronicleEmptyState(
    title: String,
    subtitle: String,
    actionLabel: String? = null,
    actionTag: String = "empty_action_button",
    onAction: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer)
                    .border(
                        1.dp,
                        MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            if (actionLabel != null && onAction != null) {
                Spacer(modifier = Modifier.height(18.dp))
                Button(
                    onClick = onAction,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag(actionTag)
                ) {
                    Text(text = actionLabel)
                }
            }
        }
    }
}
