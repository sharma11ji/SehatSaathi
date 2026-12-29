package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.TimeZone

class InvalidInviteCodeException(message: String) : IllegalArgumentException(message)

class SehatRepository(
    private val db: FirebaseFirestore,
    private val auth: FirebaseAuth = Firebase.auth,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        )
    )

    private fun requireUserId(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Signed-in user changed; refusing cross-user access." }
        }
        return uid
    }

    // --- Real-time Streams ---

    fun observeProfile(userId: String): Flow<UserProfile?> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid"
        emitAll(
            db.collection("users").document(uid)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActiveUser(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeRecentLogs(userId: String, daysLimit: Long = 14L): Flow<List<DailyLog>> = flow {
        val uid = requireUserId(userId)
        val path = "users/$uid/dailyLogs"
        emitAll(
            db.collection("users").document(uid).collection("dailyLogs")
                .orderBy("dateKey", Query.Direction.DESCENDING)
                .limit(daysLimit)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(DailyLog::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActiveUser(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    fun observeFamily(familyId: String): Flow<FamilyGroup?> = flow {
        val uid = requireUserId()
        if (familyId.isBlank()) {
            emit(null)
            return@flow
        }
        val path = "families/$familyId"
        emitAll(
            db.collection("families").document(familyId)
                .snapshots()
                .map { snapshot ->
                    if (!snapshot.exists()) null
                    else snapshot.toObject(FamilyGroup::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActiveUser(error, OperationType.GET, path, uid)
                    throw error
                }
        )
    }

    fun observeLeaderboard(familyId: String): Flow<List<LeaderboardEntry>> = flow {
        val uid = requireUserId()
        if (familyId.isBlank()) {
            emit(emptyList())
            return@flow
        }
        val path = "families/$familyId/leaderboard"
        emitAll(
            db.collection("families").document(familyId).collection("leaderboard")
                .orderBy("weeklyPoints", Query.Direction.DESCENDING)
                .limit(10)
                .snapshots()
                .map { snapshot ->
                    snapshot.toObjects(LeaderboardEntry::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
                }
                .catch { error ->
                    logIfActiveUser(error, OperationType.LIST, path, uid)
                    throw error
                }
        )
    }

    private fun logIfActiveUser(error: Throwable, op: OperationType, path: String, uid: String) {
        val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val exceptionToLog = firestoreError ?: (error as? Exception)
        if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, op, path)
        }
    }

    // --- Profile Mutations ---

    suspend fun ensureProfileExists(
        userId: String,
        displayName: String?,
        defaultLanguage: String = "hinglish",
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("users").document(uid)
            val snap = docRef.get().await()
            if (!snap.exists()) {
                val safeName = (displayName?.trim().takeIf { !it.isNullOrEmpty() } ?: "Friend").take(60)
                val payload = mapOf(
                    "userId" to uid,
                    "name" to safeName,
                    "phone" to "",
                    "ageGroup" to "18-30",
                    "healthGoal" to "Daily Wellness",
                    "avatarId" to "avatar_classic",
                    "equippedHat" to "hat_none",
                    "equippedOutfit" to "outfit_teal",
                    "equippedBg" to "bg_mint",
                    "equippedBadge" to "badge_none",
                    "unlockedItems" to listOf("avatar_classic", "outfit_teal", "bg_mint", "hat_none", "badge_none"),
                    "coinsEarned" to 20L,
                    "coinsSpent" to 0L,
                    "coins" to 20L,
                    "streak" to 0L,
                    "lastActiveDate" to "",
                    "healthScore" to 0L,
                    "medicineOn" to true,
                    "language" to defaultLanguage.takeIf { it in listOf("en", "hi", "hinglish") }.orEmpty().ifEmpty { "hinglish" },
                    "timezone" to TimeZone.getDefault().id.take(64).ifEmpty { "UTC" },
                    "familyId" to "",
                    "onboardingDone" to false,
                    "remindersEnabled" to false,
                    "waterIntervalHours" to 2L,
                    "medicineTimes" to listOf("09:00", "21:00"),
                    "sleepTime" to "22:30",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            } else if (!snap.contains("coinsEarned") || !snap.contains("medicineOn")) {
                // Smoothly backfill legacy documents created before schema v2
                val legacyCoins = snap.getLong("coins") ?: 0L
                val patch = mutableMapOf<String, Any>("updatedAt" to FieldValue.serverTimestamp())
                if (!snap.contains("coinsEarned")) patch["coinsEarned"] = legacyCoins
                if (!snap.contains("coinsSpent")) patch["coinsSpent"] = 0L
                if (!snap.contains("medicineOn")) patch["medicineOn"] = true
                docRef.update(patch).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updateProfileFields(userId: String, updates: Map<String, Any>): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            val safeUpdates = updates.toMutableMap().apply {
                remove("id")
                remove("userId")
                remove("createdAt")
                put("updatedAt", FieldValue.serverTimestamp())
            }
            db.collection("users").document(uid).update(safeUpdates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    // --- Offline-Safe Batched Daily Log Update (Log + coinsEarned + Streak + Leaderboard) ---

    suspend fun commitDailyLogBatch(
        userId: String,
        dateKey: String,
        water: Long,
        steps: Long,
        sleepHours: Double,
        medicineTaken: Boolean,
        stretchMinutes: Long,
        missionsCompleted: List<String>,
        points: Long,
        isExistingLog: Boolean,
        newCoinsEarned: Long,
        newCoinsSpent: Long,
        newStreak: Long,
        newLastActiveDate: String,
        newHealthScore: Long,
        familyId: String,
        memberName: String,
        avatarId: String,
        equippedHat: String,
        weeklyPoints: Long,
        weekKey: String,
    ): Result<Unit> {
        val path = "users/$userId/dailyLogs/$dateKey"
        return try {
            val uid = requireUserId(userId)
            val batch = db.batch()

            val logRef = db.collection("users").document(uid).collection("dailyLogs").document(dateKey)
            val safeWater = water.coerceIn(0L, 30L)
            val safeSteps = steps.coerceIn(0L, 200000L)
            val safeSleep = sleepHours.coerceIn(0.0, 24.0)
            val safeStretch = stretchMinutes.coerceIn(0L, 300L)
            val safePoints = points.coerceIn(0L, MissionConfig.MAX_DAILY_POINTS.toLong())
            val safeMissions = missionsCompleted.take(10)

            if (isExistingLog) {
                batch.update(
                    logRef,
                    mapOf(
                        "water" to safeWater,
                        "steps" to safeSteps,
                        "sleepHours" to safeSleep,
                        "medicineTaken" to medicineTaken,
                        "stretchMinutes" to safeStretch,
                        "missionsCompleted" to safeMissions,
                        "points" to safePoints,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            } else {
                batch.set(
                    logRef,
                    mapOf(
                        "userId" to uid,
                        "dateKey" to dateKey,
                        "water" to safeWater,
                        "steps" to safeSteps,
                        "sleepHours" to safeSleep,
                        "medicineTaken" to medicineTaken,
                        "stretchMinutes" to safeStretch,
                        "missionsCompleted" to safeMissions,
                        "points" to safePoints,
                        "createdAt" to FieldValue.serverTimestamp(),
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            val profileRef = db.collection("users").document(uid)
            val safeEarned = newCoinsEarned.coerceAtLeast(0L)
            val safeSpent = newCoinsSpent.coerceAtLeast(0L)
            batch.update(
                profileRef,
                mapOf(
                    "coinsEarned" to safeEarned,
                    "coinsSpent" to safeSpent,
                    "coins" to (safeEarned - safeSpent).coerceAtLeast(0L),
                    "streak" to newStreak.coerceAtLeast(0L),
                    "lastActiveDate" to newLastActiveDate,
                    "healthScore" to newHealthScore.coerceIn(0L, 100L),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )

            if (familyId.isNotBlank()) {
                val lbRef = db.collection("families").document(familyId).collection("leaderboard").document(uid)
                batch.set(
                    lbRef,
                    mapOf(
                        "name" to memberName.trim().take(60).ifEmpty { "Friend" },
                        "avatarId" to avatarId.take(40).ifEmpty { "avatar_classic" },
                        "equippedHat" to equippedHat.take(40).ifEmpty { "hat_none" },
                        "weeklyPoints" to weeklyPoints.coerceIn(0L, MissionConfig.MAX_WEEKLY_POINTS.toLong()),
                        "week" to weekKey,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    ),
                )
            }

            batch.commit().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Family Group & Invite Lookup ---

    suspend fun createFamily(
        userId: String,
        groupName: String,
        profile: UserProfile,
        weeklyPoints: Long,
        weekKey: String,
    ): Result<String> {
        if (profile.familyId.isNotBlank()) {
            return Result.failure(IllegalStateException("Leave your current family group before creating a new one."))
        }
        val code = DateUtils.generateInviteCode()
        val familyId = "FAM_$code"
        val path = "families/$familyId"
        return try {
            val uid = requireUserId(userId)
            val safeName = groupName.trim().take(60)
            require(safeName.length >= 2) { "Group name must be at least 2 characters" }

            val batch = db.batch()
            val inviteRef = db.collection("invites").document(code)
            batch.set(
                inviteRef,
                mapOf(
                    "familyId" to familyId,
                    "ownerId" to uid,
                    "createdAt" to FieldValue.serverTimestamp(),
                ),
            )
            val familyRef = db.collection("families").document(familyId)
            batch.set(
                familyRef,
                mapOf(
                    "name" to safeName,
                    "inviteCode" to code,
                    "lastJoinCode" to code,
                    "ownerId" to uid,
                    "memberUids" to listOf(uid),
                    "weekChallengeTitle" to "Sabse zyada points",
                    "weekChallengeTarget" to MissionConfig.MAX_WEEKLY_POINTS.toLong(),
                    "weekStartDate" to weekKey,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                ),
            )
            batch.update(
                db.collection("users").document(uid),
                mapOf("familyId" to familyId, "updatedAt" to FieldValue.serverTimestamp()),
            )
            batch.commit().await()

            // Now that membership exists, write initial leaderboard row
            syncLeaderboardEntry(familyId, uid, profile.name, profile.avatarId, profile.equippedHat, weeklyPoints, weekKey)
            Result.success(familyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun joinFamilyByCode(
        userId: String,
        rawCode: String,
        profile: UserProfile,
        weeklyPoints: Long,
        weekKey: String,
    ): Result<String> {
        if (profile.familyId.isNotBlank()) {
            return Result.failure(IllegalStateException("Leave your current family group before joining another."))
        }
        val cleanCode = rawCode.trim().uppercase().removePrefix("FAM_")
        if (!DateUtils.isValidInviteCode(cleanCode)) {
            return Result.failure(InvalidInviteCodeException("Invalid invite code. Enter 8 letters/numbers (no 0, O, 1, or I)."))
        }
        val invitePath = "invites/$cleanCode"
        return try {
            val uid = requireUserId(userId)
            val inviteSnap = db.collection("invites").document(cleanCode).get().await()
            if (!inviteSnap.exists()) {
                return Result.failure(InvalidInviteCodeException("Invite code not found. Please double-check and try again."))
            }
            val familyId = inviteSnap.getString("familyId")
                ?: return Result.failure(InvalidInviteCodeException("Invite code is invalid."))

            val familyRef = db.collection("families").document(familyId)
            // Non-members cannot read /families/{familyId}; join directly via update gated by lastJoinCode
            try {
                familyRef.update(
                    mapOf(
                        "memberUids" to FieldValue.arrayUnion(uid),
                        "lastJoinCode" to cleanCode,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            } catch (e: FirebaseFirestoreException) {
                if (e.code == FirebaseFirestoreException.Code.NOT_FOUND) {
                    return Result.failure(InvalidInviteCodeException("Invite code is no longer active."))
                }
                throw e
            }

            db.collection("users").document(uid).update(
                mapOf("familyId" to familyId, "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            syncLeaderboardEntry(familyId, uid, profile.name, profile.avatarId, profile.equippedHat, weeklyPoints, weekKey)
            Result.success(familyId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, invitePath)
            Result.failure(e)
        }
    }

    /** Leave family: transfers ownership to next member if owner leaves, or deletes family + invite if last member. */
    suspend fun leaveFamily(userId: String, family: FamilyGroup): Result<Unit> {
        val path = "families/${family.id}"
        return try {
            val uid = requireUserId(userId)
            val familyRef = db.collection("families").document(family.id)
            runCatching { familyRef.collection("leaderboard").document(uid).delete().await() }

            val remaining = family.memberUids.filter { it != uid }
            if (remaining.isEmpty()) {
                if (family.ownerId == uid) {
                    if (family.inviteCode.isNotBlank()) {
                        runCatching { db.collection("invites").document(family.inviteCode).delete().await() }
                    }
                    familyRef.delete().await()
                }
            } else if (family.ownerId == uid) {
                val nextOwner = remaining.first()
                familyRef.update(
                    mapOf(
                        "ownerId" to nextOwner,
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
                if (family.inviteCode.isNotBlank()) {
                    runCatching {
                        db.collection("invites").document(family.inviteCode).update("ownerId", nextOwner).await()
                    }
                }
            } else {
                familyRef.update(
                    mapOf(
                        "memberUids" to remaining,
                        "updatedAt" to FieldValue.serverTimestamp(),
                    )
                ).await()
            }

            db.collection("users").document(uid).update(
                mapOf("familyId" to "", "updatedAt" to FieldValue.serverTimestamp())
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun syncLeaderboardEntry(
        familyId: String,
        userId: String,
        name: String,
        avatarId: String,
        equippedHat: String,
        weeklyPoints: Long,
        weekKey: String,
    ): Result<Unit> {
        if (familyId.isBlank()) return Result.success(Unit)
        val path = "families/$familyId/leaderboard/$userId"
        return try {
            val uid = requireUserId(userId)
            val docRef = db.collection("families").document(familyId).collection("leaderboard").document(uid)
            docRef.set(
                mapOf(
                    "name" to name.trim().take(60).ifEmpty { "Friend" },
                    "avatarId" to avatarId.take(40).ifEmpty { "avatar_classic" },
                    "equippedHat" to equippedHat.take(40).ifEmpty { "hat_none" },
                    "weeklyPoints" to weeklyPoints.coerceIn(0L, MissionConfig.MAX_WEEKLY_POINTS.toLong()),
                    "week" to weekKey,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, path)
            Result.failure(e)
        }
    }

    // --- Account Deletion (called ONLY after Google re-authentication succeeds) ---

    suspend fun deleteAllUserData(userId: String, family: FamilyGroup?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val uid = requireUserId(userId)
            if (family != null) {
                leaveFamily(uid, family)
            }
            // Delete all daily logs
            val logsSnap = db.collection("users").document(uid).collection("dailyLogs").get().await()
            if (!logsSnap.isEmpty) {
                val batch = db.batch()
                logsSnap.documents.forEach { batch.delete(it.reference) }
                batch.commit().await()
            }
            // Delete profile doc
            db.collection("users").document(uid).delete().await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.DELETE, path)
            Result.failure(e)
        }
    }
}
