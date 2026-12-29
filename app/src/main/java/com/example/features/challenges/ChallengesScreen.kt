package com.example.features.challenges

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.core.i18n.Strings
import com.example.core.widgets.AppCard
import com.example.core.widgets.AppEmptyState
import com.example.core.widgets.AppGhostButton
import com.example.core.widgets.AppPrimaryButton
import com.example.core.widgets.AppSecondaryButton
import com.example.core.widgets.AppSkeletonBlock
import com.example.core.widgets.AvatarPreview
import com.example.data.DateUtils
import com.example.data.FamilyGroup
import com.example.data.LeaderboardEntry
import com.example.data.UiState
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.AppTheme
import com.example.ui.theme.Radii
import com.example.ui.theme.Sizing
import com.example.ui.theme.Spacing
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealTintDark

@Composable
fun ChallengesScreen(
    activeDayKey: String,
    currentUserId: String,
    familyState: UiState<FamilyGroup?>,
    leaderboardState: UiState<List<LeaderboardEntry>>,
    strings: Strings,
    isBusy: Boolean,
    onCreateFamily: (String) -> Unit,
    onJoinFamily: (String) -> Unit,
    onLeaveFamily: () -> Unit,
    onRetry: () -> Unit,
) {
    val context = LocalContext.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var showJoinDialog by remember { mutableStateOf(false) }
    var showLeaveConfirm by remember { mutableStateOf(false) }

    val currentWeek = remember(activeDayKey) { DateUtils.weekKeyFor(activeDayKey) }
    val family = (familyState as? UiState.Success)?.data
    val rawEntries = (leaderboardState as? UiState.Success)?.data.orEmpty()
    // Reset stale previous-week points to 0 and sort by current week's points
    val entries = remember(rawEntries, currentWeek) {
        rawEntries
            .sortedByDescending { it.pointsForWeek(currentWeek) }
            .take(10)
    }
    val leaderPoints = entries.firstOrNull()?.pointsForWeek(currentWeek)?.coerceAtLeast(1L) ?: 1L
    val myRank = entries.indexOfFirst { it.id == currentUserId }.let { if (it >= 0) it + 1 else 1 }

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        when {
            familyState is UiState.Loading -> {
                LazyColumn(
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                ) {
                    item { AppSkeletonBlock(height = 140.dp) }
                    item { AppSkeletonBlock(height = 100.dp) }
                    items(3) { AppSkeletonBlock(height = 68.dp) }
                }
            }

            familyState is UiState.Error -> {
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
                                text = familyState.message,
                                color = AppTheme.colors.error,
                                style = MaterialTheme.typography.bodyLarge,
                            )
                        }
                        Spacer(Modifier.height(Spacing.md))
                        AppPrimaryButton(
                            text = strings.retry,
                            onClick = onRetry,
                            testTag = "challenges_retry_button",
                        )
                    }
                }
            }

            family == null -> {
                Column(
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxSize().padding(Spacing.xl),
                ) {
                    AppEmptyState(
                        icon = Icons.Rounded.Groups,
                        title = strings.noFamilyTitle,
                        subtitle = strings.noFamilySub,
                        ctaText = strings.createFamily,
                        onCtaClick = { showCreateDialog = true },
                    )
                    Spacer(Modifier.height(Spacing.sm))
                    AppSecondaryButton(
                        text = strings.joinFamily,
                        onClick = { showJoinDialog = true },
                        modifier = Modifier.padding(horizontal = Spacing.xl),
                        testTag = "join_family_button",
                    )
                }
            }

            else -> {
                LazyColumn(
                    contentPadding = PaddingValues(Spacing.lg),
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.widthIn(max = 600.dp).fillMaxSize(),
                ) {
                    item {
                        Text(strings.challengesTitle, style = MaterialTheme.typography.displaySmall, color = AppTheme.colors.textPrimary)
                    }

                    // Family Group Card (solid teal hero surface with white text)
                    item {
                        val cardBg = if (AppTheme.colors.isDark) TealTintDark else TealDark
                        val cardBorder = if (AppTheme.colors.isDark) Color.White.copy(alpha = 0.16f) else TealDark
                        AppCard(
                            backgroundColor = cardBg,
                            borderColor = cardBorder,
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = strings.familyCardTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = Color.White.copy(alpha = 0.85f),
                                    )
                                    Text(
                                        text = family.name,
                                        style = MaterialTheme.typography.titleLarge,
                                        color = Color.White,
                                    )
                                    Spacer(Modifier.height(Spacing.xs))
                                    Surface(
                                        shape = RoundedCornerShape(Radii.pill),
                                        color = Color.White.copy(alpha = 0.16f),
                                    ) {
                                        Text(
                                            text = strings.inviteCodeLabel(family.inviteCode),
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs),
                                        )
                                    }
                                }
                                Box(modifier = Modifier.width(88.dp).height(44.dp)) {
                                    entries.take(3).forEachIndexed { idx, entry ->
                                        AvatarPreview(
                                            avatarId = entry.avatarId,
                                            equippedHat = entry.equippedHat,
                                            size = 38.dp,
                                            modifier = Modifier.align(Alignment.CenterEnd).offset(x = (-(idx * 20)).dp),
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(Spacing.lg))
                            OutlinedButton(
                                onClick = {
                                    val shareText = "Join our ${family.name} on SehatSaathi! Use 8-character invite code: ${family.inviteCode}"
                                    val sendIntent = Intent(Intent.ACTION_SEND).apply {
                                        type = "text/plain"
                                        putExtra(Intent.EXTRA_TEXT, shareText)
                                        setPackage("com.whatsapp")
                                    }
                                    runCatching { context.startActivity(sendIntent) }.onFailure {
                                        context.startActivity(
                                            Intent.createChooser(
                                                Intent(Intent.ACTION_SEND).apply {
                                                    type = "text/plain"
                                                    putExtra(Intent.EXTRA_TEXT, shareText)
                                                },
                                                strings.inviteWhatsApp,
                                            )
                                        )
                                    }
                                },
                                shape = RoundedCornerShape(Radii.button),
                                border = BorderStroke(1.5.dp, Color.White.copy(alpha = 0.85f)),
                                colors = ButtonDefaults.outlinedButtonColors(
                                    containerColor = Color.White.copy(alpha = 0.12f),
                                    contentColor = Color.White,
                                ),
                                contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = Sizing.buttonHeight)
                                    .testTag("invite_whatsapp_button"),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Share,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(Modifier.width(Spacing.sm))
                                Text(
                                    text = strings.inviteWhatsApp,
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                )
                            }
                        }
                    }

                    // Weekly Challenge Card
                    item {
                        val myPoints = entries.firstOrNull { it.id == currentUserId }?.pointsForWeek(currentWeek) ?: 0L
                        val myRatio = (myPoints.toFloat() / leaderPoints.toFloat()).coerceIn(0f, 1f)
                        AppCard {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(Spacing.md),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier.size(44.dp).background(AppTheme.colors.amberTint, RoundedCornerShape(Radii.button)),
                                ) {
                                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = AppTheme.colors.amberDark, modifier = Modifier.size(24.dp))
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(strings.weeklyChallengeLabel, style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.textSecondary)
                                    Text(family.weekChallengeTitle, style = MaterialTheme.typography.titleMedium, color = AppTheme.colors.textPrimary)
                                    Text(strings.daysLeft(DateUtils.daysLeftInWeek(activeDayKey)), style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.amberDark)
                                }
                                Surface(shape = RoundedCornerShape(Radii.pill), color = AppTheme.colors.tealTint) {
                                    Text(
                                        strings.yourRank(myRank),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = AppTheme.colors.tealText,
                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp),
                                    )
                                }
                            }
                            Spacer(Modifier.height(Spacing.md))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(Radii.pill))
                                    .background(AppTheme.colors.border),
                            ) {
                                if (myRatio > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(myRatio)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(Radii.pill))
                                            .background(MaterialTheme.colorScheme.primary),
                                    )
                                }
                            }
                            Spacer(Modifier.height(Spacing.xs))
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = "Aap: $myPoints pts",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppTheme.colors.textSecondary,
                                )
                                Text(
                                    text = "Leader: ${if (entries.isEmpty()) 0 else leaderPoints} pts",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = AppTheme.colors.textSecondary,
                                )
                            }
                        }
                    }

                    // Leaderboard Header + Privacy Notice
                    item {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text(strings.leaderboardTitle, style = MaterialTheme.typography.titleLarge, color = AppTheme.colors.textPrimary)
                            Icon(Icons.Rounded.Lock, contentDescription = strings.leaderboardPrivacyNote, tint = AppTheme.colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                        Spacer(Modifier.height(Spacing.xs))
                        Text(strings.leaderboardPrivacyNote, style = MaterialTheme.typography.labelMedium, color = AppTheme.colors.textSecondary)
                    }

                    itemsIndexed(entries, key = { _, item -> item.id }) { index, entry ->
                        val isMe = entry.id == currentUserId
                        val pts = entry.pointsForWeek(currentWeek)
                        val ratio = (pts.toFloat() / leaderPoints.toFloat()).coerceIn(0f, 1f)

                        AppCard(
                            backgroundColor = if (isMe) AppTheme.colors.tealTint else MaterialTheme.colorScheme.surface,
                            borderColor = if (isMe) MaterialTheme.colorScheme.primary else AppTheme.colors.border,
                            contentPadding = Spacing.md,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    text = "#${index + 1}",
                                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                    color = if (index == 0 && pts > 0) AppTheme.colors.amberDark else AppTheme.colors.textSecondary,
                                    modifier = Modifier.width(34.dp),
                                )
                                AvatarPreview(avatarId = entry.avatarId, equippedHat = entry.equippedHat, size = 40.dp)
                                Spacer(Modifier.width(Spacing.md))
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                                        Text(
                                            text = entry.name + if (isMe) " (You)" else "",
                                            style = MaterialTheme.typography.titleMedium,
                                            color = if (isMe) AppTheme.colors.tealText else AppTheme.colors.textPrimary,
                                        )
                                        Text(
                                            text = "$pts pts",
                                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (isMe) AppTheme.colors.tealText else AppTheme.colors.textPrimary,
                                        )
                                    }
                                    Spacer(Modifier.height(Spacing.xs))
                                    // Ratio bar = member points / leader points
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(Radii.pill))
                                            .background(AppTheme.colors.border),
                                    ) {
                                        if (ratio > 0f) {
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxWidth(ratio)
                                                    .fillMaxHeight()
                                                    .clip(RoundedCornerShape(Radii.pill))
                                                    .background(MaterialTheme.colorScheme.primary),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.fillMaxWidth().padding(top = Spacing.sm)) {
                            AppGhostButton(
                                text = strings.leaveFamily,
                                onClick = { showLeaveConfirm = true },
                                color = AppTheme.colors.error,
                                testTag = "leave_family_button",
                            )
                        }
                    }
                }
            }
        }
    }

    if (showCreateDialog) {
        var groupName by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showCreateDialog = false },
            title = { Text(strings.createFamily) },
            text = {
                OutlinedTextField(
                    value = groupName,
                    onValueChange = { groupName = it.take(50) },
                    label = { Text(strings.familyNameHint) },
                    singleLine = true,
                    shape = RoundedCornerShape(Radii.button),
                    modifier = Modifier.fillMaxWidth().testTag("create_family_name_input"),
                )
            },
            confirmButton = {
                AppPrimaryButton(
                    text = strings.save,
                    loading = isBusy,
                    enabled = groupName.trim().length >= 2,
                    onClick = { showCreateDialog = false; onCreateFamily(groupName) },
                    modifier = Modifier.width(120.dp),
                    testTag = "confirm_create_family_button",
                )
            },
            dismissButton = { AppGhostButton(strings.cancel, { showCreateDialog = false }) },
        )
    }

    if (showJoinDialog) {
        var code by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showJoinDialog = false },
            title = { Text(strings.joinFamily) },
            text = {
                OutlinedTextField(
                    value = code,
                    onValueChange = { code = it.uppercase().take(12) },
                    label = { Text("8-char invite code (no 0/O/1/I)") },
                    singleLine = true,
                    shape = RoundedCornerShape(Radii.button),
                    modifier = Modifier.fillMaxWidth().testTag("join_family_code_input"),
                )
            },
            confirmButton = {
                AppPrimaryButton(
                    text = strings.joinFamily,
                    loading = isBusy,
                    enabled = DateUtils.isValidInviteCode(code.trim().uppercase().removePrefix("FAM_")),
                    onClick = { showJoinDialog = false; onJoinFamily(code) },
                    modifier = Modifier.width(140.dp),
                    testTag = "confirm_join_family_button",
                )
            },
            dismissButton = { AppGhostButton(strings.cancel, { showJoinDialog = false }) },
        )
    }

    if (showLeaveConfirm) {
        AlertDialog(
            onDismissRequest = { showLeaveConfirm = false },
            title = { Text(strings.leaveFamily) },
            text = { Text("If you are the owner, ownership transfers to the next member. If you are the last member, the group and invite code will be deleted.") },
            confirmButton = {
                AppGhostButton(
                    text = strings.leaveFamily,
                    color = AppTheme.colors.error,
                    onClick = { showLeaveConfirm = false; onLeaveFamily() },
                )
            },
            dismissButton = { AppGhostButton(strings.cancel, { showLeaveConfirm = false }) },
        )
    }
}
