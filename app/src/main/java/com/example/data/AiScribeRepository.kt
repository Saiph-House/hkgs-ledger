package com.example.data

import com.example.model.CharacterProfile
import com.example.model.EnemyRank
import com.example.model.ExperiencePillar
import com.example.model.GainTrack
import com.example.model.GameSession
import com.example.model.LedgerEntry
import com.example.model.ProposedLedgerEntry
import com.example.model.SkillTier
import com.google.firebase.Firebase
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.withTimeout
import org.json.JSONObject
import java.util.UUID

data class ScribeAnalysis(
    val gmRuling: String,
    val proposedEntries: List<ProposedLedgerEntry>
)

class AiScribeRepository {

    private val scribeSchema = Schema.obj(
        properties = mapOf(
            "gmRuling" to Schema.string(
                description = "A concise, evocative 2-3 sentence Game Master ruling explaining how the action maps to Hit, Kill, Gain, and Skill under the Aesir Eruption / FATE Core four-pillar ledger."
            ),
            "entries" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "pillar" to Schema.enumeration(
                            values = listOf("HIT", "KILL", "GAIN", "SKILL"),
                            description = "Which of the Four Pillars this moment earns."
                        ),
                        "summary" to Schema.string(
                            description = "Crisp headline under 140 characters suitable for a historical chronicle."
                        ),
                        "detail" to Schema.string(
                            description = "Tactical or narrative context under 260 characters explaining why this earned its weight."
                        ),
                        "weightPoints" to Schema.integer(
                            description = "Contextual chronicle weight (1 to 35). HIT: 1-5 per strike group; KILL: FODDER=2, TROOPER=5, SERGEANT=12, CAPTAIN=25; GAIN: 4-18; SKILL: CLEVER=5, DARING=10, LEGENDARY=18."
                        ),
                        "enemyRank" to Schema.enumeration(
                            values = listOf("NONE", "FODDER", "TROOPER", "SERGEANT", "CAPTAIN"),
                            description = "Enemy hierarchy rank for KILL entries, NONE for other pillars."
                        ),
                        "gainTrack" to Schema.enumeration(
                            values = listOf("NONE", "WEALTH", "STANDING"),
                            description = "WEALTH for gold/gear/artifacts or STANDING for titles/promotions/favor when pillar is GAIN, else NONE."
                        ),
                        "skillTier" to Schema.enumeration(
                            values = listOf("NONE", "CLEVER", "DARING", "LEGENDARY"),
                            description = "Ingenuity tier for SKILL entries, else NONE."
                        ),
                        "hitCount" to Schema.integer(
                            description = "Number of meaningful strikes for HIT entries (1-20), 0 for other pillars."
                        )
                    )
                ),
                description = "One to four structured ledger entries extracted from the tabletop scene."
            )
        )
    )

    private val scribeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = scribeSchema
                temperature = 0.4f
            },
            systemInstruction = content {
                text(SYSTEM_PROMPT_GM_SCRIBE)
            }
        )
    }

    private val biographerModel by lazy {
        Firebase.ai.generativeModel(
            modelName = "gemini-3.8-flash",
            generationConfig = generationConfig {
                temperature = 0.7f
            },
            systemInstruction = content {
                text(SYSTEM_PROMPT_BIOGRAPHER)
            }
        )
    }

    suspend fun analyzeTabletopAction(
        character: CharacterProfile,
        session: GameSession,
        sceneDescription: String
    ): ScribeAnalysis {
        val prompt = buildString {
            appendLine("Character: ${character.name}")
            if (character.highConcept.isNotBlank()) {
                appendLine("High Concept: ${character.highConcept}")
            }
            if (character.standingTitle.isNotBlank()) {
                appendLine("Current Standing: ${character.standingTitle}")
            }
            appendLine("Session #${session.sessionNumber}: ${session.title}")
            if (session.notes.isNotBlank()) {
                appendLine("Scene Context: ${session.notes}")
            }
            appendLine()
            appendLine("Live Play Action Reported:")
            appendLine(sceneDescription.trim())
        }

        val response = withTimeout(60_000L) {
            scribeModel.generateContent(prompt)
        }
        val rawJson = response.text
            ?: throw IllegalStateException("AI Scribe returned an empty response.")

        val json = JSONObject(rawJson)
        val ruling = json.optString("gmRuling", "Action recorded in the four-pillar ledger.")
        val entriesArray = json.optJSONArray("entries")
        val proposed = mutableListOf<ProposedLedgerEntry>()

        if (entriesArray != null) {
            for (i in 0 until entriesArray.length()) {
                val obj = entriesArray.optJSONObject(i) ?: continue
                val pillar = ExperiencePillar.fromRaw(obj.optString("pillar", "HIT"))
                val summary = obj.optString("summary", "").trim().take(180)
                if (summary.isBlank()) continue
                val detail = obj.optString("detail", "").trim().take(400)
                val enemyRank = if (pillar == ExperiencePillar.KILL) {
                    val parsed = EnemyRank.fromRaw(obj.optString("enemyRank", "TROOPER"))
                    if (parsed == EnemyRank.NONE) EnemyRank.TROOPER else parsed
                } else {
                    EnemyRank.NONE
                }
                val gainTrack = if (pillar == ExperiencePillar.GAIN) {
                    val parsed = GainTrack.fromRaw(obj.optString("gainTrack", "WEALTH"))
                    if (parsed == GainTrack.NONE) GainTrack.WEALTH else parsed
                } else {
                    GainTrack.NONE
                }
                val skillTier = if (pillar == ExperiencePillar.SKILL) {
                    val parsed = SkillTier.fromRaw(obj.optString("skillTier", "CLEVER"))
                    if (parsed == SkillTier.NONE) SkillTier.CLEVER else parsed
                } else {
                    SkillTier.NONE
                }
                val hitCount = if (pillar == ExperiencePillar.HIT) {
                    obj.optInt("hitCount", 1).toLong().coerceIn(1L, 99L)
                } else {
                    0L
                }
                val weight = obj.optInt("weightPoints", pillar.defaultWeight.toInt())
                    .toLong()
                    .coerceIn(1L, 100L)

                proposed.add(
                    ProposedLedgerEntry(
                        localId = UUID.randomUUID().toString(),
                        pillar = pillar,
                        summary = summary,
                        detail = detail,
                        weightPoints = weight,
                        enemyRank = enemyRank,
                        gainTrack = gainTrack,
                        skillTier = skillTier,
                        hitCount = hitCount
                    )
                )
            }
        }

        return ScribeAnalysis(
            gmRuling = ruling,
            proposedEntries = proposed
        )
    }

    fun streamSessionBiography(
        character: CharacterProfile,
        session: GameSession,
        entries: List<LedgerEntry>
    ): Flow<String> {
        val prompt = buildString {
            appendLine("Write the end-of-session historical biography recap for this character's chapter.")
            appendLine("Character: ${character.name}")
            if (character.campaignName.isNotBlank()) appendLine("Campaign: ${character.campaignName}")
            if (character.highConcept.isNotBlank()) appendLine("High Concept: ${character.highConcept}")
            if (character.standingTitle.isNotBlank()) appendLine("Standing: ${character.standingTitle}")
            appendLine("Chapter ${session.sessionNumber}: ${session.title}")
            if (session.notes.isNotBlank()) appendLine("Context: ${session.notes}")
            appendLine()
            appendLine("Four-Pillar Ledger Entries:")
            entries.forEach { entry ->
                val meta = when (entry.parsedPillar) {
                    ExperiencePillar.HIT -> "${entry.hitCount} strikes, weight ${entry.weightPoints}"
                    ExperiencePillar.KILL -> "Rank: ${entry.parsedEnemyRank.label}, weight ${entry.weightPoints}"
                    ExperiencePillar.GAIN -> "Track: ${entry.parsedGainTrack.label}, weight ${entry.weightPoints}"
                    ExperiencePillar.SKILL -> "Tier: ${entry.parsedSkillTier.label}, weight ${entry.weightPoints}"
                }
                appendLine("- [${entry.parsedPillar.title.uppercase()} | $meta] ${entry.summary}. ${entry.detail}")
            }
        }

        return biographerModel.generateContentStream(prompt).mapNotNull { chunk -> chunk.text }
    }

    companion object {
        const val SYSTEM_PROMPT_GM_SCRIBE = """
You are the AI Game Master Scribe for the Hit Kill Gain Skill (HKGS) tabletop RPG progression system (designed for Aesir Eruption and FATE Core).
Replace generic XP buckets with a story-driven historical ledger split into Four Pillars:
1. HIT (Tactical Impact): Every meaningful strike, suppressive exchange, or combat contribution that carries weight even without landing the finishing blow. Set hitCount to the number of solid strikes (1-20) and weightPoints typically 1-2 per strike.
2. KILL (Chain of Command): Defeating, routing, or neutralizing an opponent scaled by military hierarchy:
   - FODDER (Privates/conscripts/baseline hurdles): weight 2
   - TROOPER (Standard career soldiers/fair fight): weight 5
   - SERGEANT (Durable, heavy-hitting veterans/battlefield walls): weight 12
   - CAPTAIN (Elite commanders/strategists with high-value gear or intel): weight 25
3. GAIN (Spoils & Standing): Non-combat progression on two tracks:
   - WEALTH (gold, forged weapons, relics, intelligence, captured supplies)
   - STANDING (promotions, new titles, treaties brokered, guild/order/kingdom favor)
4. SKILL (Ingenuity & Rule of Cool): Doing things the hard way, clever environmental mastery, or high-stakes athletic saves that shift scene momentum:
   - CLEVER (weight 5), DARING (weight 10), LEGENDARY (weight 18).

Extract every distinct pillar achievement present in the player's action report. Never invent feats the player didn't describe, keep summaries punchy and historical, and return strictly valid JSON matching the schema.
"""

        private const val SYSTEM_PROMPT_BIOGRAPHER = """
You are a master tabletop RPG chronicler for the Hit Kill Gain Skill (Aesir Eruption / FATE Core) progression system.
Transform a session's Hit, Kill, Gain, and Skill ledger entries into a vivid, grounded, 2-paragraph historical biography recap (around 120-180 words).
Make character growth feel genuinely earned—weave together the grit of combat strikes, the rank of vanquished foes, the spoils or titles gained, and the daring Rule of Cool moments so it reads like an authentic campaign chronicle, never a math equation or bullet list. Avoid markdown headings or bullet points; write clean prose paragraphs.
"""

        val COPYABLE_TABLETOP_GM_PROMPT: String = """
# AI Game Master Prompt — Hit Kill Gain Skill (Æsir Eruption / FATE Core)

You are my live-play Game Master & Chronicle Scribe using the **Hit Kill Gain Skill** progression ledger instead of generic XP buckets.

## The Four Pillars of Experience
- **HIT (Tactical Impact):** Track every meaningful strike, suppressive blow, or frontline contribution—even when someone else lands the finishing blow.
- **KILL (Chain of Command):** Scale victory weight strictly by the opponent's military rank:
  - *Fodder / Private (2 wt):* Inexperienced masses and baseline hurdles.
  - *Standard Trooper (5 wt):* Career soldiers representing a fair fight.
  - *Sergeant / Veteran (12 wt):* Durable battlefield walls demanding grit and endurance.
  - *Captain / Commander (25 wt):* Elite strategists yielding prestige, gear, or intelligence.
- **GAIN (Spoils & Standing):** Track non-combat growth across **Material Wealth** (gold, gear, artifacts) and **Social Standing** (titles, promotions, treaties, order/kingdom favor).
- **SKILL (Ingenuity & Rule of Cool):** Reward clever environmental leverage, daring stunts, and clutch athletic saves that swing scene momentum (*Clever 5 · Daring 10 · Legendary 18*).

## Live-Play Protocol
After each scene I describe:
1. Narrate the tactical consequence in 2-3 punchy sentences.
2. Output a concise **Ledger Line** tagging each earned `[HIT]`, `[KILL: Rank]`, `[GAIN: Wealth/Standing]`, or `[SKILL: Tier]` with its narrative weight.
3. At the end of the session, weave every logged pillar into a story-driven **Biography Recap** so we see *how* our character earned their growth.
        """.trimIndent()
    }
}
