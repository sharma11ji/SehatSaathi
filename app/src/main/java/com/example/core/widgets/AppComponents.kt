package com.example.core.widgets

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AppTheme
import com.example.ui.theme.Radii
import com.example.ui.theme.SemanticSuccess
import com.example.ui.theme.Sizing
import com.example.ui.theme.Spacing
import com.example.ui.theme.TealPrimary
import kotlin.math.cos
import kotlin.math.sin

// Primary Button: filled teal, height 52dp, radius 12dp, full-width, 38% disabled opacity
@Composable
fun AppPrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    loading: Boolean = false,
    leadingIcon: ImageVector? = null,
    testTag: String? = null,
) {
    val mod = modifier
        .fillMaxWidth()
        .heightIn(min = Sizing.buttonHeight)
        .alpha(if (enabled || loading) 1f else 0.38f)
        .let { if (testTag != null) it.testTag(testTag) else it }

    Button(
        onClick = onClick,
        enabled = enabled && !loading,
        shape = RoundedCornerShape(Radii.button),
        colors = ButtonDefaults.buttonColors(
            containerColor = if (AppTheme.colors.isDark) MaterialTheme.colorScheme.primary else com.example.ui.theme.TealDark,
            contentColor = MaterialTheme.colorScheme.onPrimary,
            disabledContainerColor = if (AppTheme.colors.isDark) MaterialTheme.colorScheme.primary else com.example.ui.theme.TealDark,
            disabledContentColor = MaterialTheme.colorScheme.onPrimary,
        ),
        elevation = ButtonDefaults.buttonElevation(0.dp, 0.dp, 0.dp),
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md),
        modifier = mod,
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(20.dp),
                color = MaterialTheme.colorScheme.onPrimary,
                strokeWidth = 2.dp,
            )
            Spacer(Modifier.width(Spacing.sm))
        } else if (leadingIcon != null) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        )
    }
}

// Secondary Button: teal border + teal text
@Composable
fun AppSecondaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    leadingIcon: ImageVector? = null,
    testTag: String? = null,
) {
    val mod = modifier
        .fillMaxWidth()
        .heightIn(min = Sizing.buttonHeight)
        .alpha(if (enabled) 1f else 0.38f)
        .let { if (testTag != null) it.testTag(testTag) else it }

    OutlinedButton(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(Radii.button),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
        colors = ButtonDefaults.outlinedButtonColors(
            contentColor = MaterialTheme.colorScheme.primary,
        ),
        contentPadding = PaddingValues(horizontal = Spacing.lg, vertical = Spacing.md),
        modifier = mod,
    ) {
        if (leadingIcon != null) {
            Icon(imageVector = leadingIcon, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(Spacing.sm))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

// Ghost Button: text only, 48dp minimum touch target
@Composable
fun AppGhostButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
    testTag: String? = null,
) {
    TextButton(
        onClick = onClick,
        colors = ButtonDefaults.textButtonColors(contentColor = color),
        modifier = modifier
            .heightIn(min = Sizing.touchTarget)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
        )
    }
}

// Flat Card: 1dp border #E2E8F0 / dark border, radius 16dp, minimal shadow
@Composable
fun AppCard(
    modifier: Modifier = Modifier,
    backgroundColor: Color = MaterialTheme.colorScheme.surface,
    borderColor: Color = AppTheme.colors.border,
    onClick: (() -> Unit)? = null,
    contentPadding: Dp = Spacing.lg,
    content: @Composable ColumnScope.() -> Unit,
) {
    val clickMod = if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier
    Surface(
        shape = RoundedCornerShape(Radii.card),
        color = backgroundColor,
        border = BorderStroke(Sizing.cardBorder, borderColor),
        shadowElevation = 0.5.dp,
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(Radii.card))
            .then(clickMod),
    ) {
        Column(
            modifier = Modifier.padding(contentPadding),
            content = content,
        )
    }
}

// Animated Progress Ring: Teal stroke, #E2E8F0 track, 400ms ease-out
@Composable
fun AppProgressRing(
    progress: Float,
    modifier: Modifier = Modifier,
    size: Dp = 44.dp,
    strokeWidth: Dp = 4.dp,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = AppTheme.colors.border,
    content: @Composable () -> Unit = {},
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 400, easing = FastOutSlowInEasing),
        label = "ring_progress",
    )

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .size(size)
            .semantics { contentDescription = "${(progress * 100).toInt()} percent complete" },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokePx = strokeWidth.toPx()
            val inset = strokePx / 2f
            val arcSize = Size(this.size.width - strokePx, this.size.height - strokePx)
            drawArc(
                color = trackColor,
                startAngle = 0f,
                sweepAngle = 360f,
                useCenter = false,
                topLeft = Offset(inset, inset),
                size = arcSize,
                style = Stroke(width = strokePx, cap = StrokeCap.Round),
            )
            if (animatedProgress > 0f) {
                drawArc(
                    color = activeColor,
                    startAngle = -90f,
                    sweepAngle = animatedProgress * 360f,
                    useCenter = false,
                    topLeft = Offset(inset, inset),
                    size = arcSize,
                    style = Stroke(width = strokePx, cap = StrokeCap.Round),
                )
            }
        }
        content()
    }
}

// Chip: Selected = teal tint bg + teal text; Unselected = surface bg + secondary text; >= 48dp touch target
@Composable
fun AppChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    testTag: String? = null,
) {
    val bg = if (selected) AppTheme.colors.tealTint else MaterialTheme.colorScheme.surface
    val textColor = if (selected) AppTheme.colors.tealText else AppTheme.colors.textSecondary
    val border = if (selected) MaterialTheme.colorScheme.primary else AppTheme.colors.border

    Box(
        contentAlignment = Alignment.Center,
        modifier = modifier
            .heightIn(min = Sizing.touchTarget)
            .clip(RoundedCornerShape(Radii.pill))
            .clickable(onClick = onClick)
            .padding(vertical = Spacing.xs)
            .let { if (testTag != null) it.testTag(testTag) else it },
    ) {
        Surface(
            shape = RoundedCornerShape(Radii.pill),
            color = bg,
            border = BorderStroke(1.dp, border),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = textColor,
                modifier = Modifier.padding(horizontal = Spacing.lg, vertical = Spacing.sm),
            )
        }
    }
}

@Composable
fun AppStreakPill(
    days: Int,
    unitLabel: String,
    atRisk: Boolean = false,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(Radii.pill),
        color = AppTheme.colors.amberTint,
        border = BorderStroke(1.dp, AppTheme.colors.amber.copy(alpha = 0.45f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.sm),
        ) {
            Icon(
                imageVector = Icons.Rounded.LocalFireDepartment,
                contentDescription = "Streak",
                tint = AppTheme.colors.amberDark,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = "$days $unitLabel",
                style = MaterialTheme.typography.labelLarge,
                color = AppTheme.colors.amberDark,
            )
            if (atRisk) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(AppTheme.colors.amberDark)
                )
            }
        }
    }
}

@Composable
fun AppCoinBadge(
    coins: Long,
    modifier: Modifier = Modifier,
) {
    Surface(
        shape = RoundedCornerShape(Radii.pill),
        color = AppTheme.colors.amberTint,
        border = BorderStroke(1.dp, AppTheme.colors.amber.copy(alpha = 0.35f)),
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.xs),
            modifier = Modifier.padding(horizontal = Spacing.md, vertical = Spacing.xs + 2.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.MonetizationOn,
                contentDescription = "Coins",
                tint = AppTheme.colors.amber,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = coins.toString(),
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = AppTheme.colors.amberDark,
            )
        }
    }
}

// Empty State: Simple line icon (teal tint) + 1 line text + 1 CTA
@Composable
fun AppEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    ctaText: String? = null,
    onCtaClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(Spacing.md),
        modifier = modifier
            .fillMaxWidth()
            .padding(Spacing.xl),
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(AppTheme.colors.tealTint),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = AppTheme.colors.tealText,
                modifier = Modifier.size(28.dp),
            )
        }
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = AppTheme.colors.textPrimary,
            textAlign = TextAlign.Center,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = AppTheme.colors.textSecondary,
                textAlign = TextAlign.Center,
            )
        }
        if (ctaText != null && onCtaClick != null) {
            Spacer(Modifier.height(Spacing.xs))
            AppPrimaryButton(
                text = ctaText,
                onClick = onCtaClick,
                modifier = Modifier.padding(horizontal = Spacing.lg),
            )
        }
    }
}

// Skeleton Loader: subtle #F1F5F9 shimmer
@Composable
fun AppSkeletonBlock(
    height: Dp = 72.dp,
    modifier: Modifier = Modifier,
) {
    val transition = rememberInfiniteTransition(label = "skeleton")
    val alpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.95f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 750, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton_alpha",
    )
    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(Radii.card))
            .background(AppTheme.colors.skeleton.copy(alpha = alpha))
    )
}

// Lightweight palette-locked confetti burst for mission/reward unlocks
@Composable
fun ConfettiBurst(
    trigger: Int,
    modifier: Modifier = Modifier,
) {
    if (trigger <= 0) return
    val progress by animateFloatAsState(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 650, easing = FastOutSlowInEasing),
        label = "confetti_$trigger",
    )
    val palette = listOf(TealPrimary, AmberAccent, SemanticSuccess)
    Canvas(modifier = modifier.fillMaxSize()) {
        val center = Offset(size.width / 2f, size.height / 2f)
        val count = 14
        val maxRadius = size.minDimension * 0.48f
        for (i in 0 until count) {
            val angle = (2 * Math.PI * i / count).toFloat()
            val radius = maxRadius * progress
            val x = center.x + cos(angle) * radius
            val y = center.y + sin(angle) * radius
            drawCircle(
                color = palette[i % palette.size].copy(alpha = (1f - progress).coerceIn(0f, 1f)),
                radius = 5.dp.toPx() * (1f - progress * 0.5f),
                center = Offset(x, y),
            )
        }
    }
}
