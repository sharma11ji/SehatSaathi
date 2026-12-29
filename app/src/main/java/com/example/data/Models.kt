package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.max
import kotlin.math.roundToInt

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "Friend",
    val phone: String = "",
    val ageGroup: String = "18-30",
    val healthGoal: String = "Daily Wellness",
    val avatarId: String = "avatar_classic",
    val equippedHat: String = "hat_none",
    val equippedOutfit: String = "outfit_teal",
    val equippedBg: String = "bg_mint",
    val equippedBadge: String = "badge_none",
    val unlockedItems: List<String> = listOf("avatar_classic", "outfit_teal", "bg_mint", "hat_none", "badge_none"),
    val coinsEarned: Long = 0L,
    val coinsSpent: Long = 0L,
    val coins: Long = 0L,
    val streak: Long = 0L,
    val lastActiveDate: String = "",
    val healthScore: Long = 0L,
    val medicineOn: Boolean = true,
    val language: String = "hinglish",
    val timezone: String = TimeZone.getDefault().id,
    val familyId: String = "",
    val onboardingDone: Boolean = false,
    val remindersEnabled: Boolean = false,
    val waterIntervalHours: Long = 2L,
    val medicineTimes: List<String> = listOf("09:00", "21:00"),
    val sleepTime: String = "22:30",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    /** Safe coin balance that never drops below 0 even after undoing a mission. */
    val availableCoins: Long
        get() = if (coinsEarned > 0L || coinsSpent > 0L) max(0L, coinsEarned - coinsSpent) else max(0L, coins)
}

@Keep
@IgnoreExtraProperties
data class DailyLog(
    @DocumentId val id: String = "",
    val userId: String = "",
    val dateKey: String = DateUtils.todayKey(),
    val water: Long = 0L,
    val steps: Long = 0L,
    val sleepHours: Double = 0.0,
    val medicineTaken: Boolean = false,
    val stretchMinutes: Long = 0L,
    val missionsCompleted: List<String> = emptyList(),
    val points: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class FamilyGroup(
    @DocumentId val id: String = "",
    val name: String = "",
    val inviteCode: String = "",
    val lastJoinCode: String = "",
    val ownerId: String = "",
    val memberUids: List<String> = emptyList(),
    val weekChallengeTitle: String = "Sabse zyada points",
    val weekChallengeTarget: Long = 707L,
    val weekStartDate: String = DateUtils.weekStartKey(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
    @DocumentId val id: String = "",
    val name: String = "",
    val avatarId: String = "avatar_classic",
    val weeklyPoints: Long = 0L,
    val week: String = DateUtils.weekStartKey(),
    val equippedHat: String = "hat_none",
    @ServerTimestamp val updatedAt: Timestamp? = null,
) {
    /** Stale points from previous weeks never bleed into the current week. */
    fun pointsForWeek(currentWeek: String): Long =
        if (week == currentWeek) weeklyPoints.coerceIn(0L, 707L) else 0L
}

data class WeekSummary(
    val bestDay: String?,
    val scores: List<Pair<String, Int>>,
)

// Pure rules & constants — fully unit-testable without Android/Firebase runtime
object MissionConfig {
    const val WATER_TARGET = 8
    const val STEPS_TARGET = 5000
    const val SLEEP_TARGET = 7.0
    const val STRETCH_TARGET_MIN = 10

    const val POINTS_PER_WATER_GLASS = 2
    const val POINTS_STEPS_COMPLETE = 30
    const val POINTS_SLEEP_COMPLETE = 20
    const val POINTS_MEDICINE_COMPLETE = 15
    const val POINTS_STRETCH_COMPLETE = 20
    const val MAX_DAILY_POINTS = 101
    const val MAX_WEEKLY_POINTS = 707

    const val MISSION_WATER = "water"
    const val MISSION_STEPS = "steps"
    const val MISSION_SLEEP = "sleep"
    const val MISSION_MEDICINE = "medicine"
    const val MISSION_STRETCH = "stretch"

    fun totalMissions(medicineOn: Boolean = true): Int = if (medicineOn) 5 else 4

    fun computeMissionsCompleted(
        water: Long,
        steps: Long,
        sleepHours: Double,
        medicineTaken: Boolean,
        stretchMinutes: Long,
        medicineOn: Boolean = true,
    ): List<String> = buildList {
        if (water >= WATER_TARGET) add(MISSION_WATER)
        if (steps >= STEPS_TARGET) add(MISSION_STEPS)
        if (sleepHours >= SLEEP_TARGET) add(MISSION_SLEEP)
        if (medicineOn && medicineTaken) add(MISSION_MEDICINE)
        if (stretchMinutes >= STRETCH_TARGET_MIN) add(MISSION_STRETCH)
    }

    /** Water points strictly capped at 8 * 2 = 16; max day = 101 (or 86 when medicineOn=false). */
    fun computeDailyPoints(
        water: Long,
        steps: Long,
        sleepHours: Double,
        medicineTaken: Boolean,
        stretchMinutes: Long,
        medicineOn: Boolean = true,
    ): Int {
        var total = (water.coerceIn(0L, WATER_TARGET.toLong()) * POINTS_PER_WATER_GLASS).toInt()
        if (steps >= STEPS_TARGET) total += POINTS_STEPS_COMPLETE
        if (sleepHours >= SLEEP_TARGET) total += POINTS_SLEEP_COMPLETE
        if (medicineOn && medicineTaken) total += POINTS_MEDICINE_COMPLETE
        if (stretchMinutes >= STRETCH_TARGET_MIN) total += POINTS_STRETCH_COMPLETE
        return total.coerceAtMost(if (medicineOn) MAX_DAILY_POINTS else 86)
    }

    fun computeDayScore(missionsCompletedCount: Int, medicineOn: Boolean = true): Int {
        val total = totalMissions(medicineOn)
        return ((missionsCompletedCount.toFloat() / total) * 100f).roundToInt().coerceIn(0, 100)
    }

    /** Round average over last up to 7 scores; empty list returns 0. */
    fun healthScoreFromScores(lastDays: List<Int>): Int {
        if (lastDays.isEmpty()) return 0
        val capped = lastDays.takeLast(7)
        return (capped.sum().toFloat() / capped.size).roundToInt().coerceIn(0, 100)
    }

    fun computeSevenDayRollingScore(logs: List<DailyLog>, todayKey: String = DateUtils.todayKey(), medicineOn: Boolean = true): Int {
        val last7Keys = DateUtils.lastNDaysKeys(7, todayKey)
        val byDate = logs.associateBy { it.dateKey }
        val firstLoggedIdx = last7Keys.indexOfFirst { byDate.containsKey(it) }
        if (firstLoggedIdx < 0) return 0
        val activeScores = last7Keys.subList(firstLoggedIdx, last7Keys.size).map { key ->
            val log = byDate[key] ?: return@map 0
            val count = computeMissionsCompleted(
                water = log.water,
                steps = log.steps,
                sleepHours = log.sleepHours,
                medicineTaken = log.medicineTaken,
                stretchMinutes = log.stretchMinutes,
                medicineOn = medicineOn,
            ).size
            computeDayScore(count, medicineOn)
        }
        return healthScoreFromScores(activeScores)
    }

    /** Apply today's completion state to streak, including same-day undo decrement. */
    fun computeStreak(
        currentStreak: Int,
        lastActiveDate: String,
        todayKey: String,
        completedAnyToday: Boolean,
    ): Pair<Int, String> {
        val yesterday = DateUtils.daysAgoKey(1, todayKey)
        if (!completedAnyToday) {
            // Undo today's only mission -> decrement count by 1 safely
            return if (lastActiveDate == todayKey) {
                val decremented = max(0, currentStreak - 1)
                decremented to if (decremented > 0) yesterday else ""
            } else if (lastActiveDate.isEmpty() || lastActiveDate == yesterday) {
                currentStreak to lastActiveDate
            } else {
                0 to lastActiveDate
            }
        }
        return when (lastActiveDate) {
            todayKey -> currentStreak.coerceAtLeast(1) to todayKey
            yesterday -> (currentStreak + 1) to todayKey
            else -> 1 to todayKey
        }
    }

    /** Streak displayed in UI: 0 if the app was unused across a full missed day. */
    fun visibleStreak(streakCount: Int, lastActiveDate: String, todayKey: String): Int {
        if (streakCount <= 0 || lastActiveDate.isBlank()) return 0
        val yesterday = DateUtils.daysAgoKey(1, todayKey)
        return if (lastActiveDate == todayKey || lastActiveDate == yesterday) streakCount else 0
    }

    /** Summarize last 7 days; tie-breaker picks the most recent day with the highest score. */
    fun summarizeWeek(
        logsByDate: Map<String, DailyLog>,
        todayKey: String = DateUtils.todayKey(),
        medicineOn: Boolean = true,
    ): WeekSummary {
        val keys = DateUtils.lastNDaysKeys(7, todayKey)
        val scores = keys.map { key ->
            val log = logsByDate[key]
            val score = if (log == null) 0 else {
                val count = computeMissionsCompleted(
                    log.water, log.steps, log.sleepHours, log.medicineTaken, log.stretchMinutes, medicineOn
                ).size
                computeDayScore(count, medicineOn)
            }
            key to score
        }
        var bestKey: String? = null
        var bestScore = -1
        for ((key, score) in scores) {
            if (score > 0 && score >= bestScore) {
                bestScore = score
                bestKey = key
            }
        }
        return WeekSummary(bestDay = bestKey, scores = scores)
    }
}

enum class ShopCategory { ALL, HAT, OUTFIT, BG, BADGE }

data class ShopItem(
    val id: String,
    val nameEn: String,
    val nameHi: String,
    val category: ShopCategory,
    val price: Int,
)

object ShopCatalog {
    // Exact spec shop prices: Glasses 80, Cap 120, Hoodie 200, Star Badge 300 + free basics
    val items: List<ShopItem> = listOf(
        // Hats / Headwear
        ShopItem("hat_none", "Classic Hair", "क्लासिक", ShopCategory.HAT, 0),
        ShopItem("hat_glasses", "Smart Glasses", "चश्मा", ShopCategory.HAT, 80),
        ShopItem("hat_cap", "Cap", "कैप", ShopCategory.HAT, 120),
        ShopItem("hat_crown", "Champion Crown", "चैंपियन क्राउन", ShopCategory.HAT, 240),
        // Outfits
        ShopItem("outfit_teal", "Teal Kurta", "टीएल कुर्ता", ShopCategory.OUTFIT, 0),
        ShopItem("outfit_hoodie", "Hoodie", "हुडी", ShopCategory.OUTFIT, 200),
        ShopItem("outfit_amber", "Amber Polo", "अंबर पोलो", ShopCategory.OUTFIT, 90),
        // Backgrounds
        ShopItem("bg_mint", "Calm Mint", "मिंट", ShopCategory.BG, 0),
        ShopItem("bg_sun", "Warm Dawn", "सुबह की धूप", ShopCategory.BG, 60),
        ShopItem("bg_ring", "Aura Ring", "औरा रिंग", ShopCategory.BG, 140),
        // Badges
        ShopItem("badge_none", "No Badge", "कोई नहीं", ShopCategory.BADGE, 0),
        ShopItem("badge_star", "Star Badge", "स्टार बैज", ShopCategory.BADGE, 300),
    )

    val avatarPresets: List<Pair<String, String>> = listOf(
        "avatar_classic" to "Aarav",
        "avatar_sunny" to "Priya",
        "avatar_elder" to "Dadaji",
        "avatar_dadi" to "Dadiji",
    )
}

object DateUtils {
    private const val INVITE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789" // No 0, O, 1, I

    private fun formatter(pattern: String = "yyyy-MM-dd"): SimpleDateFormat =
        SimpleDateFormat(pattern, Locale.US)

    fun todayKey(): String = formatter().format(Date())

    fun parseKey(dateKey: String): Calendar {
        val date = formatter().parse(dateKey) ?: Date()
        return Calendar.getInstance().apply { time = date }
    }

    fun daysAgoKey(daysAgo: Int, fromDateKey: String = todayKey()): String {
        val cal = parseKey(fromDateKey)
        cal.add(Calendar.DAY_OF_YEAR, -daysAgo)
        return formatter().format(cal.time)
    }

    fun lastNDaysKeys(n: Int, fromDateKey: String = todayKey()): List<String> =
        (n - 1 downTo 0).map { daysAgoKey(it, fromDateKey) }

    fun shortDayLabel(dateKey: String): String =
        runCatching {
            val date = formatter().parse(dateKey) ?: return dateKey.takeLast(2)
            SimpleDateFormat("EEE", Locale.US).format(date)
        }.getOrDefault(dateKey.takeLast(2))

    fun fullDayName(dateKey: String): String =
        runCatching {
            val date = formatter().parse(dateKey) ?: return dateKey
            SimpleDateFormat("EEEE", Locale.US).format(date)
        }.getOrDefault(dateKey)

    /** Monday yyyy-MM-dd of the week containing the given date (Sunday belongs to prior Monday). */
    fun weekKeyFor(dateKey: String = todayKey()): String {
        val cal = parseKey(dateKey)
        val dow = cal.get(Calendar.DAY_OF_WEEK) // Sun=1, Mon=2..Sat=7
        val diffToMonday = if (dow == Calendar.SUNDAY) -6 else Calendar.MONDAY - dow
        cal.add(Calendar.DAY_OF_YEAR, diffToMonday)
        return formatter().format(cal.time)
    }

    fun weekStartKey(): String = weekKeyFor(todayKey())

    fun daysLeftInWeek(fromDateKey: String = todayKey()): Int {
        val cal = parseKey(fromDateKey)
        val dow = cal.get(Calendar.DAY_OF_WEEK)
        return if (dow == Calendar.SUNDAY) 1 else (Calendar.SATURDAY - dow) + 2
    }

    /** 8-character invite code strictly excluding ambiguous 0, O, 1, I. */
    fun generateInviteCode(): String =
        (1..8).map { INVITE_ALPHABET.random() }.joinToString("")

    fun isValidInviteCode(code: String): Boolean =
        code.length == 8 && code.all { it in INVITE_ALPHABET }
}
