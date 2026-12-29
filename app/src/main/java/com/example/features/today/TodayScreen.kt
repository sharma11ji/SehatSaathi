package com.example.features.today

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.i18n.Strings
import com.example.core.widgets.AppCard
import com.example.core.widgets.AppCoinBadge
import com.example.core.widgets.AppGhostButton
import com.example.core.widgets.AppPrimaryButton
import com.example.core.widgets.AppProgressRing
import com.example.core.widgets.AppSecondaryButton
import com.example.core.widgets.AppSkeletonBlock
import com.example.core.widgets.AppStreakPill
import com.example.core.widgets.AvatarPreview
import com.example.core.widgets.ConfettiBurst
import com.example.data.DailyLog
import com.example.data.MissionConfig
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.AppTheme
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TodayScreen(
    activeDayKey: String,
    profileState: UiState<UserProfile?>,
    logsState: UiState<List<DailyLog>>,
    strings: Strings,
    isRefreshing: Boolean,
    confettiTrigger: Int,
    coinPopEvent: Int,
    lastCoinDelta: Int,
    onRefresh: () -> Unit,
    onAddWater: () -> Unit,
    onUndoWater: () -> Unit,
    onUpdateSteps: (Long) -> Unit,
    onUpdateSleep: (Double) -> Unit,
    onToggleMedicine: () -> Unit,
    onAddStretch: (Long) -> Unit,
    onRetry: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    var showStepsDialog by remember { mutableStateOf(false) }
    var showSleepDialog by remember { mutableStateOf(false) }
    var showStretchDialog by remember { mutableStateOf(false) }
    var showCoinPop by remember { mutableStateOf(false) }

    LaunchedEffect(coinPopEvent) {
        if (coinPopEvent > 0) {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            showCoinPop = true
            delay(1400)
            showCoinPop = false
        }
    }

    val profile = (profileState as? UiState.Success)?.data
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val todayLog = logs.firstOrNull { it.dateKey == activeDayKey } ?: DailyLog(dateKey = activeDayKey)

    PullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = onRefresh,
        modifier = Modifier.fillMaxSize(),
    ) {
        when {
            profileState is UiState.Loading || logsState is UiState.Loading -> {
                LazyColumn(
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    item { AppSkeletonBlock(height = 44.dp) }
                    item { AppSkeletonBlock(height = 200.dp) }
                    items(5) { AppSkeletonBlock(height = 76.dp) }
                }
            }

            profileState is UiState.Error -> {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxSize().padding(Spacing.xl)) {
                    AppCard {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ErrorOutline,
                                contentDescription = "Error",
                                tint = AppTheme.colors.error,
                                modifier = Modifier.size(22.dp),
                            )
                            Text(
                                text = profileState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = AppTheme.colors.error,
                            )
                        }
                        Spacer(Modifier.height(Spacing.md))
                        AppPrimaryButton(text = strings.retry, onClick = onRetry, testTag = "today_retry_button")
                    }
                }
            }

            else -> {
                val safeProfile = profile ?: UserProfile()
                val medOn = safeProfile.medicineOn
                val totalMissions = MissionConfig.totalMissions(medOn)
                val completedList = MissionConfig.computeMissionsCompleted(
                    todayLog.water, todayLog.steps, todayLog.sleepHours, todayLog.medicineTaken, todayLog.stretchMinutes, medOn
                )
                val visibleStreak = MissionConfig.visibleStreak(safeProfile.streak.toInt(), safeProfile.lastActiveDate, activeDayKey)
                val streakAtRisk = completedList.isEmpty() && visibleStreak > 0
                val dayScore = MissionConfig.computeDayScore(completedList.size, medOn)
                val heroScore = if (logs.isNotEmpty()) {
                    MissionConfig.computeSevenDayRollingScore(logs, activeDayKey, medOn)
                } else dayScore

                Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
                    LazyColumn(
                        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                    ) {
                        // Greeting Header + Coin Balance
                        item {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "${strings.greeting}, ${safeProfile.name.substringBefore(" ")}",
                                        style = MaterialTheme.typography.titleLarge,
                                        color = AppTheme.colors.textPrimary,
                                    )
                                    Text(
                                        text = strings.offlineSyncNote,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AppTheme.colors.textSecondary,
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                ) {
                                    AppCoinBadge(coins = safeProfile.availableCoins)
                                    AvatarPreview(
                                        avatarId = safeProfile.avatarId,
                                        equippedHat = safeProfile.equippedHat,
                                        equippedOutfit = safeProfile.equippedOutfit,
                                        equippedBg = safeProfile.equippedBg,
                                        equippedBadge = safeProfile.equippedBadge,
                                        size = 40.dp,
                                    )
                                }
                            }
                        }

                        // Hero Health Score Ring Card
                        item {
                            AppCard(contentPadding = Spacing.xl) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                                    ConfettiBurst(trigger = confettiTrigger, modifier = Modifier.size(180.dp))
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                                    ) {
                                        AppProgressRing(
                                            progress = heroScore / 100f,
                                            size = 152.dp,
                                            strokeWidth = 12.dp,
                                        ) {
                                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                                Text(
                                                    text = heroScore.toString(),
                                                    style = MaterialTheme.typography.displaySmall,
                                                    color = AppTheme.colors.textPrimary,
                                                )
                                                Text(
                                                    text = strings.healthScoreLabel,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = AppTheme.colors.textSecondary,
                                                )
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                        ) {
                                            AppStreakPill(
                                                days = visibleStreak,
                                                unitLabel = strings.streakDays,
                                                atRisk = streakAtRisk,
                                            )
                                            AnimatedVisibility(
                                                visible = showCoinPop && lastCoinDelta > 0,
                                                enter = fadeIn() + scaleIn(),
                                                exit = fadeOut(),
                                            ) {
                                                Surface(
                                                    shape = RoundedCornerShape(Radii.pill),
                                                    color = AppTheme.colors.successTint,
                                                ) {
                                                    Text(
                                                        text = strings.earnedCoinsToast(lastCoinDelta),
                                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                                        color = AppTheme.colors.success,
                                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
                                                    )
                                                }
                                            }
                                        }

                                        if (streakAtRisk) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.WarningAmber,
                                                    contentDescription = null,
                                                    tint = AppTheme.colors.amberDark,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Text(
                                                    text = strings.streakRisk,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = AppTheme.colors.amberDark,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Section Header
                        item {
                            Spacer(Modifier.height(Spacing.xs))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = strings.missionsTitle,
                                    style = MaterialTheme.typography.titleLarge,
                                    color = AppTheme.colors.textPrimary,
                                )
                                Text(
                                    text = "${completedList.size} / $totalMissions ${strings.missionDoneLabel}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }

                        // Mission 1: Water with Undo (-) support
                        item {
                            MissionCard(
                                icon = Icons.Rounded.WaterDrop,
                                title = strings.missionWater,
                                subtitle = strings.missionWaterSub(todayLog.water.toInt(), MissionConfig.WATER_TARGET),
                                progress = todayLog.water.toFloat() / MissionConfig.WATER_TARGET,
                                completed = todayLog.water >= MissionConfig.WATER_TARGET,
                                pointsLabel = "+${MissionConfig.POINTS_PER_WATER_GLASS}",
                                onClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onAddWater()
                                },
                                extraAction = if (todayLog.water > 0L) {
                                    {
                                        IconButton(
                                            onClick = onUndoWater,
                                            modifier = Modifier.testTag("water_undo_button"),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Remove,
                                                contentDescription = "Undo 1 glass",
                                                tint = AppTheme.colors.textSecondary,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                } else null,
                                testTag = "mission_water_card",
                            )
                        }

                        // Mission 2: Steps
                        item {
                            MissionCard(
                                icon = Icons.AutoMirrored.Rounded.DirectionsWalk,
                                title = strings.missionSteps,
                                subtitle = strings.missionStepsSub(todayLog.steps.toInt(), MissionConfig.STEPS_TARGET),
                                progress = todayLog.steps.toFloat() / MissionConfig.STEPS_TARGET,
                                completed = todayLog.steps >= MissionConfig.STEPS_TARGET,
                                pointsLabel = "+${MissionConfig.POINTS_STEPS_COMPLETE}",
                                onClick = { showStepsDialog = true },
                                testTag = "mission_steps_card",
                            )
                        }

                        // Mission 3: Sleep
                        item {
                            MissionCard(
                                icon = Icons.Rounded.Bedtime,
                                title = strings.missionSleep,
                                subtitle = strings.missionSleepSub(todayLog.sleepHours, MissionConfig.SLEEP_TARGET),
                                progress = (todayLog.sleepHours / MissionConfig.SLEEP_TARGET).toFloat(),
                                completed = todayLog.sleepHours >= MissionConfig.SLEEP_TARGET,
                                pointsLabel = "+${MissionConfig.POINTS_SLEEP_COMPLETE}",
                                onClick = { showSleepDialog = true },
                                testTag = "mission_sleep_card",
                            )
                        }

                        // Mission 4: Medicine (hidden when medicineOn == false)
                        if (medOn) {
                            item {
                                MissionCard(
                                    icon = Icons.Rounded.Medication,
                                    title = strings.missionMedicine,
                                    subtitle = if (todayLog.medicineTaken) strings.missionMedicineDone else strings.missionMedicinePending,
                                    progress = if (todayLog.medicineTaken) 1f else 0f,
                                    completed = todayLog.medicineTaken,
                                    pointsLabel = "+${MissionConfig.POINTS_MEDICINE_COMPLETE}",
                                    onClick = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onToggleMedicine()
                                    },
                                    testTag = "mission_medicine_card",
                                )
                            }
                        }

                        // Mission 5: Stretching (10-min timer)
                        item {
                            MissionCard(
                                icon = Icons.Rounded.SelfImprovement,
                                title = strings.missionStretch,
                                subtitle = strings.missionStretchSub(todayLog.stretchMinutes.toInt(), MissionConfig.STRETCH_TARGET_MIN),
                                progress = todayLog.stretchMinutes.toFloat() / MissionConfig.STRETCH_TARGET_MIN,
                                completed = todayLog.stretchMinutes >= MissionConfig.STRETCH_TARGET_MIN,
                                pointsLabel = "+${MissionConfig.POINTS_STRETCH_COMPLETE}",
                                onClick = { showStretchDialog = true },
                                testTag = "mission_stretch_card",
                            )
                        }

                        item { Spacer(Modifier.height(Spacing.lg)) }
                    }
                }
            }
        }
    }

    if (showStepsDialog) {
        StepsEntryDialog(todayLog.steps, strings, { showStepsDialog = false }) { steps ->
            showStepsDialog = false
            onUpdateSteps(steps)
        }
    }
    if (showSleepDialog) {
        SleepEntryDialog(todayLog.sleepHours, strings, { showSleepDialog = false }) { hrs ->
            showSleepDialog = false
            onUpdateSleep(hrs)
        }
    }
    if (showStretchDialog) {
        StretchTimerDialog(strings, { showStretchDialog = false }) { mins ->
            showStretchDialog = false
            onAddStretch(mins)
        }
    }
}

@Composable
private fun MissionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    progress: Float,
    completed: Boolean,
    pointsLabel: String,
    onClick: () -> Unit,
    extraAction: (@Composable () -> Unit)? = null,
    testTag: String,
) {
    AppCard(
        onClick = onClick,
        borderColor = if (completed) AppTheme.colors.success.copy(alpha = 0.45f) else AppTheme.colors.border,
        contentPadding = Spacing.md + 2.dp,
        modifier = Modifier.testTag(testTag),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(if (completed) AppTheme.colors.successTint else AppTheme.colors.tealTint),
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = if (completed) AppTheme.colors.success else AppTheme.colors.tealText,
                    modifier = Modifier.size(20.dp),
                )
            }
            Spacer(Modifier.width(Spacing.md))
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs + 2.dp),
                ) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                    if (!completed) {
                        Surface(
                            shape = RoundedCornerShape(Radii.pill),
                            color = AppTheme.colors.amberTint,
                        ) {
                            Text(
                                text = pointsLabel,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = AppTheme.colors.amberDark,
                                modifier = Modifier.padding(horizontal = Spacing.xs + 2.dp, vertical = 2.dp),
                            )
                        }
                    }
                }
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (completed) AppTheme.colors.success else AppTheme.colors.textSecondary,
                )
            }
            if (extraAction != null) extraAction()
            Spacer(Modifier.width(Spacing.xs))
            if (completed) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(36.dp).clip(CircleShape).background(AppTheme.colors.success),
                ) {
                    Icon(Icons.Rounded.Check, contentDescription = "Completed", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            } else {
                AppProgressRing(progress = progress, size = 38.dp, strokeWidth = 3.5.dp)
            }
        }
    }
}

@Composable
private fun StepsEntryDialog(currentSteps: Long, strings: Strings, onDismiss: () -> Unit, onSave: (Long) -> Unit) {
    var text by remember { mutableStateOf(if (currentSteps > 0L) currentSteps.toString() else "") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.logStepsTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                OutlinedTextField(
                    value = text,
                    onValueChange = { if (it.all(Char::isDigit) && it.length <= 6) text = it },
                    label = { Text(strings.missionSteps) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    shape = RoundedCornerShape(Radii.button),
                    modifier = Modifier.fillMaxWidth().testTag("steps_input"),
                )
                AppSecondaryButton(
                    text = "+1,000 ${strings.missionSteps}",
                    onClick = { text = ((text.toLongOrNull() ?: currentSteps) + 1000L).toString() },
                )
            }
        },
        confirmButton = {
            AppPrimaryButton(strings.save, { onSave(text.toLongOrNull() ?: currentSteps) }, Modifier.width(120.dp), testTag = "steps_save_button")
        },
        dismissButton = { AppGhostButton(strings.cancel, onDismiss) },
    )
}

@Composable
private fun SleepEntryDialog(currentSleep: Double, strings: Strings, onDismiss: () -> Unit, onSave: (Double) -> Unit) {
    var hours by remember { mutableFloatStateOf(if (currentSleep > 0.0) currentSleep.toFloat() else 7.0f) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.logSleepTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                Text(String.format("%.1f hrs", hours), style = MaterialTheme.typography.displaySmall, color = MaterialTheme.colorScheme.primary)
                Slider(
                    value = hours,
                    onValueChange = { hours = it },
                    valueRange = 0f..12f,
                    steps = 23,
                    colors = SliderDefaults.colors(thumbColor = MaterialTheme.colorScheme.primary, activeTrackColor = MaterialTheme.colorScheme.primary),
                )
            }
        },
        confirmButton = {
            AppPrimaryButton(strings.save, { onSave(Math.round(hours * 2.0) / 2.0) }, Modifier.width(120.dp), testTag = "sleep_save_button")
        },
        dismissButton = { AppGhostButton(strings.cancel, onDismiss) },
    )
}

@Composable
private fun StretchTimerDialog(strings: Strings, onDismiss: () -> Unit, onCompleteMinutes: (Long) -> Unit) {
    var totalSeconds by remember { mutableIntStateOf(10 * 60) }
    var running by remember { mutableStateOf(false) }

    LaunchedEffect(running) {
        while (running && totalSeconds > 0) {
            delay(1000L)
            totalSeconds -= 1
        }
        if (totalSeconds == 0 && running) {
            running = false
            onCompleteMinutes(10L)
        }
    }

    val mins = totalSeconds / 60
    val secs = totalSeconds % 60
    val elapsedMins = ((600 - totalSeconds) / 60).coerceAtLeast(1)

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.stretchTimerTitle, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(Spacing.lg), modifier = Modifier.fillMaxWidth()) {
                AppProgressRing(progress = (600 - totalSeconds) / 600f, size = 128.dp, strokeWidth = 8.dp) {
                    Text(String.format("%02d:%02d", mins, secs), style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.textPrimary)
                }
                AppSecondaryButton(if (running) strings.pause else strings.start, { running = !running }, testTag = "stretch_toggle_button")
            }
        },
        confirmButton = {
            AppPrimaryButton(
                strings.completeStretchNow,
                { onCompleteMinutes(if (totalSeconds < 540) elapsedMins.toLong() else 10L) },
                testTag = "stretch_complete_button",
            )
        },
        dismissButton = { AppGhostButton(strings.cancel, onDismiss) },
    )
}
