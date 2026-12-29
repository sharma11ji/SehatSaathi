package com.example

import com.example.data.DailyLog
import com.example.data.DateUtils
import com.example.data.LeaderboardEntry
import com.example.data.MissionConfig
import com.example.data.UserProfile
import com.example.services.ReminderScheduler
import com.example.services.ReminderSettings
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class SehatSprintRulesTest {

    @Test
    fun fullDayPointsMax101_andWaterCappedAt16() {
        assertEquals(
            101,
            MissionConfig.computeDailyPoints(water = 8, steps = 5000, sleepHours = 7.0, medicineTaken = true, stretchMinutes = 10),
        )
        assertEquals(
            16,
            MissionConfig.computeDailyPoints(water = 9, steps = 0, sleepHours = 0.0, medicineTaken = false, stretchMinutes = 0),
        )
    }

    @Test
    fun medicineOff_fourMissionsScore100_andPoints86() {
        val completed = MissionConfig.computeMissionsCompleted(
            water = 8, steps = 5000, sleepHours = 7.0, medicineTaken = true, stretchMinutes = 10, medicineOn = false,
        )
        assertEquals(4, completed.size)
        assertEquals(100, MissionConfig.computeDayScore(completed.size, medicineOn = false))
        assertEquals(
            86,
            MissionConfig.computeDailyPoints(water = 8, steps = 5000, sleepHours = 7.0, medicineTaken = true, stretchMinutes = 10, medicineOn = false),
        )
    }

    @Test
    fun scoresAndRollingHealthAverage() {
        assertEquals(40, MissionConfig.computeDayScore(2, medicineOn = true))
        assertEquals(70, MissionConfig.healthScoreFromScores(listOf(100, 40)))
        assertEquals(0, MissionConfig.healthScoreFromScores(emptyList()))
    }

    @Test
    fun streakRules_consecutive_sameDay_gap_undo_andVisibleAfterGap() {
        assertEquals(4 to "2026-12-28", MissionConfig.computeStreak(3, "2026-12-27", "2026-12-28", true))
        assertEquals(4 to "2026-12-28", MissionConfig.computeStreak(4, "2026-12-28", "2026-12-28", true))
        assertEquals(1 to "2026-12-28", MissionConfig.computeStreak(7, "2026-12-20", "2026-12-28", true))
        assertEquals(6 to "2026-12-27", MissionConfig.computeStreak(7, "2026-12-28", "2026-12-28", false))
        assertEquals(0, MissionConfig.visibleStreak(7, "2026-12-20", "2026-12-29"))
        assertEquals(7, MissionConfig.visibleStreak(7, "2026-12-28", "2026-12-29"))
    }

    @Test
    fun sundayWeekKeyBelongsToPriorMonday() {
        assertEquals("2026-12-28", DateUtils.weekKeyFor("2027-01-03"))
    }

    @Test
    fun inviteCodesAre8CharsWithoutAmbiguousCharacters() {
        repeat(50) {
            val code = DateUtils.generateInviteCode()
            assertEquals(8, code.length)
            assertTrue(DateUtils.isValidInviteCode(code))
            assertFalse(code.contains('0') || code.contains('O') || code.contains('1') || code.contains('I'))
        }
        assertFalse(DateUtils.isValidInviteCode("ABC01234"))
        assertFalse(DateUtils.isValidInviteCode("SHORT"))
    }

    @Test
    fun coinsNeverGoNegative_andStaleWeekPointsReturnZero() {
        val profile = UserProfile(coinsEarned = 20, coinsSpent = 50)
        assertEquals(0L, profile.availableCoins)

        val staleEntry = LeaderboardEntry(weeklyPoints = 400, week = "2026-12-21")
        assertEquals(0L, staleEntry.pointsForWeek("2026-12-28"))
        assertEquals(400L, staleEntry.pointsForWeek("2026-12-21"))
    }

    @Test
    fun weekSummary_tieBreakerPicksMostRecent_andEmptyReturnsNull() {
        assertNull(MissionConfig.summarizeWeek(emptyMap(), "2026-12-28").bestDay)
        val logs = mapOf(
            "2026-12-24" to DailyLog(dateKey = "2026-12-24", water = 8, steps = 5000, sleepHours = 7.0, medicineTaken = true, stretchMinutes = 10),
            "2026-12-27" to DailyLog(dateKey = "2026-12-27", water = 8, steps = 5000, sleepHours = 7.0, medicineTaken = true, stretchMinutes = 10),
        )
        assertEquals("2026-12-27", MissionConfig.summarizeWeek(logs, "2026-12-28", medicineOn = true).bestDay)
    }

    @Test
    fun remindersSchedule_has7WaterTimes_andEmptyWhenDisabled() {
        assertTrue(ReminderScheduler.computeSchedule(ReminderSettings(enabled = false)).isEmpty())
        val items = ReminderScheduler.computeSchedule(
            ReminderSettings(enabled = true, medicineOn = true, medicineTimes = listOf("09:00", "21:00"), sleepTime = "22:30")
        )
        val waterHours = items.filter { it.title == "Paani ka time!" }.map { it.hour }
        assertEquals(listOf(8, 10, 12, 14, 16, 18, 20), waterHours)
        assertTrue(items.any { it.title == "Neend ka time" && it.hour == 22 && it.minute == 30 })
    }
}
