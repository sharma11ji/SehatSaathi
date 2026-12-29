package com.example.ui

import android.content.Context
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DailyLog
import com.example.data.DateUtils
import com.example.data.FamilyGroup
import com.example.data.LeaderboardEntry
import com.example.data.MissionConfig
import com.example.data.SehatRepository
import com.example.data.ShopCategory
import com.example.data.ShopItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.services.PreferencesStore
import com.example.services.ReminderScheduler
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await

@OptIn(ExperimentalCoroutinesApi::class)
class SehatViewModel(
    private val repository: SehatRepository,
    private val currentUserId: String,
    private val displayName: String?,
    private val prefs: PreferencesStore,
    private val appContext: Context,
) : ViewModel() {

    // Reactive day key — updates automatically at midnight or on app resume
    private val _activeDayKey = MutableStateFlow(DateUtils.todayKey())
    val activeDayKey: StateFlow<String> = _activeDayKey.asStateFlow()

    private val _statusMessage = MutableStateFlow<String?>(null)
    val statusMessage: StateFlow<String?> = _statusMessage.asStateFlow()

    private val _coinPopEvent = MutableStateFlow(0)
    val coinPopEvent: StateFlow<Int> = _coinPopEvent.asStateFlow()

    private val _lastCoinDelta = MutableStateFlow(0)
    val lastCoinDelta: StateFlow<Int> = _lastCoinDelta.asStateFlow()

    private val _confettiTrigger = MutableStateFlow(0)
    val confettiTrigger: StateFlow<Int> = _confettiTrigger.asStateFlow()

    private val _isRefreshing = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = _isRefreshing.asStateFlow()

    private val _busyAction = MutableStateFlow(false)
    val busyAction: StateFlow<Boolean> = _busyAction.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureProfileExists(currentUserId, displayName)
                .onFailure { _statusMessage.value = "Could not initialize profile: ${it.localizedMessage}" }
        }
    }

    val profileState: StateFlow<UiState<UserProfile?>> = repository.observeProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load profile"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val logsState: StateFlow<UiState<List<DailyLog>>> = repository.observeRecentLogs(currentUserId, 14L)
        .map<List<DailyLog>, UiState<List<DailyLog>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing logs", rootError)
            emit(UiState.Error(rootError.localizedMessage ?: "Failed to load daily logs"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    private val familyIdFlow = profileState
        .map { (it as? UiState.Success)?.data?.familyId.orEmpty() }
        .distinctUntilChanged()

    val familyState: StateFlow<UiState<FamilyGroup?>> = familyIdFlow
        .flatMapLatest { fid -> if (fid.isBlank()) flowOf(null) else repository.observeFamily(fid) }
        .map<FamilyGroup?, UiState<FamilyGroup?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load family"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val leaderboardState: StateFlow<UiState<List<LeaderboardEntry>>> = familyIdFlow
        .flatMapLatest { fid -> if (fid.isBlank()) flowOf(emptyList()) else repository.observeLeaderboard(fid) }
        .map<List<LeaderboardEntry>, UiState<List<LeaderboardEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            emit(UiState.Error((firestoreError ?: error).localizedMessage ?: "Failed to load leaderboard"))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    fun refreshCurrentDay() {
        val now = DateUtils.todayKey()
        if (_activeDayKey.value != now) {
            _activeDayKey.value = now
        }
    }

    fun clearStatusMessage() {
        _statusMessage.value = null
    }

    fun triggerRefresh() {
        refreshCurrentDay()
        viewModelScope.launch {
            _isRefreshing.value = true
            kotlinx.coroutines.delay(450)
            _isRefreshing.value = false
        }
    }

    private fun currentProfile(): UserProfile? = (profileState.value as? UiState.Success)?.data
    private fun currentLogs(): List<DailyLog> = (logsState.value as? UiState.Success)?.data.orEmpty()

    private fun currentTodayLog(): DailyLog {
        val today = _activeDayKey.value
        return currentLogs().firstOrNull { it.dateKey == today } ?: DailyLog(userId = currentUserId, dateKey = today)
    }

    private fun weeklyPointsFromLogs(logs: List<DailyLog>, weekKey: String): Long =
        logs.filter { DateUtils.weekKeyFor(it.dateKey) == weekKey }
            .sumOf { it.points }
            .coerceIn(0L, MissionConfig.MAX_WEEKLY_POINTS.toLong())

    // --- Onboarding ---

    fun completeOnboarding(name: String, ageGroup: String, goal: String, languageCode: String, skipped: Boolean) {
        viewModelScope.launch {
            _busyAction.value = true
            val safeName = name.trim().take(60).ifEmpty { currentProfile()?.name ?: displayName ?: "Friend" }
            prefs.setLanguage(languageCode)
            val updates = if (skipped) {
                mapOf("onboardingDone" to true, "language" to languageCode)
            } else {
                mapOf(
                    "onboardingDone" to true,
                    "name" to safeName,
                    "ageGroup" to ageGroup.take(16),
                    "healthGoal" to goal.trim().take(60).ifEmpty { "Daily Wellness" },
                    "language" to languageCode,
                )
            }
            repository.updateProfileFields(currentUserId, updates)
                .onFailure { _statusMessage.value = "Could not save onboarding: ${it.localizedMessage}" }
            _busyAction.value = false
        }
    }

    // --- Daily Missions (Undo-safe coinsEarned + coinsSpent ledger via WriteBatch) ---

    fun addWaterGlass() {
        val log = currentTodayLog()
        if (log.water >= 20L) return
        saveUpdatedLog(water = log.water + 1L)
    }

    fun undoWaterGlass() {
        val log = currentTodayLog()
        if (log.water <= 0L) return
        saveUpdatedLog(water = log.water - 1L)
    }

    fun updateSteps(newSteps: Long) = saveUpdatedLog(steps = newSteps.coerceIn(0L, 200000L))
    fun updateSleep(hours: Double) = saveUpdatedLog(sleepHours = hours.coerceIn(0.0, 24.0))
    fun toggleMedicine() = saveUpdatedLog(medicineTaken = !currentTodayLog().medicineTaken)
    fun addStretchMinutes(minutes: Long) =
        saveUpdatedLog(stretchMinutes = (currentTodayLog().stretchMinutes + minutes).coerceIn(0L, 300L))

    private fun saveUpdatedLog(
        water: Long? = null,
        steps: Long? = null,
        sleepHours: Double? = null,
        medicineTaken: Boolean? = null,
        stretchMinutes: Long? = null,
    ) {
        val profile = currentProfile() ?: return
        refreshCurrentDay()
        val today = _activeDayKey.value
        val currentWeek = DateUtils.weekKeyFor(today)
        val existingLogs = currentLogs()
        val existingToday = existingLogs.firstOrNull { it.dateKey == today }
        val base = existingToday ?: DailyLog(userId = currentUserId, dateKey = today)
        val medOn = profile.medicineOn

        val newWater = water ?: base.water
        val newSteps = steps ?: base.steps
        val newSleep = sleepHours ?: base.sleepHours
        val newMed = medicineTaken ?: base.medicineTaken
        val newStretch = stretchMinutes ?: base.stretchMinutes

        val newCompleted = MissionConfig.computeMissionsCompleted(newWater, newSteps, newSleep, newMed, newStretch, medOn)
        val newPoints = MissionConfig.computeDailyPoints(newWater, newSteps, newSleep, newMed, newStretch, medOn)
        val pointsDelta = newPoints - base.points.toInt() // Negative when undoing -> prevents double-counting!

        val updatedToday = base.copy(
            water = newWater,
            steps = newSteps,
            sleepHours = newSleep,
            medicineTaken = newMed,
            stretchMinutes = newStretch,
            missionsCompleted = newCompleted,
            points = newPoints.toLong(),
        )
        val updatedLogsList = existingLogs.filterNot { it.dateKey == today } + updatedToday
        val rollingScore = MissionConfig.computeSevenDayRollingScore(updatedLogsList, today, medOn)
        val (newStreak, newLastDate) = MissionConfig.computeStreak(
            currentStreak = profile.streak.toInt(),
            lastActiveDate = profile.lastActiveDate,
            todayKey = today,
            completedAnyToday = newCompleted.isNotEmpty(),
        )

        val baseEarned = if (profile.coinsEarned > 0L || profile.coinsSpent > 0L) profile.coinsEarned else profile.coins
        val newCoinsEarned = (baseEarned + pointsDelta).coerceAtLeast(0L)
        val weeklyPts = weeklyPointsFromLogs(updatedLogsList, currentWeek)
        val completedNewMission = newCompleted.size > base.missionsCompleted.size

        viewModelScope.launch {
            repository.commitDailyLogBatch(
                userId = currentUserId,
                dateKey = today,
                water = newWater,
                steps = newSteps,
                sleepHours = newSleep,
                medicineTaken = newMed,
                stretchMinutes = newStretch,
                missionsCompleted = newCompleted,
                points = newPoints.toLong(),
                isExistingLog = existingToday != null,
                newCoinsEarned = newCoinsEarned,
                newCoinsSpent = profile.coinsSpent,
                newStreak = newStreak.toLong(),
                newLastActiveDate = newLastDate,
                newHealthScore = rollingScore.toLong(),
                familyId = profile.familyId,
                memberName = profile.name,
                avatarId = profile.avatarId,
                equippedHat = profile.equippedHat,
                weeklyPoints = weeklyPts,
                weekKey = currentWeek,
            ).onSuccess {
                if (pointsDelta > 0) {
                    _lastCoinDelta.value = pointsDelta
                    _coinPopEvent.value += 1
                }
                if (completedNewMission) {
                    _confettiTrigger.value += 1
                }
            }.onFailure {
                _statusMessage.value = "Could not save mission: ${it.localizedMessage}"
            }
        }
    }

    // --- Family & Leaderboard ---

    fun createFamilyGroup(name: String) {
        val profile = currentProfile() ?: return
        val weekKey = DateUtils.weekKeyFor(_activeDayKey.value)
        viewModelScope.launch {
            _busyAction.value = true
            repository.createFamily(currentUserId, name, profile, weeklyPointsFromLogs(currentLogs(), weekKey), weekKey)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Failed to create group" }
            _busyAction.value = false
        }
    }

    fun joinFamilyGroup(code: String) {
        val profile = currentProfile() ?: return
        val weekKey = DateUtils.weekKeyFor(_activeDayKey.value)
        viewModelScope.launch {
            _busyAction.value = true
            repository.joinFamilyByCode(currentUserId, code, profile, weeklyPointsFromLogs(currentLogs(), weekKey), weekKey)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Could not join family" }
            _busyAction.value = false
        }
    }

    fun leaveFamilyGroup() {
        val family = (familyState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            _busyAction.value = true
            repository.leaveFamily(currentUserId, family)
                .onFailure { _statusMessage.value = it.localizedMessage ?: "Could not leave family" }
            _busyAction.value = false
        }
    }

    // --- Rewards & Avatar (coinsSpent ledger — owned items never double-charged) ---

    fun selectAvatarPreset(avatarId: String) {
        val profile = currentProfile() ?: return
        val weekKey = DateUtils.weekKeyFor(_activeDayKey.value)
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("avatarId" to avatarId))
                .onSuccess {
                    if (profile.familyId.isNotBlank()) {
                        repository.syncLeaderboardEntry(
                            profile.familyId, currentUserId, profile.name, avatarId, profile.equippedHat,
                            weeklyPointsFromLogs(currentLogs(), weekKey), weekKey,
                        )
                    }
                }
        }
    }

    fun purchaseOrEquipItem(item: ShopItem, insufficientCoinsMessage: String) {
        val profile = currentProfile() ?: return
        val unlocked = profile.unlockedItems.toSet()
        val weekKey = DateUtils.weekKeyFor(_activeDayKey.value)
        val fieldKey = when (item.category) {
            ShopCategory.HAT -> "equippedHat"
            ShopCategory.OUTFIT -> "equippedOutfit"
            ShopCategory.BG -> "equippedBg"
            ShopCategory.BADGE -> "equippedBadge"
            ShopCategory.ALL -> return
        }

        if (item.id in unlocked || item.price == 0) {
            viewModelScope.launch {
                repository.updateProfileFields(currentUserId, mapOf(fieldKey to item.id))
                    .onSuccess {
                        if (item.category == ShopCategory.HAT && profile.familyId.isNotBlank()) {
                            repository.syncLeaderboardEntry(
                                profile.familyId, currentUserId, profile.name, profile.avatarId, item.id,
                                weeklyPointsFromLogs(currentLogs(), weekKey), weekKey,
                            )
                        }
                    }
            }
            return
        }

        if (profile.availableCoins < item.price) {
            _statusMessage.value = insufficientCoinsMessage
            return
        }

        viewModelScope.launch {
            val baseEarned = if (profile.coinsEarned > 0L || profile.coinsSpent > 0L) profile.coinsEarned else profile.coins
            val newSpent = profile.coinsSpent + item.price
            val newCoins = (baseEarned - newSpent).coerceAtLeast(0L)
            val newUnlocked = (unlocked + item.id).toList().take(60)
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "coinsEarned" to baseEarned,
                    "coinsSpent" to newSpent,
                    "coins" to newCoins,
                    "unlockedItems" to newUnlocked,
                    fieldKey to item.id,
                ),
            ).onSuccess {
                _confettiTrigger.value += 1
                if (item.category == ShopCategory.HAT && profile.familyId.isNotBlank()) {
                    repository.syncLeaderboardEntry(
                        profile.familyId, currentUserId, profile.name, profile.avatarId, item.id,
                        weeklyPointsFromLogs(currentLogs(), weekKey), weekKey,
                    )
                }
            }.onFailure {
                _statusMessage.value = "Could not unlock item: ${it.localizedMessage}"
            }
        }
    }

    // --- Profile, Medicine Toggle, Reminders & Account Deletion ---

    fun updateProfileDetails(name: String, phone: String, avatarId: String) {
        val profile = currentProfile() ?: return
        val weekKey = DateUtils.weekKeyFor(_activeDayKey.value)
        val safeName = name.trim().take(60).ifEmpty { profile.name }
        val safePhone = phone.trim().take(20)
        viewModelScope.launch {
            repository.updateProfileFields(
                currentUserId,
                mapOf("name" to safeName, "phone" to safePhone, "avatarId" to avatarId),
            ).onSuccess {
                if (profile.familyId.isNotBlank()) {
                    repository.syncLeaderboardEntry(
                        profile.familyId, currentUserId, safeName, avatarId, profile.equippedHat,
                        weeklyPointsFromLogs(currentLogs(), weekKey), weekKey,
                    )
                }
            }
        }
    }

    fun setMedicineEnabled(enabled: Boolean) {
        val profile = currentProfile() ?: return
        viewModelScope.launch {
            repository.updateProfileFields(currentUserId, mapOf("medicineOn" to enabled))
                .onSuccess {
                    if (profile.remindersEnabled) {
                        ReminderScheduler.scheduleAll(
                            context = appContext,
                            enabled = true,
                            medicineTimes = profile.medicineTimes,
                            sleepTime = profile.sleepTime,
                            medicineOn = enabled,
                        )
                    }
                }
        }
    }

    fun updateLanguage(langCode: String) {
        viewModelScope.launch {
            prefs.setLanguage(langCode)
            repository.updateProfileFields(currentUserId, mapOf("language" to langCode))
        }
    }

    fun setDarkMode(enabled: Boolean) {
        viewModelScope.launch { prefs.setDarkMode(enabled) }
    }

    fun updateReminders(enabled: Boolean, waterIntervalHours: Int, medicineTimes: List<String>, sleepTime: String) {
        val medOn = currentProfile()?.medicineOn ?: true
        viewModelScope.launch {
            val safeMedTimes = medicineTimes.filter { it.isNotBlank() }.take(6)
            val safeSleep = sleepTime.trim().ifEmpty { "22:30" }.take(10)
            repository.updateProfileFields(
                currentUserId,
                mapOf(
                    "remindersEnabled" to enabled,
                    "waterIntervalHours" to waterIntervalHours.coerceIn(1, 6).toLong(),
                    "medicineTimes" to safeMedTimes,
                    "sleepTime" to safeSleep,
                ),
            ).onSuccess {
                ReminderScheduler.scheduleAll(
                    context = appContext,
                    enabled = enabled,
                    waterIntervalHours = waterIntervalHours,
                    medicineTimes = safeMedTimes,
                    sleepTime = safeSleep,
                    medicineOn = medOn,
                )
            }
        }
    }

    fun deleteAccountAfterReauth(onDeleted: () -> Unit) {
        val family = (familyState.value as? UiState.Success)?.data
        viewModelScope.launch {
            _busyAction.value = true
            ReminderScheduler.cancelAll(appContext)
            repository.deleteAllUserData(currentUserId, family)
                .onSuccess {
                    runCatching { Firebase.auth.currentUser?.delete()?.await() }
                    onDeleted()
                }
                .onFailure {
                    _statusMessage.value = "Could not delete account data: ${it.localizedMessage}"
                }
            _busyAction.value = false
        }
    }

    companion object {
        private const val TAG = "SehatVM"
        private const val STOP_TIMEOUT_MS = 5000L
    }
}
