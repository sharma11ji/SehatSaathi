package com.example.core.widgets

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.ui.theme.AmberAccent
import com.example.ui.theme.AmberTint
import com.example.ui.theme.DarkBorder
import com.example.ui.theme.DarkSurface
import com.example.ui.theme.LightTextPrimary
import com.example.ui.theme.TealDark
import com.example.ui.theme.TealPrimary
import com.example.ui.theme.TealTint

@Composable
fun AvatarPreview(
    avatarId: String,
    equippedHat: String = "hat_none",
    equippedOutfit: String = "outfit_teal",
    equippedBg: String = "bg_mint",
    equippedBadge: String = "badge_none",
    size: Dp = 88.dp,
    modifier: Modifier = Modifier,
) {
    val bgColor = when (equippedBg) {
        "bg_sun" -> AmberTint
        "bg_slate" -> DarkSurface
        else -> TealTint
    }
    val showAuraRing = equippedBg == "bg_ring"
    val shirtColor = when (equippedOutfit) {
        "outfit_amber" -> AmberAccent
        "outfit_hoodie" -> Color(0xFF1E293B)
        "outfit_gold" -> TealDark
        else -> TealPrimary
    }
    val skinColor = when (avatarId) {
        "avatar_elder" -> Color(0xFFE7C5A8)
        "avatar_dadi" -> Color(0xFFE4BE9E)
        "avatar_sunny" -> Color(0xFFF3D0B2)
        else -> Color(0xFFEDCAAB)
    }
    val hairColor = when (avatarId) {
        "avatar_elder", "avatar_dadi" -> Color(0xFF94A3B8)
        else -> Color(0xFF0F172A)
    }
    val borderColor = if (showAuraRing) AmberAccent else MaterialTheme.colorScheme.outline

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .border(width = if (showAuraRing) 3.dp else 1.dp, color = borderColor, shape = CircleShape)
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = this.size.width
            val h = this.size.height

            drawRect(color = bgColor)

            if (showAuraRing) {
                drawCircle(
                    color = TealPrimary.copy(alpha = 0.25f),
                    radius = w * 0.44f,
                    style = Stroke(width = w * 0.04f),
                )
            }

            // Shoulders / Outfit
            drawOval(
                color = shirtColor,
                topLeft = Offset(w * 0.16f, h * 0.64f),
                size = Size(w * 0.68f, h * 0.56f),
            )
            // Hoodie drawstrings
            if (equippedOutfit == "outfit_hoodie") {
                drawLine(Color.White, Offset(w * 0.43f, h * 0.67f), Offset(w * 0.43f, h * 0.84f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
                drawLine(Color.White, Offset(w * 0.57f, h * 0.67f), Offset(w * 0.57f, h * 0.84f), strokeWidth = w * 0.025f, cap = StrokeCap.Round)
                drawCircle(TealPrimary, radius = w * 0.03f, center = Offset(w * 0.5f, h * 0.72f))
            } else {
                drawOval(
                    color = skinColor,
                    topLeft = Offset(w * 0.42f, h * 0.61f),
                    size = Size(w * 0.16f, h * 0.10f),
                )
            }

            // Neck
            drawRect(color = skinColor, topLeft = Offset(w * 0.43f, h * 0.54f), size = Size(w * 0.14f, h * 0.13f))

            if (avatarId == "avatar_sunny" || avatarId == "avatar_dadi") {
                drawCircle(color = hairColor, radius = w * 0.24f, center = Offset(w * 0.5f, h * 0.41f))
            }

            // Ears & Face
            drawCircle(color = skinColor, radius = w * 0.045f, center = Offset(w * 0.30f, h * 0.43f))
            drawCircle(color = skinColor, radius = w * 0.045f, center = Offset(w * 0.70f, h * 0.43f))
            drawCircle(color = skinColor, radius = w * 0.20f, center = Offset(w * 0.5f, h * 0.42f))

            // Hair
            drawArc(
                color = hairColor,
                startAngle = 180f,
                sweepAngle = 180f,
                useCenter = true,
                topLeft = Offset(w * 0.30f, h * 0.21f),
                size = Size(w * 0.40f, h * 0.25f),
            )

            // Eyes
            drawCircle(LightTextPrimary, radius = w * 0.024f, center = Offset(w * 0.42f, h * 0.41f))
            drawCircle(LightTextPrimary, radius = w * 0.024f, center = Offset(w * 0.58f, h * 0.41f))

            // Glasses (either elder preset or unlocked Smart Glasses shop item)
            if (avatarId == "avatar_elder" || equippedHat == "hat_glasses") {
                val frameColor = if (equippedHat == "hat_glasses") TealDark else DarkBorder
                val stroke = Stroke(width = w * 0.026f)
                drawCircle(frameColor, radius = w * 0.065f, center = Offset(w * 0.42f, h * 0.41f), style = stroke)
                drawCircle(frameColor, radius = w * 0.065f, center = Offset(w * 0.58f, h * 0.41f), style = stroke)
                drawLine(frameColor, Offset(w * 0.485f, h * 0.41f), Offset(w * 0.515f, h * 0.41f), strokeWidth = w * 0.022f)
            }

            if (avatarId == "avatar_dadi") {
                drawCircle(AmberAccent, radius = w * 0.018f, center = Offset(w * 0.5f, h * 0.34f))
            }

            // Smile
            drawArc(
                color = LightTextPrimary,
                startAngle = 20f,
                sweepAngle = 140f,
                useCenter = false,
                topLeft = Offset(w * 0.42f, h * 0.44f),
                size = Size(w * 0.16f, h * 0.09f),
                style = Stroke(width = w * 0.022f, cap = StrokeCap.Round),
            )

            // Headwear
            when (equippedHat) {
                "hat_cap" -> {
                    drawArc(
                        color = TealDark,
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = true,
                        topLeft = Offset(w * 0.29f, h * 0.14f),
                        size = Size(w * 0.42f, h * 0.24f),
                    )
                    drawRoundRect(
                        color = AmberAccent,
                        topLeft = Offset(w * 0.26f, h * 0.25f),
                        size = Size(w * 0.54f, h * 0.045f),
                        cornerRadius = CornerRadius(w * 0.02f, w * 0.02f),
                    )
                }
                "hat_crown" -> {
                    val path = Path().apply {
                        moveTo(w * 0.33f, h * 0.27f)
                        lineTo(w * 0.31f, h * 0.13f)
                        lineTo(w * 0.42f, h * 0.20f)
                        lineTo(w * 0.50f, h * 0.10f)
                        lineTo(w * 0.58f, h * 0.20f)
                        lineTo(w * 0.69f, h * 0.13f)
                        lineTo(w * 0.67f, h * 0.27f)
                        close()
                    }
                    drawPath(path, color = AmberAccent)
                }
            }

            // Star Badge
            if (equippedBadge == "badge_star") {
                val badgeCenter = Offset(w * 0.78f, h * 0.78f)
                drawCircle(color = Color.White, radius = w * 0.13f, center = badgeCenter)
                drawCircle(color = AmberAccent, radius = w * 0.105f, center = badgeCenter)
                drawCircle(color = Color.White, radius = w * 0.04f, center = badgeCenter)
            }
        }
    }
}
