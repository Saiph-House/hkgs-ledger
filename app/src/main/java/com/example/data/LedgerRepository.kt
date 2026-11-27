package com.example.data

import android.content.Context
import com.example.R
import com.example.firebase.OperationType
import com.example.firebase.handleFirestoreError
import com.example.model.CharacterProfile
import com.example.model.EnemyRank
import com.example.model.EntrySource
import com.example.model.ExperiencePillar
import com.example.model.GainTrack
import com.example.model.GameSession
import com.example.model.LedgerEntry
import com.example.model.SessionStatus
import com.example.model.SkillTier
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

class LedgerRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUserId: String): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        check(uid == expectedUserId) { "Signed-in user changed; refusing cross-user operation." }
        return uid
    }

    private fun charactersRef(uid: String) =
        db.collection("users").document(uid).collection("characters")

    private fun sessionsRef(uid: String) =
        db.collection("users").document(uid).collection("sessions")

    private fun entriesRef(uid: String) =
        db.collection("users").document(uid).collection("ledgerEntries")

    // --- REALTIME OBSERVERS ---

    fun observeCharacters(userId: String): Flow<List<CharacterProfile>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/characters"
        emitAll(
            charactersRef(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        CharacterProfile::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.updatedAt ?: it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, path)
                    throw error
                }
        )
    }

    fun observeSessions(userId: String): Flow<List<GameSession>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/sessions"
        emitAll(
            sessionsRef(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        GameSession::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedWith(
                        compareByDescending<GameSession> { it.sessionNumber }
                            .thenByDescending { it.createdAt ?: Timestamp(0, 0) }
                    )
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, path)
                    throw error
                }
        )
    }

    fun observeLedgerEntries(userId: String): Flow<List<LedgerEntry>> = flow {
        require(userId.isNotBlank()) { "User ID must not be blank" }
        val path = "users/$userId/ledgerEntries"
        emitAll(
            entriesRef(userId)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(
                        LedgerEntry::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE
                    ).sortedByDescending { it.createdAt ?: Timestamp(0, 0) }
                }
                .catch { error ->
                    logStreamErrorIfSignedIn(error, userId, path)
                    throw error
                }
        )
    }

    private fun logStreamErrorIfSignedIn(error: Throwable, userId: String, path: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) return
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == userId) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
        }
    }

    // --- CHARACTER MUTATIONS ---

    suspend fun createCharacter(
        userId: String,
        name: String,
        archetype: String,
        campaignName: String,
        highConcept: String,
        troubleAspect: String,
        standingTitle: String,
        spoilsSummary: String,
        bioNotes: String
    ): Result<String> {
        var docPath = "users/$userId/characters"
        return try {
            val uid = requireUserId(userId)
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Character name is required." }

            val docRef = charactersRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "name" to cleanName,
                "archetype" to archetype.trim().take(60),
                "campaignName" to campaignName.trim().take(80),
                "highConcept" to highConcept.trim().take(120),
                "troubleAspect" to troubleAspect.trim().take(120),
                "standingTitle" to standingTitle.trim().take(80),
                "spoilsSummary" to spoilsSummary.trim().take(160),
                "bioNotes" to bioNotes.trim().take(1000),
                "hitValue" to 0L,
                "killValue" to 0L,
                "gainValue" to 0L,
                "skillValue" to 0L,
                "fodderKills" to 0L,
                "trooperKills" to 0L,
                "sergeantKills" to 0L,
                "captainKills" to 0L,
                "wealthGain" to 0L,
                "standingGain" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCharacter(
        userId: String,
        characterId: String,
        name: String,
        archetype: String,
        campaignName: String,
        highConcept: String,
        troubleAspect: String,
        standingTitle: String,
        spoilsSummary: String,
        bioNotes: String
    ): Result<Unit> {
        val docPath = "users/$userId/characters/$characterId"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID cannot be blank." }
            val cleanName = name.trim().take(60)
            require(cleanName.isNotEmpty()) { "Character name is required." }

            charactersRef(uid).document(characterId).update(
                mapOf(
                    "name" to cleanName,
                    "archetype" to archetype.trim().take(60),
                    "campaignName" to campaignName.trim().take(80),
                    "highConcept" to highConcept.trim().take(120),
                    "troubleAspect" to troubleAspect.trim().take(120),
                    "standingTitle" to standingTitle.trim().take(80),
                    "spoilsSummary" to spoilsSummary.trim().take(160),
                    "bioNotes" to bioNotes.trim().take(1000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateCharacterColumns(
        userId: String,
        characterId: String,
        hitValue: Long,
        killValue: Long,
        gainValue: Long,
        skillValue: Long,
        fodderKills: Long,
        trooperKills: Long,
        sergeantKills: Long,
        captainKills: Long,
        wealthGain: Long,
        standingGain: Long
    ): Result<Unit> {
        val docPath = "users/$userId/characters/$characterId"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID cannot be blank." }

            charactersRef(uid).document(characterId).update(
                mapOf(
                    "hitValue" to hitValue.coerceIn(0L, 99999L),
                    "killValue" to killValue.coerceIn(0L, 99999L),
                    "gainValue" to gainValue.coerceIn(0L, 99999L),
                    "skillValue" to skillValue.coerceIn(0L, 99999L),
                    "fodderKills" to fodderKills.coerceIn(0L, 99999L),
                    "trooperKills" to trooperKills.coerceIn(0L, 99999L),
                    "sergeantKills" to sergeantKills.coerceIn(0L, 99999L),
                    "captainKills" to captainKills.coerceIn(0L, 99999L),
                    "wealthGain" to wealthGain.coerceIn(0L, 99999L),
                    "standingGain" to standingGain.coerceIn(0L, 99999L),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteCharacter(userId: String, characterId: String): Result<Unit> {
        val docPath = "users/$userId/characters/$characterId"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID cannot be blank." }
            charactersRef(uid).document(characterId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- SESSION MUTATIONS ---

    suspend fun createSession(
        userId: String,
        characterId: String,
        sessionNumber: Long,
        title: String,
        notes: String
    ): Result<String> {
        var docPath = "users/$userId/sessions"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID is required." }
            val cleanTitle = title.trim().take(100)
            require(cleanTitle.isNotEmpty()) { "Session title is required." }
            val safeNumber = sessionNumber.coerceIn(1L, 9999L)

            val docRef = sessionsRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "characterId" to characterId,
                "sessionNumber" to safeNumber,
                "title" to cleanTitle,
                "notes" to notes.trim().take(500),
                "biographyRecap" to "",
                "status" to SessionStatus.ACTIVE.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateSessionBiography(
        userId: String,
        sessionId: String,
        biographyRecap: String
    ): Result<Unit> {
        val docPath = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank()) { "Session ID is required." }
            sessionsRef(uid).document(sessionId).update(
                mapOf(
                    "biographyRecap" to biographyRecap.trim().take(4000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun sealSession(
        userId: String,
        sessionId: String,
        finalBiography: String
    ): Result<Unit> {
        val docPath = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank()) { "Session ID is required." }
            sessionsRef(uid).document(sessionId).update(
                mapOf(
                    "status" to SessionStatus.ARCHIVED.name,
                    "biographyRecap" to finalBiography.trim().take(4000),
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteSession(userId: String, sessionId: String): Result<Unit> {
        val docPath = "users/$userId/sessions/$sessionId"
        return try {
            val uid = requireUserId(userId)
            require(sessionId.isNotBlank()) { "Session ID cannot be blank." }
            sessionsRef(uid).document(sessionId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }

    // --- LEDGER ENTRY MUTATIONS ---

    suspend fun addLedgerEntry(
        userId: String,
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
    ): Result<String> {
        var docPath = "users/$userId/ledgerEntries"
        return try {
            val uid = requireUserId(userId)
            require(characterId.isNotBlank()) { "Character ID is required." }
            require(sessionId.isNotBlank()) { "Session ID is required." }
            val cleanSummary = summary.trim().take(180)
            require(cleanSummary.isNotEmpty()) { "Entry summary is required." }

            val normalizedRank = if (pillar == ExperiencePillar.KILL) enemyRank else EnemyRank.NONE
            val normalizedTrack = if (pillar == ExperiencePillar.GAIN) gainTrack else GainTrack.NONE
            val normalizedTier = if (pillar == ExperiencePillar.SKILL) skillTier else SkillTier.NONE
            val normalizedHits = if (pillar == ExperiencePillar.HIT) hitCount.coerceIn(1L, 99L) else 0L

            val docRef = entriesRef(uid).document()
            docPath = docRef.path
            val payload = mapOf(
                "userId" to uid,
                "characterId" to characterId,
                "sessionId" to sessionId,
                "pillar" to pillar.name,
                "summary" to cleanSummary,
                "detail" to detail.trim().take(400),
                "weightPoints" to weightPoints.coerceIn(1L, 100L),
                "enemyRank" to normalizedRank.name,
                "gainTrack" to normalizedTrack.name,
                "skillTier" to normalizedTier.name,
                "hitCount" to normalizedHits,
                "source" to source.name,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            docRef.set(payload).await()
            Result.success(docRef.id)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateLedgerEntry(
        userId: String,
        entryId: String,
        pillar: ExperiencePillar,
        summary: String,
        detail: String,
        weightPoints: Long,
        enemyRank: EnemyRank,
        gainTrack: GainTrack,
        skillTier: SkillTier,
        hitCount: Long
    ): Result<Unit> {
        val docPath = "users/$userId/ledgerEntries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Entry ID is required." }
            val cleanSummary = summary.trim().take(180)
            require(cleanSummary.isNotEmpty()) { "Entry summary is required." }

            val normalizedRank = if (pillar == ExperiencePillar.KILL) enemyRank else EnemyRank.NONE
            val normalizedTrack = if (pillar == ExperiencePillar.GAIN) gainTrack else GainTrack.NONE
            val normalizedTier = if (pillar == ExperiencePillar.SKILL) skillTier else SkillTier.NONE
            val normalizedHits = if (pillar == ExperiencePillar.HIT) hitCount.coerceIn(1L, 99L) else 0L

            entriesRef(uid).document(entryId).update(
                mapOf(
                    "summary" to cleanSummary,
                    "detail" to detail.trim().take(400),
                    "weightPoints" to weightPoints.coerceIn(1L, 100L),
                    "enemyRank" to normalizedRank.name,
                    "gainTrack" to normalizedTrack.name,
                    "skillTier" to normalizedTier.name,
                    "hitCount" to normalizedHits,
                    "updatedAt" to FieldValue.serverTimestamp()
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun deleteLedgerEntry(userId: String, entryId: String): Result<Unit> {
        val docPath = "users/$userId/ledgerEntries/$entryId"
        return try {
            val uid = requireUserId(userId)
            require(entryId.isNotBlank()) { "Entry ID is required." }
            entriesRef(uid).document(entryId).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, docPath)
            Result.failure(e)
        }
    }
}
