package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class ExperiencePillar(
    val title: String,
    val subtitle: String,
    val tagline: String,
    val defaultWeight: Long
) {
    HIT(
        title = "Hit",
        subtitle = "Tactical Impact",
        tagline = "Every meaningful strike, suppressive blow, and combat grind contribution.",
        defaultWeight = 2L
    ),
    KILL(
        title = "Kill",
        subtitle = "Chain of Command",
        tagline = "Victory quality scaled directly to the opponent's rank and battlefield role.",
        defaultWeight = 5L
    ),
    GAIN(
        title = "Gain",
        subtitle = "Spoils & Standing",
        tagline = "Non-combat progression across material wealth and guild, order, or kingdom standing.",
        defaultWeight = 6L
    ),
    SKILL(
        title = "Skill",
        subtitle = "Rule of Cool",
        tagline = "Ingenuity, environmental mastery, and high-stakes athletic feats that shift momentum.",
        defaultWeight = 8L
    );

    companion object {
        fun fromRaw(raw: String): ExperiencePillar =
            entries.firstOrNull { it.name == raw.uppercase() } ?: HIT
    }
}

enum class EnemyRank(
    val label: String,
    val tierCode: String,
    val recommendedWeight: Long,
    val roleSummary: String,
    val tacticalFeel: String
) {
    NONE(
        label = "None",
        tierCode = "-",
        recommendedWeight = 0L,
        roleSummary = "Not applicable",
        tacticalFeel = ""
    ),
    FODDER(
        label = "Fodder / Private",
        tierCode = "TIER I",
        recommendedWeight = 2L,
        roleSummary = "Inexperienced or poorly equipped masses acting as baseline hurdles for new characters.",
        tacticalFeel = "Swarms, levy conscripts, undisciplined raiders."
    ),
    TROOPER(
        label = "Standard Trooper",
        tierCode = "TIER II",
        recommendedWeight = 5L,
        roleSummary = "Career soldiers representing a fair fight that proves mastery of combat fundamentals.",
        tacticalFeel = "Drilled shield-bearers, regulars, disciplined mercenaries."
    ),
    SERGEANT(
        label = "Sergeant / Veteran",
        tierCode = "TIER III",
        recommendedWeight = 12L,
        roleSummary = "Durable, heavy-hitting battlefield walls whose defeat demands endurance and grit.",
        tacticalFeel = "Scarred line-breakers, vanguard enforcers, siege champions."
    ),
    CAPTAIN(
        label = "Captain / Commander",
        tierCode = "TIER IV",
        recommendedWeight = 25L,
        roleSummary = "Well-equipped elites and strategists with a bird's-eye view; yields tactical prestige and high-value spoils.",
        tacticalFeel = "Field marshals, warband captains, order tacticians."
    );

    companion object {
        val combatLadder: List<EnemyRank> = listOf(FODDER, TROOPER, SERGEANT, CAPTAIN)

        fun fromRaw(raw: String): EnemyRank =
            entries.firstOrNull { it.name == raw.uppercase() } ?: NONE
    }
}

enum class GainTrack(
    val label: String,
    val description: String,
    val defaultWeight: Long
) {
    NONE("None", "Not applicable", 0L),
    WEALTH(
        label = "Material Wealth",
        description = "Gold, forged gear, captured standards, relics, or critical supplies.",
        defaultWeight = 6L
    ),
    STANDING(
        label = "Social Standing",
        description = "Promotions, titles, treaties brokered, or guild and kingdom favor.",
        defaultWeight = 8L
    );

    companion object {
        val activeTracks: List<GainTrack> = listOf(WEALTH, STANDING)

        fun fromRaw(raw: String): GainTrack =
            entries.firstOrNull { it.name == raw.uppercase() } ?: NONE
    }
}

enum class SkillTier(
    val label: String,
    val recommendedWeight: Long,
    val description: String
) {
    NONE("None", 0L, "Not applicable"),
    CLEVER(
        label = "Clever Gambit",
        recommendedWeight = 5L,
        description = "Smart terrain use, creative tool improvisation, or tactical leverage."
    ),
    DARING(
        label = "Daring Stunt",
        recommendedWeight = 10L,
        description = "High-stakes athletic feat or clutch rescue that swings scene momentum."
    ),
    LEGENDARY(
        label = "Rule of Cool",
        recommendedWeight = 18L,
        description = "Audacious, unforgettable signature maneuver worthy of the chronicle."
    );

    companion object {
        val activeTiers: List<SkillTier> = listOf(CLEVER, DARING, LEGENDARY)

        fun fromRaw(raw: String): SkillTier =
            entries.firstOrNull { it.name == raw.uppercase() } ?: NONE
    }
}

enum class SessionStatus {
    ACTIVE,
    ARCHIVED;

    companion object {
        fun fromRaw(raw: String): SessionStatus =
            entries.firstOrNull { it.name == raw.uppercase() } ?: ACTIVE
    }
}

enum class EntrySource {
    MANUAL,
    AI_SCRIBE;

    companion object {
        fun fromRaw(raw: String): EntrySource =
            entries.firstOrNull { it.name == raw.uppercase() } ?: MANUAL
    }
}

@Keep
@IgnoreExtraProperties
data class CharacterProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val archetype: String = "",
    val campaignName: String = "",
    val highConcept: String = "",
    val troubleAspect: String = "",
    val standingTitle: String = "",
    val spoilsSummary: String = "",
    val bioNotes: String = "",
    val hitValue: Long = 0L,
    val killValue: Long = 0L,
    val gainValue: Long = 0L,
    val skillValue: Long = 0L,
    val fodderKills: Long = 0L,
    val trooperKills: Long = 0L,
    val sergeantKills: Long = 0L,
    val captainKills: Long = 0L,
    val wealthGain: Long = 0L,
    val standingGain: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val totalColumnValue: Long
        get() = hitValue + killValue + gainValue + skillValue

    fun columnValueFor(pillar: ExperiencePillar): Long = when (pillar) {
        ExperiencePillar.HIT -> hitValue
        ExperiencePillar.KILL -> killValue
        ExperiencePillar.GAIN -> gainValue
        ExperiencePillar.SKILL -> skillValue
    }

    fun rankKillsFor(rank: EnemyRank): Long = when (rank) {
        EnemyRank.FODDER -> fodderKills
        EnemyRank.TROOPER -> trooperKills
        EnemyRank.SERGEANT -> sergeantKills
        EnemyRank.CAPTAIN -> captainKills
        EnemyRank.NONE -> 0L
    }

    fun toColumnPillarTotals(): PillarTotals = PillarTotals(
        hitWeight = hitValue,
        hitStrikes = hitValue,
        killWeight = killValue,
        killCount = (fodderKills + trooperKills + sergeantKills + captainKills).toInt(),
        gainWeight = gainValue,
        gainCount = (wealthGain + standingGain).toInt(),
        skillWeight = skillValue,
        skillCount = skillValue.toInt()
    )
}

@Keep
@IgnoreExtraProperties
data class GameSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val characterId: String = "",
    val sessionNumber: Long = 1L,
    val title: String = "",
    val notes: String = "",
    val biographyRecap: String = "",
    val status: String = SessionStatus.ACTIVE.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedStatus: SessionStatus
        get() = SessionStatus.fromRaw(status)
}

@Keep
@IgnoreExtraProperties
data class LedgerEntry(
    @DocumentId val id: String = "",
    val userId: String = "",
    val characterId: String = "",
    val sessionId: String = "",
    val pillar: String = ExperiencePillar.HIT.name,
    val summary: String = "",
    val detail: String = "",
    val weightPoints: Long = 1L,
    val enemyRank: String = EnemyRank.NONE.name,
    val gainTrack: String = GainTrack.NONE.name,
    val skillTier: String = SkillTier.NONE.name,
    val hitCount: Long = 0L,
    val source: String = EntrySource.MANUAL.name,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val parsedPillar: ExperiencePillar
        get() = ExperiencePillar.fromRaw(pillar)

    val parsedEnemyRank: EnemyRank
        get() = EnemyRank.fromRaw(enemyRank)

    val parsedGainTrack: GainTrack
        get() = GainTrack.fromRaw(gainTrack)

    val parsedSkillTier: SkillTier
        get() = SkillTier.fromRaw(skillTier)

    val parsedSource: EntrySource
        get() = EntrySource.fromRaw(source)
}

data class ProposedLedgerEntry(
    val localId: String,
    val pillar: ExperiencePillar,
    val summary: String,
    val detail: String,
    val weightPoints: Long,
    val enemyRank: EnemyRank,
    val gainTrack: GainTrack,
    val skillTier: SkillTier,
    val hitCount: Long,
    val recorded: Boolean = false
)

data class ScribeTurn(
    val id: String,
    val playerPrompt: String,
    val gmRuling: String,
    val proposedEntries: List<ProposedLedgerEntry>
)

data class PillarTotals(
    val hitWeight: Long = 0L,
    val hitStrikes: Long = 0L,
    val killWeight: Long = 0L,
    val killCount: Int = 0,
    val gainWeight: Long = 0L,
    val gainCount: Int = 0,
    val skillWeight: Long = 0L,
    val skillCount: Int = 0
) {
    val totalWeight: Long
        get() = hitWeight + killWeight + gainWeight + skillWeight

    fun weightFor(pillar: ExperiencePillar): Long = when (pillar) {
        ExperiencePillar.HIT -> hitWeight
        ExperiencePillar.KILL -> killWeight
        ExperiencePillar.GAIN -> gainWeight
        ExperiencePillar.SKILL -> skillWeight
    }
}

fun List<LedgerEntry>.computePillarTotals(): PillarTotals {
    var hitW = 0L
    var hitS = 0L
    var killW = 0L
    var killC = 0
    var gainW = 0L
    var gainC = 0
    var skillW = 0L
    var skillC = 0
    for (entry in this) {
        when (entry.parsedPillar) {
            ExperiencePillar.HIT -> {
                hitW += entry.weightPoints
                hitS += if (entry.hitCount > 0L) entry.hitCount else 1L
            }
            ExperiencePillar.KILL -> {
                killW += entry.weightPoints
                killC += 1
            }
            ExperiencePillar.GAIN -> {
                gainW += entry.weightPoints
                gainC += 1
            }
            ExperiencePillar.SKILL -> {
                skillW += entry.weightPoints
                skillC += 1
            }
        }
    }
    return PillarTotals(
        hitWeight = hitW,
        hitStrikes = hitS,
        killWeight = killW,
        killCount = killC,
        gainWeight = gainW,
        gainCount = gainC,
        skillWeight = skillW,
        skillCount = skillC
    )
}
