package com.example.features.profile

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForwardIos
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.Assessment
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Medication
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.Strings
import com.example.core.widgets.AppCard
import com.example.core.widgets.AppChip
import com.example.core.widgets.AppGhostButton
import com.example.core.widgets.AppPrimaryButton
import com.example.core.widgets.AppSecondaryButton
import com.example.core.widgets.AppSkeletonBlock
import com.example.core.widgets.AvatarPreview
import com.example.data.ShopCatalog
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.AppTheme
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@Composable
fun ProfileScreen(
    profileState: UiState<UserProfile?>,
    strings: Strings,
    language: AppLanguage,
    darkMode: Boolean,
    isBusy: Boolean,
    onOpenReports: () -> Unit,
    onEditProfile: (name: String, phone: String, avatarId: String) -> Unit,
    onMedicineToggle: (Boolean) -> Unit,
    onLanguageChanged: (AppLanguage) -> Unit,
    onDarkModeChanged: (Boolean) -> Unit,
    onUpdateReminders: (enabled: Boolean, waterHours: Int, medTimes: List<String>, sleepTime: String) -> Unit,
    onLogout: () -> Unit,
    onDeleteAccount: () -> Unit,
) {
    val context = LocalContext.current
    var showEditDialog by remember { mutableStateOf(false) }
    var showRemindersDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    val profile = (profileState as? UiState.Success)?.data

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        if (granted && profile != null) {
            onUpdateReminders(true, profile.waterIntervalHours.toInt(), profile.medicineTimes, profile.sleepTime)
        }
    }

    if (profileState is UiState.Loading || profile == null) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.md), modifier = Modifier.fillMaxSize().padding(Spacing.lg)) {
            AppSkeletonBlock(height = 110.dp)
            AppSkeletonBlock(height = 80.dp)
            AppSkeletonBlock(height = 80.dp)
        }
        return
    }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            contentPadding = PaddingValues(Spacing.lg),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
        ) {
            item {
                Text(strings.profileTitle, style = MaterialTheme.typography.displaySmall, color = AppTheme.colors.textPrimary)
            }

            // Profile Header Card
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        AvatarPreview(
                            avatarId = profile.avatarId,
                            equippedHat = profile.equippedHat,
                            equippedOutfit = profile.equippedOutfit,
                            equippedBg = profile.equippedBg,
                            equippedBadge = profile.equippedBadge,
                            size = 64.dp,
                        )
                        Spacer(Modifier.width(Spacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(profile.name, style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.textPrimary)
                            Text(
                                text = if (profile.phone.isNotBlank()) profile.phone else profile.healthGoal,
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary,
                            )
                        }
                        IconButton(onClick = { showEditDialog = true }, modifier = Modifier.testTag("edit_profile_button")) {
                            Icon(Icons.Rounded.Edit, contentDescription = strings.editProfile, tint = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Weekly Report Link
            item {
                AppCard(onClick = onOpenReports, modifier = Modifier.testTag("open_reports_card")) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).background(AppTheme.colors.tealTint)) {
                            Icon(Icons.Rounded.Assessment, contentDescription = null, tint = AppTheme.colors.tealText, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(Spacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.weeklyReportTitle, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                            Text(strings.weeklyReportSub, style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary)
                        }
                        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = AppTheme.colors.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Medicine Mission Toggle (when off: 4 missions, max score 100, max pts 86)
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).background(AppTheme.colors.tealTint)) {
                            Icon(Icons.Rounded.Medication, contentDescription = null, tint = AppTheme.colors.tealText, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(Spacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.missionMedicine, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                            Text(
                                text = if (profile.medicineOn) "5 daily missions (max 101 pts)" else "4 daily missions (max 86 pts)",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = profile.medicineOn,
                            onCheckedChange = onMedicineToggle,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("medicine_toggle_switch"),
                        )
                    }
                }
            }

            // Reminders Card
            item {
                AppCard(onClick = { showRemindersDialog = true }, modifier = Modifier.testTag("reminders_card")) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(40.dp).clip(CircleShape).background(AppTheme.colors.tealTint)) {
                            Icon(Icons.Rounded.Notifications, contentDescription = null, tint = AppTheme.colors.tealText, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(Spacing.md))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(strings.remindersTitle, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                            Text(
                                text = "Water 8am–8pm • Sleep ${profile.sleepTime}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = AppTheme.colors.textSecondary,
                            )
                        }
                        Switch(
                            checked = profile.remindersEnabled,
                            onCheckedChange = { enable ->
                                if (enable && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                    ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED
                                ) {
                                    notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                } else {
                                    onUpdateReminders(enable, profile.waterIntervalHours.toInt(), profile.medicineTimes, profile.sleepTime)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("reminders_switch"),
                        )
                    }
                }
            }

            // Language Card
            item {
                AppCard {
                    Text(strings.languageLabel, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                    Spacer(Modifier.height(Spacing.sm))
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                        AppLanguage.entries.forEach { lang ->
                            AppChip(
                                label = lang.label,
                                selected = lang == language,
                                onClick = { onLanguageChanged(lang) },
                                testTag = "profile_lang_${lang.code}",
                            )
                        }
                    }
                }
            }

            // Dark Mode Toggle
            item {
                AppCard {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.DarkMode, contentDescription = null, tint = AppTheme.colors.textSecondary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(Spacing.md))
                        Text(strings.darkModeLabel, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary, modifier = Modifier.weight(1f))
                        Switch(
                            checked = darkMode,
                            onCheckedChange = onDarkModeChanged,
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary,
                            ),
                            modifier = Modifier.testTag("dark_mode_switch"),
                        )
                    }
                }
            }

            // Privacy Policy
            item {
                AppCard(onClick = { showPrivacyDialog = true }) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Rounded.PrivacyTip, contentDescription = null, tint = AppTheme.colors.textSecondary, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(Spacing.md))
                        Text(strings.privacyPolicy, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary, modifier = Modifier.weight(1f))
                        Icon(Icons.AutoMirrored.Rounded.ArrowForwardIos, contentDescription = null, tint = AppTheme.colors.textSecondary, modifier = Modifier.size(16.dp))
                    }
                }
            }

            // Logout
            item {
                Spacer(Modifier.height(Spacing.xs))
                AppSecondaryButton(
                    text = strings.logout,
                    leadingIcon = Icons.AutoMirrored.Rounded.Logout,
                    onClick = onLogout,
                    testTag = "logout_button",
                )
            }

            // Delete Account (requires Google re-authentication first)
            item {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth()) {
                    AppGhostButton(
                        text = "Delete account",
                        color = AppTheme.colors.error,
                        onClick = { showDeleteDialog = true },
                        testTag = "delete_account_button",
                    )
                }
            }
        }
    }

    if (showEditDialog) {
        var name by remember { mutableStateOf(profile.name) }
        var phone by remember { mutableStateOf(profile.phone) }
        var avatarId by remember { mutableStateOf(profile.avatarId) }
        AlertDialog(
            onDismissRequest = { showEditDialog = false },
            title = { Text(strings.editProfile) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    OutlinedTextField(value = name, onValueChange = { name = it.take(40) }, label = { Text(strings.onboardNameHint) }, singleLine = true, shape = RoundedCornerShape(Radii.button), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = phone, onValueChange = { phone = it.take(16) }, label = { Text(strings.phoneOptional) }, singleLine = true, shape = RoundedCornerShape(Radii.button), modifier = Modifier.fillMaxWidth())
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.sm), modifier = Modifier.fillMaxWidth()) {
                        ShopCatalog.avatarPresets.forEach { (id, label) ->
                            AppChip(label = label.take(5), selected = avatarId == id, onClick = { avatarId = id })
                        }
                    }
                }
            },
            confirmButton = {
                AppPrimaryButton(strings.save, { showEditDialog = false; onEditProfile(name, phone, avatarId) }, Modifier.width(120.dp))
            },
            dismissButton = { AppGhostButton(strings.cancel, { showEditDialog = false }) },
        )
    }

    if (showRemindersDialog) {
        var waterHours by remember { mutableIntStateOf(profile.waterIntervalHours.toInt().coerceIn(1, 6)) }
        var medTimesText by remember { mutableStateOf(profile.medicineTimes.joinToString(", ")) }
        var sleepTime by remember { mutableStateOf(profile.sleepTime) }
        AlertDialog(
            onDismissRequest = { showRemindersDialog = false },
            title = { Text(strings.remindersTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.md)) {
                    Text(strings.remindersWater(waterHours), style = MaterialTheme.typography.titleSmall)
                    Slider(value = waterHours.toFloat(), onValueChange = { waterHours = it.toInt().coerceIn(1, 6) }, valueRange = 1f..6f, steps = 4)
                    OutlinedTextField(value = medTimesText, onValueChange = { medTimesText = it.take(40) }, label = { Text("${strings.remindersMedicine} (09:00, 21:00)") }, singleLine = true, shape = RoundedCornerShape(Radii.button), modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = sleepTime, onValueChange = { sleepTime = it.take(8) }, label = { Text(strings.remindersSleep(sleepTime)) }, singleLine = true, shape = RoundedCornerShape(Radii.button), modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                AppPrimaryButton(
                    strings.save,
                    {
                        showRemindersDialog = false
                        val medList = medTimesText.split(",").map { it.trim() }.filter { it.isNotEmpty() }
                        onUpdateReminders(profile.remindersEnabled, waterHours, medList, sleepTime)
                    },
                    Modifier.width(120.dp),
                )
            },
            dismissButton = { AppGhostButton(strings.cancel, { showRemindersDialog = false }) },
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(strings.privacyPolicy) },
            text = { Text(strings.privacyPolicyBody, style = MaterialTheme.typography.bodyMedium, color = AppTheme.colors.textSecondary) },
            confirmButton = { AppGhostButton(strings.done, { showPrivacyDialog = false }) },
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            icon = { Icon(Icons.Rounded.DeleteForever, contentDescription = null, tint = AppTheme.colors.error) },
            title = { Text("Delete account?") },
            text = {
                Text(
                    "We will ask you to confirm with Google Sign-In first. If verified, your profile, daily health logs, and family leaderboard entry will be permanently deleted.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AppTheme.colors.textSecondary,
                )
            },
            confirmButton = {
                AppGhostButton(
                    text = if (isBusy) "Deleting..." else "Verify & Delete",
                    color = AppTheme.colors.error,
                    onClick = { showDeleteDialog = false; onDeleteAccount() },
                    testTag = "confirm_delete_account_button",
                )
            },
            dismissButton = { AppGhostButton(strings.cancel, { showDeleteDialog = false }) },
        )
    }
}
