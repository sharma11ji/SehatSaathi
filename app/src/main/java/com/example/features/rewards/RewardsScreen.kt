package com.example.features.rewards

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.Strings
import com.example.core.widgets.AppCard
import com.example.core.widgets.AppChip
import com.example.core.widgets.AppGhostButton
import com.example.core.widgets.AppPrimaryButton
import com.example.core.widgets.AppSecondaryButton
import com.example.core.widgets.AppSkeletonBlock
import com.example.core.widgets.AvatarPreview
import com.example.core.widgets.ConfettiBurst
import com.example.data.ShopCatalog
import com.example.data.ShopCategory
import com.example.data.ShopItem
import com.example.data.UiState
import com.example.data.UserProfile
import com.example.ui.theme.AppTheme
import com.example.ui.theme.Radii
import com.example.ui.theme.Spacing

@Composable
fun RewardsScreen(
    profileState: UiState<UserProfile?>,
    strings: Strings,
    language: AppLanguage,
    confettiTrigger: Int,
    onSelectPreset: (String) -> Unit,
    onPurchaseOrEquip: (ShopItem) -> Unit,
) {
    var selectedCategory by remember { mutableStateOf(ShopCategory.ALL) }
    var pendingPurchase by remember { mutableStateOf<ShopItem?>(null) }

    val profile = (profileState as? UiState.Success)?.data
    if (profileState is UiState.Loading || profile == null) {
        Column(
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier.fillMaxSize().padding(Spacing.lg),
        ) {
            AppSkeletonBlock(height = 180.dp)
            AppSkeletonBlock(height = 48.dp)
            AppSkeletonBlock(height = 240.dp)
        }
        return
    }

    val filteredItems = remember(selectedCategory) {
        if (selectedCategory == ShopCategory.ALL) ShopCatalog.items
        else ShopCatalog.items.filter { it.category == selectedCategory }
    }

    val unlockedSet = profile.unlockedItems.toSet()

    Box(contentAlignment = Alignment.TopCenter, modifier = Modifier.fillMaxSize()) {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 152.dp),
            contentPadding = PaddingValues(Spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(Spacing.md),
            verticalArrangement = Arrangement.spacedBy(Spacing.md),
            modifier = Modifier
                .widthIn(max = 720.dp)
                .fillMaxSize(),
        ) {
            // Header + Coin Balance
            item(span = { GridItemSpan(maxLineSpan) }) {
                Row(
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = strings.rewardsTitle,
                        style = MaterialTheme.typography.displaySmall,
                        color = AppTheme.colors.textPrimary,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MonetizationOn,
                            contentDescription = strings.coinsLabel,
                            tint = AppTheme.colors.amber,
                            modifier = Modifier.size(28.dp),
                        )
                        Text(
                            text = "${profile.availableCoins}",
                            style = MaterialTheme.typography.displaySmall,
                            color = AppTheme.colors.amberDark,
                        )
                    }
                }
            }

            // Centered Avatar Preview Card
            item(span = { GridItemSpan(maxLineSpan) }) {
                AppCard(contentPadding = Spacing.xl) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.md),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Box(contentAlignment = Alignment.Center, modifier = Modifier.size(144.dp)) {
                            ConfettiBurst(trigger = confettiTrigger, modifier = Modifier.fillMaxSize())
                            AvatarPreview(
                                avatarId = profile.avatarId,
                                equippedHat = profile.equippedHat,
                                equippedOutfit = profile.equippedOutfit,
                                equippedBg = profile.equippedBg,
                                equippedBadge = profile.equippedBadge,
                                size = 120.dp,
                            )
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                            items(ShopCatalog.avatarPresets) { (presetId, label) ->
                                AppChip(
                                    label = label,
                                    selected = profile.avatarId == presetId,
                                    onClick = { onSelectPreset(presetId) },
                                    testTag = "avatar_preset_$presetId",
                                )
                            }
                        }
                    }
                }
            }

            // Category Filter Chips
            item(span = { GridItemSpan(maxLineSpan) }) {
                val cats = listOf(
                    ShopCategory.ALL to strings.shopAll,
                    ShopCategory.HAT to strings.shopHats,
                    ShopCategory.OUTFIT to strings.shopOutfits,
                    ShopCategory.BG to strings.shopBgs,
                    ShopCategory.BADGE to strings.shopBadges,
                )
                LazyRow(horizontalArrangement = Arrangement.spacedBy(Spacing.sm)) {
                    items(cats) { (cat, label) ->
                        AppChip(
                            label = label,
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            testTag = "shop_filter_${cat.name.lowercase()}",
                        )
                    }
                }
            }

            // Shop Grid Items
            items(filteredItems, key = { it.id }) { item ->
                val isUnlocked = item.price == 0 || item.id in unlockedSet
                val isEquipped = item.id == profile.equippedHat ||
                    item.id == profile.equippedOutfit ||
                    item.id == profile.equippedBg ||
                    item.id == profile.equippedBadge

                val previewHat = if (item.category == ShopCategory.HAT) item.id else profile.equippedHat
                val previewOutfit = if (item.category == ShopCategory.OUTFIT) item.id else profile.equippedOutfit
                val previewBg = if (item.category == ShopCategory.BG) item.id else profile.equippedBg
                val previewBadge = if (item.category == ShopCategory.BADGE) item.id else profile.equippedBadge

                AppCard(
                    onClick = {
                        when {
                            isEquipped -> Unit
                            isUnlocked -> onPurchaseOrEquip(item)
                            else -> pendingPurchase = item
                        }
                    },
                    borderColor = if (isEquipped) MaterialTheme.colorScheme.primary else AppTheme.colors.border,
                    backgroundColor = if (isEquipped) AppTheme.colors.tealTint else MaterialTheme.colorScheme.surface,
                    contentPadding = Spacing.md,
                    modifier = Modifier.testTag("shop_item_${item.id}"),
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(Spacing.sm),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        AvatarPreview(
                            avatarId = profile.avatarId,
                            equippedHat = previewHat,
                            equippedOutfit = previewOutfit,
                            equippedBg = previewBg,
                            equippedBadge = previewBadge,
                            size = 64.dp,
                        )
                        Text(
                            text = if (language == AppLanguage.HINDI) item.nameHi else item.nameEn,
                            style = MaterialTheme.typography.titleSmall,
                            color = AppTheme.colors.textPrimary,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(Modifier.height(Spacing.xs))
                        when {
                            isEquipped -> {
                                Surface(
                                    shape = RoundedCornerShape(Radii.pill),
                                    color = AppTheme.colors.successTint,
                                ) {
                                    Text(
                                        text = strings.equipped,
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = AppTheme.colors.success,
                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp),
                                    )
                                }
                            }
                            isUnlocked -> {
                                AppSecondaryButton(
                                    text = strings.equip,
                                    onClick = { onPurchaseOrEquip(item) },
                                    testTag = "equip_${item.id}",
                                )
                            }
                            else -> {
                                val canAfford = profile.availableCoins >= item.price
                                Surface(
                                    shape = RoundedCornerShape(Radii.pill),
                                    color = if (canAfford) AppTheme.colors.amberTint else AppTheme.colors.border.copy(alpha = 0.6f),
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
                                        modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp),
                                    ) {
                                        Icon(
                                            imageVector = if (canAfford) Icons.Rounded.MonetizationOn else Icons.Rounded.Lock,
                                            contentDescription = if (canAfford) "Price" else "Locked",
                                            tint = if (canAfford) AppTheme.colors.amberDark else AppTheme.colors.textSecondary,
                                            modifier = Modifier.size(16.dp),
                                        )
                                        Text(
                                            text = "${item.price}",
                                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                            color = if (canAfford) AppTheme.colors.amberDark else AppTheme.colors.textSecondary,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingPurchase?.let { item ->
        val canAfford = profile.availableCoins >= item.price
        val itemName = if (language == AppLanguage.HINDI) item.nameHi else item.nameEn
        AlertDialog(
            onDismissRequest = { pendingPurchase = null },
            title = { Text(itemName, style = MaterialTheme.typography.titleLarge) },
            text = {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(Spacing.md),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    AvatarPreview(
                        avatarId = profile.avatarId,
                        equippedHat = if (item.category == ShopCategory.HAT) item.id else profile.equippedHat,
                        equippedOutfit = if (item.category == ShopCategory.OUTFIT) item.id else profile.equippedOutfit,
                        equippedBg = if (item.category == ShopCategory.BG) item.id else profile.equippedBg,
                        equippedBadge = if (item.category == ShopCategory.BADGE) item.id else profile.equippedBadge,
                        size = 88.dp,
                    )
                    Text(
                        text = if (canAfford) {
                            "${item.price} ${strings.coinsLabel} • Balance: ${profile.availableCoins} → ${profile.availableCoins - item.price}"
                        } else {
                            strings.notEnoughCoins
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = if (canAfford) AppTheme.colors.textSecondary else AppTheme.colors.error,
                        textAlign = TextAlign.Center,
                    )
                }
            },
            confirmButton = {
                AppPrimaryButton(
                    text = strings.unlock(item.price),
                    enabled = canAfford,
                    onClick = {
                        pendingPurchase = null
                        onPurchaseOrEquip(item)
                    },
                    testTag = "confirm_unlock_${item.id}",
                )
            },
            dismissButton = {
                AppGhostButton(text = strings.cancel, onClick = { pendingPurchase = null })
            },
        )
    }
}
