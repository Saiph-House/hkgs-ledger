package com.example.ui.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AiScribeRepository
import com.example.data.LedgerRepository
import com.example.model.CharacterProfile
import com.example.model.EnemyRank
import com.example.model.EntrySource
import com.example.model.ExperiencePillar
import com.example.model.GainTrack
import com.example.model.GameSession
import com.example.model.LedgerEntry
import com.example.model.ProposedLedgerEntry
import com.example.model.ScribeTurn
import com.example.model.SessionStatus
import com.example.model.SkillTier
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeout
import java.util.UUID

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface BiographyState {
    data object Idle : BiographyState
    data object Loading : BiographyState
    data class Streaming(val text: String) : BiographyState
    data class Saved(val text: String) : BiographyState
    data class Error(val message: String) : BiographyState
}

sealed interface ScribeUiState {
    data object Idle : ScribeUiState
    data object Analyzing : ScribeUiState
    data class Error(val message: String) : ScribeUiState
}

data class HkgsDashboardData(
    val characters: List<CharacterProfile>,
    val activeCharacter: CharacterProfile?,
    val characterSessions: List<GameSession>,
    val activeSession: GameSession?,
    val sessionEntries: List<LedgerEntry>,
    val characterEntries: List<LedgerEntry>
)

class LedgerViewModel(
    private val ledgerRepository: LedgerRepository,
    private val aiScribeRepository: AiScribeRepository,
    private val currentUserId: String
) : ViewModel() {

    private val selectedCharacterId = MutableStateFlow<String?>(null)
    private val selectedSessionId = MutableStateFlow<String?>(null)

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _biographyState = MutableStateFlow<BiographyState>(BiographyState.Idle)
    val biographyState: StateFlow<BiographyState> = _biographyState.asStateFlow()

    private val _scribeState = MutableStateFlow<ScribeUiState>(ScribeUiState.Idle)
    val scribeState: StateFlow<ScribeUiState> = _scribeState.asStateFlow()

    private val _scribeTurns = MutableStateFlow<List<ScribeTurn>>(emptyList())
    val scribeTurns: StateFlow<List<ScribeTurn>> = _scribeTurns.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    val dashboardState: StateFlow<UiState<HkgsDashboardData>> = combine(
        ledgerRepository.observeCharacters(currentUserId),
        ledgerRepository.observeSessions(currentUserId),
        ledgerRepository.observeLedgerEntries(currentUserId),
        selectedCharacterId,
        selectedSessionId
    ) { characters, sessions, entries, chosenCharId, chosenSessId ->
        val activeChar = characters.firstOrNull { it.id == chosenCharId } ?: characters.firstOrNull()
        val charSessions = if (activeChar != null) {
            sessions.filter { it.characterId == activeChar.id }
        } else {
            emptyList()
        }
        val activeSess = charSessions.firstOrNull { it.id == chosenSessId }
            ?: charSessions.firstOrNull { it.parsedStatus == SessionStatus.ACTIVE }
            ?: charSessions.firstOrNull()

        val charEntries = if (activeChar != null) {
            entries.filter { it.characterId == activeChar.id }
        } else {
            emptyList()
        }
        val sessEntries = if (activeSess != null) {
            charEntries.filter { it.sessionId == activeSess.id }
        } else {
            emptyList()
        }

        HkgsDashboardData(
            characters = characters,
            activeCharacter = activeChar,
            characterSessions = charSessions,
            activeSession = activeSess,
            sessionEntries = sessEntries,
            characterEntries = charEntries
        )
    }
        .map<HkgsDashboardData, UiState<HkgsDashboardData>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing HKGS ledger", rootError)
            emit(UiState.Error(rootError.message ?: "Failed to sync chronicle ledger."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun selectCharacter(characterId: String) {
        selectedCharacterId.value = characterId
        selectedSessionId.value = null
        _biographyState.value = BiographyState.Idle
    }

    fun selectSession(sessionId: String) {
        selectedSessionId.value = sessionId
        _biographyState.value = BiographyState.Idle
    }

    fun createCharacterWithOpeningSession(
        name: String,
        archetype: String,
        campaignName: String,
        highConcept: String,
        troubleAspect: String,
        standingTitle: String,
        spoilsSummary: String,
        bioNotes: String,
        openingSessionTitle: String
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val charResult = ledgerRepository.createCharacter(
                userId = currentUserId,
                name = name,
                archetype = archetype,
                campaignName = campaignName,
                highConcept = highConcept,
                troubleAspect = troubleAspect,
                standingTitle = standingTitle,
                spoilsSummary = spoilsSummary,
                bioNotes = bioNotes
            )
            charResult.onSuccess { newCharId ->
                selectedCharacterId.value = newCharId
                val sessionTitle = openingSessionTitle.trim().ifBlank { "Session I: First Blood & Oaths" }
                val sessResult = ledgerRepository.createSession(
                    userId = currentUserId,
                    characterId = newCharId,
                    sessionNumber = 1L,
                    title = sessionTitle,
                    notes = ""
                )
                sessResult.onSuccess { newSessId ->
                    selectedSessionId.value = newSessId
                    _snackbarMessage.value = "Chronicle forged for ${name.trim()}."
                }.onFailure { err ->
                    _snackbarMessage.value = err.localizedMessage ?: "Character created, but session setup failed."
                }
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not create character."
            }
            _isMutating.value = false
        }
    }

    fun updateCharacter(
        characterId: String,
        name: String,
        archetype: String,
        campaignName: String,
        highConcept: String,
        troubleAspect: String,
        standingTitle: String,
        spoilsSummary: String,
        bioNotes: String
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = ledgerRepository.updateCharacter(
                userId = currentUserId,
                characterId = characterId,
                name = name,
                archetype = archetype,
                campaignName = campaignName,
                highConcept = highConcept,
                troubleAspect = troubleAspect,
                standingTitle = standingTitle,
                spoilsSummary = spoilsSummary,
                bioNotes = bioNotes
            )
            result.onSuccess {
                _snackbarMessage.value = "Character sheet updated."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update character."
            }
            _isMutating.value = false
        }
    }

    fun adjustColumnValue(
        character: CharacterProfile,
        pillar: ExperiencePillar,
        delta: Long
    ) {
        val nextHit = if (pillar == ExperiencePillar.HIT) (character.hitValue + delta).coerceIn(0L, 99999L) else character.hitValue
        val nextKill = if (pillar == ExperiencePillar.KILL) (character.killValue + delta).coerceIn(0L, 99999L) else character.killValue
        val nextGain = if (pillar == ExperiencePillar.GAIN) (character.gainValue + delta).coerceIn(0L, 99999L) else character.gainValue
        val nextSkill = if (pillar == ExperiencePillar.SKILL) (character.skillValue + delta).coerceIn(0L, 99999L) else character.skillValue
        persistCharacterColumns(
            character = character,
            hitValue = nextHit,
            killValue = nextKill,
            gainValue = nextGain,
            skillValue = nextSkill
        )
    }

    fun setColumnValue(
        character: CharacterProfile,
        pillar: ExperiencePillar,
        newValue: Long
    ) {
        val safe = newValue.coerceIn(0L, 99999L)
        persistCharacterColumns(
            character = character,
            hitValue = if (pillar == ExperiencePillar.HIT) safe else character.hitValue,
            killValue = if (pillar == ExperiencePillar.KILL) safe else character.killValue,
            gainValue = if (pillar == ExperiencePillar.GAIN) safe else character.gainValue,
            skillValue = if (pillar == ExperiencePillar.SKILL) safe else character.skillValue
        )
    }

    fun adjustEnemyRankKill(
        character: CharacterProfile,
        rank: EnemyRank,
        delta: Long
    ) {
        if (rank == EnemyRank.NONE || delta == 0L) return
        val currentRankCount = character.rankKillsFor(rank)
        val nextRankCount = (currentRankCount + delta).coerceIn(0L, 99999L)
        val effectiveDelta = nextRankCount - currentRankCount
        if (effectiveDelta == 0L) return

        val killWeightDelta = effectiveDelta * rank.recommendedWeight
        persistCharacterColumns(
            character = character,
            killValue = (character.killValue + killWeightDelta).coerceIn(0L, 99999L),
            fodderKills = if (rank == EnemyRank.FODDER) nextRankCount else character.fodderKills,
            trooperKills = if (rank == EnemyRank.TROOPER) nextRankCount else character.trooperKills,
            sergeantKills = if (rank == EnemyRank.SERGEANT) nextRankCount else character.sergeantKills,
            captainKills = if (rank == EnemyRank.CAPTAIN) nextRankCount else character.captainKills
        )
    }

    fun adjustGainTrackValue(
        character: CharacterProfile,
        track: GainTrack,
        delta: Long
    ) {
        if (track == GainTrack.NONE || delta == 0L) return
        val currentTrackVal = if (track == GainTrack.WEALTH) character.wealthGain else character.standingGain
        val nextTrackVal = (currentTrackVal + delta).coerceIn(0L, 99999L)
        val effectiveDelta = nextTrackVal - currentTrackVal
        if (effectiveDelta == 0L) return

        persistCharacterColumns(
            character = character,
            gainValue = (character.gainValue + effectiveDelta).coerceIn(0L, 99999L),
            wealthGain = if (track == GainTrack.WEALTH) nextTrackVal else character.wealthGain,
            standingGain = if (track == GainTrack.STANDING) nextTrackVal else character.standingGain
        )
    }

    private fun persistCharacterColumns(
        character: CharacterProfile,
        hitValue: Long = character.hitValue,
        killValue: Long = character.killValue,
        gainValue: Long = character.gainValue,
        skillValue: Long = character.skillValue,
        fodderKills: Long = character.fodderKills,
        trooperKills: Long = character.trooperKills,
        sergeantKills: Long = character.sergeantKills,
        captainKills: Long = character.captainKills,
        wealthGain: Long = character.wealthGain,
        standingGain: Long = character.standingGain
    ) {
        viewModelScope.launch {
            val res = ledgerRepository.updateCharacterColumns(
                userId = currentUserId,
                characterId = character.id,
                hitValue = hitValue,
                killValue = killValue,
                gainValue = gainValue,
                skillValue = skillValue,
                fodderKills = fodderKills,
                trooperKills = trooperKills,
                sergeantKills = sergeantKills,
                captainKills = captainKills,
                wealthGain = wealthGain,
                standingGain = standingGain
            )
            res.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update column value."
            }
        }
    }

    private suspend fun applyEntryDeltaToCharacter(
        characterId: String,
        pillar: ExperiencePillar,
        weightPoints: Long,
        enemyRank: EnemyRank,
        gainTrack: GainTrack
    ) {
        val currentChar = (dashboardState.value as? UiState.Success)
            ?.data?.characters?.firstOrNull { it.id == characterId } ?: return
        ledgerRepository.updateCharacterColumns(
            userId = currentUserId,
            characterId = currentChar.id,
            hitValue = if (pillar == ExperiencePillar.HIT) (currentChar.hitValue + weightPoints).coerceIn(0L, 99999L) else currentChar.hitValue,
            killValue = if (pillar == ExperiencePillar.KILL) (currentChar.killValue + weightPoints).coerceIn(0L, 99999L) else currentChar.killValue,
            gainValue = if (pillar == ExperiencePillar.GAIN) (currentChar.gainValue + weightPoints).coerceIn(0L, 99999L) else currentChar.gainValue,
            skillValue = if (pillar == ExperiencePillar.SKILL) (currentChar.skillValue + weightPoints).coerceIn(0L, 99999L) else currentChar.skillValue,
            fodderKills = if (pillar == ExperiencePillar.KILL && enemyRank == EnemyRank.FODDER) (currentChar.fodderKills + 1L).coerceIn(0L, 99999L) else currentChar.fodderKills,
            trooperKills = if (pillar == ExperiencePillar.KILL && enemyRank == EnemyRank.TROOPER) (currentChar.trooperKills + 1L).coerceIn(0L, 99999L) else currentChar.trooperKills,
            sergeantKills = if (pillar == ExperiencePillar.KILL && enemyRank == EnemyRank.SERGEANT) (currentChar.sergeantKills + 1L).coerceIn(0L, 99999L) else currentChar.sergeantKills,
            captainKills = if (pillar == ExperiencePillar.KILL && enemyRank == EnemyRank.CAPTAIN) (currentChar.captainKills + 1L).coerceIn(0L, 99999L) else currentChar.captainKills,
            wealthGain = if (pillar == ExperiencePillar.GAIN && gainTrack == GainTrack.WEALTH) (currentChar.wealthGain + weightPoints).coerceIn(0L, 99999L) else currentChar.wealthGain,
            standingGain = if (pillar == ExperiencePillar.GAIN && gainTrack == GainTrack.STANDING) (currentChar.standingGain + weightPoints).coerceIn(0L, 99999L) else currentChar.standingGain
        )
    }

    fun deleteCharacter(characterId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = ledgerRepository.deleteCharacter(currentUserId, characterId)
            result.onSuccess {
                if (selectedCharacterId.value == characterId) {
                    selectedCharacterId.value = null
                    selectedSessionId.value = null
                }
                _snackbarMessage.value = "Character removed from roster."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to remove character."
            }
            _isMutating.value = false
        }
    }

    fun createSession(
        characterId: String,
        nextSessionNumber: Long,
        title: String,
        notes: String
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = ledgerRepository.createSession(
                userId = currentUserId,
                characterId = characterId,
                sessionNumber = nextSessionNumber,
                title = title,
                notes = notes
            )
            result.onSuccess { newSessId ->
                selectedSessionId.value = newSessId
                _biographyState.value = BiographyState.Idle
                _snackbarMessage.value = "Opened Chapter #$nextSessionNumber: ${title.trim()}"
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to create session."
            }
            _isMutating.value = false
        }
    }

    fun sealSession(sessionId: String, finalBiography: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = ledgerRepository.sealSession(currentUserId, sessionId, finalBiography)
            result.onSuccess {
                _snackbarMessage.value = "Session chapter sealed in the chronicle."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not seal session."
            }
            _isMutating.value = false
        }
    }

    fun deleteSession(sessionId: String) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = ledgerRepository.deleteSession(currentUserId, sessionId)
            result.onSuccess {
                if (selectedSessionId.value == sessionId) {
                    selectedSessionId.value = null
                }
                _snackbarMessage.value = "Session removed."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not delete session."
            }
            _isMutating.value = false
        }
    }

    fun logEntry(
        characterId: String,
        sessionId: String,
        pillar: ExperiencePillar,
        summary: String,
        detail: String,
        weightPoints: Long,
        enemyRank: EnemyRank = EnemyRank.NONE,
        gainTrack: GainTrack = GainTrack.NONE,
        skillTier: SkillTier = SkillTier.NONE,
        hitCount: Long = 0L,
        source: EntrySource = EntrySource.MANUAL
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = ledgerRepository.addLedgerEntry(
                userId = currentUserId,
                characterId = characterId,
                sessionId = sessionId,
                pillar = pillar,
                summary = summary,
                detail = detail,
                weightPoints = weightPoints,
                enemyRank = enemyRank,
                gainTrack = gainTrack,
                skillTier = skillTier,
                hitCount = hitCount,
                source = source
            )
            result.onSuccess {
                applyEntryDeltaToCharacter(characterId, pillar, weightPoints, enemyRank, gainTrack)
                _snackbarMessage.value = "+$weightPoints ${pillar.title} recorded in ledger & column."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to record ledger entry."
            }
            _isMutating.value = false
        }
    }

    fun updateEntry(
        entryId: String,
        pillar: ExperiencePillar,
        summary: String,
        detail: String,
        weightPoints: Long,
        enemyRank: EnemyRank,
        gainTrack: GainTrack,
        skillTier: SkillTier,
        hitCount: Long
    ) {
        viewModelScope.launch {
            _isMutating.value = true
            val result = ledgerRepository.updateLedgerEntry(
                userId = currentUserId,
                entryId = entryId,
                pillar = pillar,
                summary = summary,
                detail = detail,
                weightPoints = weightPoints,
                enemyRank = enemyRank,
                gainTrack = gainTrack,
                skillTier = skillTier,
                hitCount = hitCount
            )
            result.onSuccess {
                _snackbarMessage.value = "Ledger entry updated."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to update entry."
            }
            _isMutating.value = false
        }
    }

    fun deleteEntry(entryId: String) {
        viewModelScope.launch {
            val result = ledgerRepository.deleteLedgerEntry(currentUserId, entryId)
            result.onSuccess {
                _snackbarMessage.value = "Entry struck from ledger."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Could not delete entry."
            }
        }
    }

    // --- FIREBASE AI LOGIC: LIVE PLAY AI GM SCRIBE ---

    fun analyzeSceneWithScribe(
        character: CharacterProfile,
        session: GameSession,
        sceneText: String
    ) {
        val trimmed = sceneText.trim()
        if (trimmed.isEmpty()) return

        viewModelScope.launch {
            _scribeState.value = ScribeUiState.Analyzing
            try {
                val analysis = aiScribeRepository.analyzeTabletopAction(
                    character = character,
                    session = session,
                    sceneDescription = trimmed
                )
                val newTurn = ScribeTurn(
                    id = UUID.randomUUID().toString(),
                    playerPrompt = trimmed,
                    gmRuling = analysis.gmRuling,
                    proposedEntries = analysis.proposedEntries
                )
                _scribeTurns.update { listOf(newTurn) + it }
                _scribeState.value = ScribeUiState.Idle
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "AI Scribe timed out", e)
                _scribeState.value = ScribeUiState.Error(
                    "The AI Scribe timed out after 60 seconds. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI Scribe analysis failed", e)
                _scribeState.value = ScribeUiState.Error(
                    e.localizedMessage ?: "AI Scribe could not analyze the scene."
                )
            }
        }
    }

    fun recordProposedEntry(
        characterId: String,
        sessionId: String,
        turnId: String,
        proposed: ProposedLedgerEntry
    ) {
        if (proposed.recorded) return
        viewModelScope.launch {
            val result = ledgerRepository.addLedgerEntry(
                userId = currentUserId,
                characterId = characterId,
                sessionId = sessionId,
                pillar = proposed.pillar,
                summary = proposed.summary,
                detail = proposed.detail,
                weightPoints = proposed.weightPoints,
                enemyRank = proposed.enemyRank,
                gainTrack = proposed.gainTrack,
                skillTier = proposed.skillTier,
                hitCount = proposed.hitCount,
                source = EntrySource.AI_SCRIBE
            )
            result.onSuccess {
                applyEntryDeltaToCharacter(
                    characterId,
                    proposed.pillar,
                    proposed.weightPoints,
                    proposed.enemyRank,
                    proposed.gainTrack
                )
                markProposedRecorded(turnId, setOf(proposed.localId))
                _snackbarMessage.value = "Recorded +${proposed.weightPoints} ${proposed.pillar.title} to ledger & column."
            }.onFailure { err ->
                _snackbarMessage.value = err.localizedMessage ?: "Failed to record proposed entry."
            }
        }
    }

    fun recordAllProposedEntries(
        characterId: String,
        sessionId: String,
        turn: ScribeTurn
    ) {
        val pending = turn.proposedEntries.filter { !it.recorded }
        if (pending.isEmpty()) return
        viewModelScope.launch {
            val recordedIds = mutableSetOf<String>()
            var lastError: Throwable? = null
            var deltaHit = 0L
            var deltaKill = 0L
            var deltaGain = 0L
            var deltaSkill = 0L
            var deltaFodder = 0L
            var deltaTrooper = 0L
            var deltaSergeant = 0L
            var deltaCaptain = 0L
            var deltaWealth = 0L
            var deltaStanding = 0L

            for (item in pending) {
                val res = ledgerRepository.addLedgerEntry(
                    userId = currentUserId,
                    characterId = characterId,
                    sessionId = sessionId,
                    pillar = item.pillar,
                    summary = item.summary,
                    detail = item.detail,
                    weightPoints = item.weightPoints,
                    enemyRank = item.enemyRank,
                    gainTrack = item.gainTrack,
                    skillTier = item.skillTier,
                    hitCount = item.hitCount,
                    source = EntrySource.AI_SCRIBE
                )
                res.onSuccess {
                    recordedIds.add(item.localId)
                    when (item.pillar) {
                        ExperiencePillar.HIT -> deltaHit += item.weightPoints
                        ExperiencePillar.KILL -> {
                            deltaKill += item.weightPoints
                            when (item.enemyRank) {
                                EnemyRank.FODDER -> deltaFodder += 1L
                                EnemyRank.TROOPER -> deltaTrooper += 1L
                                EnemyRank.SERGEANT -> deltaSergeant += 1L
                                EnemyRank.CAPTAIN -> deltaCaptain += 1L
                                EnemyRank.NONE -> Unit
                            }
                        }
                        ExperiencePillar.GAIN -> {
                            deltaGain += item.weightPoints
                            if (item.gainTrack == GainTrack.WEALTH) deltaWealth += item.weightPoints
                            if (item.gainTrack == GainTrack.STANDING) deltaStanding += item.weightPoints
                        }
                        ExperiencePillar.SKILL -> deltaSkill += item.weightPoints
                    }
                }.onFailure { lastError = it }
            }
            if (recordedIds.isNotEmpty()) {
                val currentChar = (dashboardState.value as? UiState.Success)
                    ?.data?.characters?.firstOrNull { it.id == characterId }
                if (currentChar != null) {
                    ledgerRepository.updateCharacterColumns(
                        userId = currentUserId,
                        characterId = currentChar.id,
                        hitValue = (currentChar.hitValue + deltaHit).coerceIn(0L, 99999L),
                        killValue = (currentChar.killValue + deltaKill).coerceIn(0L, 99999L),
                        gainValue = (currentChar.gainValue + deltaGain).coerceIn(0L, 99999L),
                        skillValue = (currentChar.skillValue + deltaSkill).coerceIn(0L, 99999L),
                        fodderKills = (currentChar.fodderKills + deltaFodder).coerceIn(0L, 99999L),
                        trooperKills = (currentChar.trooperKills + deltaTrooper).coerceIn(0L, 99999L),
                        sergeantKills = (currentChar.sergeantKills + deltaSergeant).coerceIn(0L, 99999L),
                        captainKills = (currentChar.captainKills + deltaCaptain).coerceIn(0L, 99999L),
                        wealthGain = (currentChar.wealthGain + deltaWealth).coerceIn(0L, 99999L),
                        standingGain = (currentChar.standingGain + deltaStanding).coerceIn(0L, 99999L)
                    )
                }
                markProposedRecorded(turn.id, recordedIds)
                _snackbarMessage.value = "Recorded ${recordedIds.size} entries to ledger & character columns."
            } else if (lastError != null) {
                _snackbarMessage.value = lastError?.localizedMessage ?: "Failed to record entries."
            }
        }
    }

    private fun markProposedRecorded(turnId: String, localIds: Set<String>) {
        _scribeTurns.update { turns ->
            turns.map { turn ->
                if (turn.id != turnId) turn
                else turn.copy(
                    proposedEntries = turn.proposedEntries.map { entry ->
                        if (entry.localId in localIds) entry.copy(recorded = true) else entry
                    }
                )
            }
        }
    }

    fun dismissScribeError() {
        _scribeState.value = ScribeUiState.Idle
    }

    // --- FIREBASE AI LOGIC: STREAMING END-OF-SESSION BIOGRAPHER ---

    fun weaveSessionBiography(
        character: CharacterProfile,
        session: GameSession,
        entries: List<LedgerEntry>
    ) {
        if (entries.isEmpty()) {
            _snackbarMessage.value = "Log at least one Hit, Kill, Gain, or Skill entry first."
            return
        }
        viewModelScope.launch {
            _biographyState.value = BiographyState.Loading
            val accumulated = StringBuilder()
            try {
                withTimeout(60_000L) {
                    aiScribeRepository.streamSessionBiography(character, session, entries)
                        .collect { chunk ->
                            accumulated.append(chunk)
                            _biographyState.value = BiographyState.Streaming(accumulated.toString())
                        }
                }
                val finalBio = accumulated.toString().trim()
                if (finalBio.isNotEmpty()) {
                    if (session.parsedStatus == SessionStatus.ACTIVE) {
                        val saveRes = ledgerRepository.updateSessionBiography(
                            userId = currentUserId,
                            sessionId = session.id,
                            biographyRecap = finalBio
                        )
                        saveRes.onSuccess {
                            _biographyState.value = BiographyState.Saved(finalBio)
                            _snackbarMessage.value = "Session biography woven and saved."
                        }.onFailure { err ->
                            _biographyState.value = BiographyState.Error(
                                err.localizedMessage ?: "Biography generated, but saving failed."
                            )
                        }
                    } else {
                        _biographyState.value = BiographyState.Saved(finalBio)
                    }
                } else {
                    _biographyState.value = BiographyState.Error("Biographer returned an empty narrative.")
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Biography generation timed out", e)
                _biographyState.value = BiographyState.Error(
                    "Biography weaving timed out after 60 seconds. Please retry."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Biography generation failed", e)
                _biographyState.value = BiographyState.Error(
                    e.localizedMessage ?: "Failed to weave session biography."
                )
            }
        }
    }

    private companion object {
        const val TAG = "LedgerVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
