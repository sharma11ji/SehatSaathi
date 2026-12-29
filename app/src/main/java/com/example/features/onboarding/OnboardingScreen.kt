package com.example.features.onboarding

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.stringsFor
import com.example.core.widgets.AppChip
import com.example.core.widgets.AppGhostButton
import com.example.core.widgets.AppPrimaryButton
import com.example.ui.theme.AppTheme
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun OnboardingScreen(
    initialName: String,
    initialLanguage: AppLanguage,
    isBusy: Boolean,
    onLanguagePreview: (AppLanguage) -> Unit,
    onComplete: (name: String, ageGroup: String, goal: String, language: String, skipped: Boolean) -> Unit,
) {
    var step by remember { mutableIntStateOf(0) } // 0, 1, 2 slides + 3 quick info
    var selectedLang by remember { mutableStateOf(initialLanguage) }
    var name by remember { mutableStateOf(initialName) }
    var ageGroup by remember { mutableStateOf("18-30") }
    var goal by remember { mutableStateOf("Daily Wellness") }
    val strings = stringsFor(selectedLang)

    val ageOptions = listOf("18-30", "31-45", "46-60", "60+")
    val goalOptions = listOf("Daily Wellness", "More Steps", "Better Sleep", "Medicine Routine")

    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .windowInsetsPadding(WindowInsets.safeDrawing),
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(horizontal = Spacing.xl, vertical = Spacing.lg),
        ) {
            // Top bar with Skip button
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.xs)) {
                    repeat(4) { idx ->
                        val active = idx == step
                        Box(
                            modifier = Modifier
                                .height(6.dp)
                                .width(if (active) 24.dp else 6.dp)
                                .clip(CircleShape)
                                .background(
                                    if (active) MaterialTheme.colorScheme.primary
                                    else AppTheme.colors.border
                                )
                        )
                    }
                }
                AppGhostButton(
                    text = strings.skip,
                    onClick = { onComplete(name, ageGroup, goal, selectedLang.code, true) },
                    testTag = "onboarding_skip_button",
                )
            }

            // Main step content
            AnimatedContent(
                targetState = step,
                transitionSpec = { fadeIn() togetherWith fadeOut() },
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                label = "onboarding_step",
            ) { currentStep ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState()),
                ) {
                    if (currentStep < 3) {
                        val (imgRes, title, body) = when (currentStep) {
                            0 -> Triple(
                                R.drawable.img_onboard_health_1798511725942,
                                strings.onboardTitle1,
                                strings.onboardBody1,
                            )
                            1 -> Triple(
                                R.drawable.img_onboard_family_1798511726835,
                                strings.onboardTitle2,
                                strings.onboardBody2,
                            )
                            else -> Triple(
                                R.drawable.img_onboard_rewards_1798511725876,
                                strings.onboardTitle3,
                                strings.onboardBody3,
                            )
                        }
                        val previewPainter = if (LocalInspectionMode.current) painterResource(imgRes) else null

                        Surface(
                            shape = RoundedCornerShape(Radii.card),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, AppTheme.colors.border),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            AsyncImage(
                                model = imgRes,
                                contentDescription = title,
                                placeholder = previewPainter,
                                error = previewPainter,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(4f / 3f),
                            )
                        }
                        Spacer(Modifier.height(Spacing.xl))
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = AppTheme.colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(Spacing.sm))
                        Text(
                            text = body,
                            style = MaterialTheme.typography.bodyLarge,
                            color = AppTheme.colors.textSecondary,
                            textAlign = TextAlign.Center,
                        )
                        if (currentStep == 0) {
                            Spacer(Modifier.height(Spacing.xl))
                            Text(
                                text = strings.onboardLanguageTitle,
                                style = MaterialTheme.typography.labelLarge,
                                color = AppTheme.colors.textSecondary,
                            )
                            Spacer(Modifier.height(Spacing.sm))
                            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                AppLanguage.entries.forEach { lang ->
                                    AppChip(
                                        label = lang.label,
                                        selected = lang == selectedLang,
                                        onClick = {
                                            selectedLang = lang
                                            onLanguagePreview(lang)
                                        },
                                        testTag = "onboard_lang_${lang.code}",
                                    )
                                }
                            }
                        }
                    } else {
                        // Step 4: Name + age group + goal
                        Column(
                            verticalArrangement = Arrangement.spacedBy(Spacing.lg),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(
                                text = strings.onboardProfileTitle,
                                style = MaterialTheme.typography.displaySmall,
                                color = AppTheme.colors.textPrimary,
                            )
                            OutlinedTextField(
                                value = name,
                                onValueChange = { name = it.take(40) },
                                label = { Text(strings.onboardNameHint) },
                                singleLine = true,
                                shape = RoundedCornerShape(Radii.button),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = AppTheme.colors.border,
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("onboarding_name_input"),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Text(
                                    text = strings.onboardAgeLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AppTheme.colors.textSecondary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                ) {
                                    ageOptions.forEach { option ->
                                        AppChip(
                                            label = option,
                                            selected = ageGroup == option,
                                            onClick = { ageGroup = option },
                                            testTag = "age_chip_$option",
                                        )
                                    }
                                }
                            }
                            Column(verticalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                                Text(
                                    text = strings.onboardGoalLabel,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = AppTheme.colors.textSecondary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(Spacing.sm),
                                    verticalArrangement = Arrangement.spacedBy(Spacing.xs),
                                ) {
                                    goalOptions.forEach { option ->
                                        AppChip(
                                            label = option,
                                            selected = goal == option,
                                            onClick = { goal = option },
                                            testTag = "goal_chip_$option",
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            Spacer(Modifier.height(Spacing.lg))

            // Single filled primary action button
            AppPrimaryButton(
                text = if (step < 3) strings.next else strings.getStarted,
                loading = isBusy,
                onClick = {
                    if (step < 3) step++
                    else onComplete(name, ageGroup, goal, selectedLang.code, false)
                },
                testTag = "onboarding_next_button",
            )
        }
    }
}
