package com.example.features.reports

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.WaterDrop
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.core.i18n.Strings
import com.example.core.widgets.AppCard
import com.example.core.widgets.AppChip
import com.example.core.widgets.AppEmptyState
import com.example.core.widgets.AppPrimaryButton
import com.example.data.DailyLog
import com.example.data.DateUtils
import com.example.data.MissionConfig
import com.example.data.UiState
import com.example.ui.theme.AppTheme
import com.example.ui.theme.Spacing

private enum class MetricTab { WATER, STEPS, SLEEP }

@Composable
fun ReportsScreen(
    activeDayKey: String,
    medicineOn: Boolean,
    logsState: UiState<List<DailyLog>>,
    strings: Strings,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    BackHandler(onBack = onBack)

    var selectedMetric by remember { mutableStateOf(MetricTab.STEPS) }
    val logs = (logsState as? UiState.Success)?.data.orEmpty()
    val byDate = remember(logs) { logs.associateBy { it.dateKey } }
    val last7Keys = remember(activeDayKey) { DateUtils.lastNDaysKeys(7, activeDayKey) }
    val summary = remember(byDate, activeDayKey, medicineOn) {
        MissionConfig.summarizeWeek(byDate, activeDayKey, medicineOn)
    }
    val prevWeekEndKey = remember(activeDayKey) { DateUtils.daysAgoKey(7, activeDayKey) }
    val currentWeekScore = remember(logs, activeDayKey, medicineOn) {
        MissionConfig.computeSevenDayRollingScore(logs, activeDayKey, medicineOn)
    }
    val previousWeekScore = remember(logs, prevWeekEndKey, medicineOn) {
        MissionConfig.computeSevenDayRollingScore(logs, prevWeekEndKey, medicineOn)
    }
    val hasPrevWeekData = remember(logs, prevWeekEndKey) {
        DateUtils.lastNDaysKeys(7, prevWeekEndKey).any { byDate.containsKey(it) }
    }
    val scoreDelta = currentWeekScore - previousWeekScore
    val activeWeekLogs = remember(byDate, last7Keys) { last7Keys.mapNotNull { byDate[it] } }
    val waterAvg = remember(activeWeekLogs) {
        if (activeWeekLogs.isEmpty()) 0.0 else activeWeekLogs.sumOf { it.water }.toDouble() / activeWeekLogs.size
    }
    val sleepAvg = remember(activeWeekLogs) {
        if (activeWeekLogs.isEmpty()) 0.0 else activeWeekLogs.sumOf { it.sleepHours } / activeWeekLogs.size
    }
    val bestDayEntry = summary.bestDay?.let { byDate[it] }
    val bestDayName = summary.bestDay?.let { DateUtils.fullDayName(it) }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier
                .widthIn(max = 600.dp)
                .fillMaxSize(),
        ) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("reports_back_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = "Back",
                            tint = AppTheme.colors.textPrimary,
                        )
                    }
                    Text(
                        text = strings.reportsTitle,
                        style = MaterialTheme.typography.titleLarge,
                        color = AppTheme.colors.textPrimary,
                    )
                }
            }

            if (logsState is UiState.Error) {
                item {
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
                                text = logsState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = AppTheme.colors.error,
                            )
                        }
                        Spacer(Modifier.height(Spacing.md))
                        AppPrimaryButton(
                            text = strings.retry,
                            onClick = onRetry,
                            testTag = "reports_retry_button",
                        )
                    }
                }
            } else if (logs.isEmpty()) {
                item {
                    AppEmptyState(
                        icon = Icons.Rounded.Assessment,
                        title = strings.noDataYet,
                        subtitle = strings.reportsQuickTip,
                        ctaText = strings.backToToday,
                        onCtaClick = onBack,
                    )
                }
            } else {
                // Weekly Health Score hero card with delta
                item {
                    AppCard {
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                                Text(
                                    text = strings.healthScoreLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppTheme.colors.textSecondary,
                                )
                                Text(
                                    text = currentWeekScore.toString(),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = AppTheme.colors.textPrimary,
                                )
                            }
                            if (hasPrevWeekData) {
                                val positive = scoreDelta >= 0
                                val deltaColor = if (positive) AppTheme.colors.success else AppTheme.colors.error
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                ) {
                                    Icon(
                                        imageVector = if (positive) Icons.Rounded.ArrowUpward else Icons.Rounded.ArrowDownward,
                                        contentDescription = if (positive) "Increased" else "Decreased",
                                        tint = deltaColor,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "${if (positive) "+" else ""}$scoreDelta vs last week",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = deltaColor,
                                    )
                                }
                            }
                        }
                    }
                }

                if (bestDayName != null && bestDayEntry != null) {
                    val bestCount = MissionConfig.computeMissionsCompleted(
                        water = bestDayEntry.water,
                        steps = bestDayEntry.steps,
                        sleepHours = bestDayEntry.sleepHours,
                        medicineTaken = bestDayEntry.medicineTaken,
                        stretchMinutes = bestDayEntry.stretchMinutes,
                        medicineOn = medicineOn,
                    ).size
                    item {
                        AppCard(
                            backgroundColor = AppTheme.colors.amberTint,
                            borderColor = AppTheme.colors.amber.copy(alpha = 0.4f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.EmojiEvents,
                                    contentDescription = null,
                                    tint = AppTheme.colors.amberDark,
                                    modifier = Modifier.size(28.dp),
                                )
                                Column {
                                    Text(
                                        text = strings.bestDayLabel(bestDayName),
                                        style = MaterialTheme.typography.titleMedium,
                                        color = AppTheme.colors.amberDark,
                                    )
                                    Text(
                                        text = "${bestDayEntry.points} pts • $bestCount/${MissionConfig.totalMissions(medicineOn)} missions",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = AppTheme.colors.amberDark,
                                    )
                                }
                            }
                        }
                    }
                }

                // 7-day Water & Sleep Average Summary Row
                item {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AppCard(
                            contentPadding = Spacing.md,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.WaterDrop,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = strings.waterAvgLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppTheme.colors.textSecondary,
                                )
                            }
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                text = String.format("%.1f / %d", waterAvg, MissionConfig.WATER_TARGET),
                                style = MaterialTheme.typography.titleLarge,
                                color = AppTheme.colors.textPrimary,
                            )
                        }
                        AppCard(
                            contentPadding = Spacing.md,
                            modifier = Modifier.weight(1f),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Bedtime,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(18.dp),
                                )
                                Text(
                                    text = strings.sleepAvgLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppTheme.colors.textSecondary,
                                )
                            }
                            Spacer(Modifier.height(Spacing.xs))
                            Text(
                                text = String.format("%.1f hrs", sleepAvg),
                                style = MaterialTheme.typography.titleLarge,
                                color = AppTheme.colors.textPrimary,
                            )
                        }
                    }
                }

                // Weekly Metric Bars
                item {
                    AppCard {
                        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            AppChip(
                                label = strings.tabWater,
                                selected = selectedMetric == MetricTab.WATER,
                                onClick = { selectedMetric = MetricTab.WATER },
                            )
                            AppChip(
                                label = strings.tabSteps,
                                selected = selectedMetric == MetricTab.STEPS,
                                onClick = { selectedMetric = MetricTab.STEPS },
                            )
                            AppChip(
                                label = strings.tabSleep,
                                selected = selectedMetric == MetricTab.SLEEP,
                                onClick = { selectedMetric = MetricTab.SLEEP },
                            )
                        }
                        Spacer(Modifier.height(Spacing.lg))

                        val values = last7Keys.map { key ->
                            val l = byDate[key]
                            when (selectedMetric) {
                                MetricTab.WATER -> (l?.water ?: 0L).toFloat()
                                MetricTab.STEPS -> (l?.steps ?: 0L).toFloat()
                                MetricTab.SLEEP -> (l?.sleepHours ?: 0.0).toFloat()
                            }
                        }
                        val target = when (selectedMetric) {
                            MetricTab.WATER -> MissionConfig.WATER_TARGET.toFloat()
                            MetricTab.STEPS -> MissionConfig.STEPS_TARGET.toFloat()
                            MetricTab.SLEEP -> MissionConfig.SLEEP_TARGET.toFloat()
                        }
                        val maxVal = maxOf(target, values.maxOrNull() ?: 1f, 1f)
                        val todayBarColor = MaterialTheme.colorScheme.primary
                        val pastBarColor = AppTheme.colors.tealTint
                        val trackColor = AppTheme.colors.border

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(160.dp),
                        ) {
                            val slotW = size.width / values.size
                            val barW = (slotW * 0.48f).coerceAtMost(36.dp.toPx())
                            values.forEachIndexed { idx, value ->
                                val x = idx * slotW + (slotW - barW) / 2f
                                drawRoundRect(
                                    color = trackColor,
                                    topLeft = Offset(x, 0f),
                                    size = Size(barW, size.height),
                                    cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                )
                                val barH = (value / maxVal).coerceIn(0f, 1f) * size.height
                                if (barH > 0f) {
                                    drawRoundRect(
                                        color = if (idx == values.lastIndex) todayBarColor else pastBarColor,
                                        topLeft = Offset(x, size.height - barH),
                                        size = Size(barW, barH),
                                        cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(Spacing.sm))
                        Row(
                            horizontalArrangement = Arrangement.SpaceAround,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            last7Keys.forEach { key ->
                                Text(
                                    text = DateUtils.shortDayLabel(key).take(2),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppTheme.colors.textSecondary,
                                )
                            }
                        }
                    }
                }

                // Health Score Trend Line
                item {
                    AppCard {
                        Text(
                            text = strings.trendTitle,
                            style = MaterialTheme.typography.titleMedium,
                            color = AppTheme.colors.textPrimary,
                        )
                        Spacer(Modifier.height(Spacing.lg))

                        val scores = summary.scores.map { it.second.toFloat() }
                        val lineColor = MaterialTheme.colorScheme.primary
                        val gridColor = AppTheme.colors.border

                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(140.dp),
                        ) {
                            // Subtle horizontal guides
                            listOf(0f, 0.5f, 1f).forEach { frac ->
                                val y = size.height * frac
                                drawLine(gridColor, Offset(0f, y), Offset(size.width, y), strokeWidth = 1.dp.toPx())
                            }
                            val stepX = if (scores.size > 1) size.width / (scores.size - 1) else size.width
                            val path = Path()
                            scores.forEachIndexed { idx, score ->
                                val x = idx * stepX
                                val y = size.height - (score / 100f) * (size.height - 12.dp.toPx()) - 6.dp.toPx()
                                if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
                            }
                            drawPath(
                                path = path,
                                color = lineColor,
                                style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round),
                            )
                            scores.forEachIndexed { idx, score ->
                                val x = idx * stepX
                                val y = size.height - (score / 100f) * (size.height - 12.dp.toPx()) - 6.dp.toPx()
                                drawCircle(color = lineColor, radius = 4.5.dp.toPx(), center = Offset(x, y))
                            }
                        }

                        Spacer(Modifier.height(Spacing.sm))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            last7Keys.forEach { key ->
                                Text(
                                    text = DateUtils.shortDayLabel(key).take(2),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppTheme.colors.textSecondary,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
