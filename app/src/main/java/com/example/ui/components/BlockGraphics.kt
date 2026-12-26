package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.game.CollectibleType
import com.example.ui.theme.BlockPalettes
import com.example.ui.theme.CrownGold
import com.example.ui.theme.CrownGoldHighlight
import com.example.ui.theme.CrownGoldShadow
import com.example.ui.theme.GameSkin
import kotlin.math.cos
import kotlin.math.sin

fun DrawScope.drawGlossyBlock(
    colorId: Int,
    topLeft: Offset,
    cellSize: Float,
    alpha: Float = 1f,
    collectible: CollectibleType? = null,
    scale: Float = 1f,
    drawDropShadow: Boolean = false,
) {
    val palette = BlockPalettes[colorId.coerceIn(0, BlockPalettes.lastIndex)]
    val cx = topLeft.x + cellSize * 0.5f
    val cy = topLeft.y + cellSize * 0.5f
    val drawSize = cellSize * scale
    val gap = (drawSize * 0.05f).coerceAtLeast(1.2f)
    val left = cx - drawSize * 0.5f + gap
    val top = cy - drawSize * 0.5f + gap
    val s = (drawSize - gap * 2f).coerceAtLeast(2f)
    val corner = CornerRadius(s * 0.25f, s * 0.25f)
    val lipDepth = s * 0.11f

    if (drawDropShadow) {
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.26f * alpha),
            topLeft = Offset(left + s * 0.02f, top + s * 0.10f),
            size = Size(s, s),
            cornerRadius = corner,
        )
    }

    // 1. Plump candy bottom cushion lip (zero allocations, super fast GPU draw!)
    drawRoundRect(
        color = palette.shadow.copy(alpha = alpha),
        topLeft = Offset(left, top + lipDepth * 0.55f),
        size = Size(s, s - lipDepth * 0.55f),
        cornerRadius = corner,
    )

    // 2. Main rounded jelly body raised above the lip
    val bodyHeight = (s - lipDepth).coerceAtLeast(2f)
    drawRoundRect(
        color = palette.dark.copy(alpha = alpha),
        topLeft = Offset(left, top),
        size = Size(s, bodyHeight),
        cornerRadius = corner,
    )

    // 3. Vibrant inner candy face
    val faceInset = s * 0.045f
    drawRoundRect(
        color = palette.base.copy(alpha = alpha),
        topLeft = Offset(left + faceInset, top + faceInset * 0.7f),
        size = Size((s - faceInset * 2f).coerceAtLeast(2f), (bodyHeight - faceInset * 2.1f).coerceAtLeast(2f)),
        cornerRadius = CornerRadius(s * 0.21f, s * 0.21f),
    )

    // 4. Soft creamy upper pillow highlight
    val pillowInset = s * 0.10f
    drawRoundRect(
        color = palette.light.copy(alpha = alpha * 0.42f),
        topLeft = Offset(left + pillowInset, top + s * 0.065f),
        size = Size((s - pillowInset * 2f).coerceAtLeast(2f), (bodyHeight * 0.46f).coerceAtLeast(2f)),
        cornerRadius = CornerRadius(s * 0.18f, s * 0.18f),
    )

    // 5. Crisp candy-gloss specular pill reflection
    drawRoundRect(
        color = Color.White.copy(alpha = alpha * 0.58f),
        topLeft = Offset(left + s * 0.17f, top + s * 0.11f),
        size = Size(s * 0.40f, s * 0.12f),
        cornerRadius = CornerRadius(s * 0.08f, s * 0.08f),
    )

    // 6. Tiny sparkling jelly bubble dot
    drawCircle(
        color = Color.White.copy(alpha = alpha * 0.65f),
        radius = (s * 0.052f).coerceAtLeast(1.2f),
        center = Offset(left + s * 0.68f, top + s * 0.17f),
    )

    // 7. Soft lower bounce sheen for plump toy look
    drawRoundRect(
        color = palette.highlight.copy(alpha = alpha * 0.22f),
        topLeft = Offset(left + s * 0.24f, top + bodyHeight - s * 0.16f),
        size = Size(s * 0.52f, s * 0.06f),
        cornerRadius = CornerRadius(s * 0.04f, s * 0.04f),
    )

    // Optional cute pet badge for Adventure mode
    if (collectible != null) {
        drawPetBadgeInRect(
            type = collectible,
            topLeft = Offset(left + s * 0.09f, top + s * 0.06f),
            badgeSize = s * 0.80f,
            alpha = alpha,
        )
    }
}

fun DrawScope.drawPetBadgeInRect(
    type: CollectibleType,
    topLeft: Offset,
    badgeSize: Float,
    alpha: Float = 1f,
) {
    val cx = topLeft.x + badgeSize * 0.5f
    val cy = topLeft.y + badgeSize * 0.53f
    val r = badgeSize * 0.36f

    // Cream rounded tile backing
    drawRoundRect(
        color = Color(0xFFFFF6E0).copy(alpha = alpha),
        topLeft = topLeft,
        size = Size(badgeSize, badgeSize),
        cornerRadius = CornerRadius(badgeSize * 0.22f, badgeSize * 0.22f),
    )
    drawRoundRect(
        color = Color(0xFFE5CFA1).copy(alpha = alpha),
        topLeft = topLeft,
        size = Size(badgeSize, badgeSize),
        cornerRadius = CornerRadius(badgeSize * 0.22f, badgeSize * 0.22f),
        style = Stroke(width = (badgeSize * 0.07f).coerceAtLeast(1f)),
    )

    val (furColor, earInner, patchColor) = when (type) {
        CollectibleType.CALICO -> Triple(Color(0xFFFFFBF2), Color(0xFFFFA5B5), Color(0xFFE8822E))
        CollectibleType.GINGER -> Triple(Color(0xFFFFB247), Color(0xFFFF8EA0), Color(0xFFE37E18))
        CollectibleType.SKY_TABBY -> Triple(Color(0xFF9ACCF2), Color(0xFFFFAEC2), Color(0xFF5A98C9))
    }

    // Left ear
    val leftEar = Path().apply {
        moveTo(cx - r * 0.82f, cy - r * 0.2f)
        lineTo(cx - r * 0.72f, cy - r * 1.12f)
        lineTo(cx - r * 0.14f, cy - r * 0.68f)
        close()
    }
    drawPath(leftEar, color = if (type == CollectibleType.CALICO) Color(0xFF4A372B).copy(alpha = alpha) else furColor.copy(alpha = alpha))

    // Right ear
    val rightEar = Path().apply {
        moveTo(cx + r * 0.82f, cy - r * 0.2f)
        lineTo(cx + r * 0.72f, cy - r * 1.12f)
        lineTo(cx + r * 0.14f, cy - r * 0.68f)
        close()
    }
    drawPath(rightEar, color = if (type == CollectibleType.CALICO) patchColor.copy(alpha = alpha) else furColor.copy(alpha = alpha))

    // Inner pink ears
    drawCircle(earInner.copy(alpha = alpha), radius = r * 0.19f, center = Offset(cx - r * 0.50f, cy - r * 0.68f))
    drawCircle(earInner.copy(alpha = alpha), radius = r * 0.19f, center = Offset(cx + r * 0.50f, cy - r * 0.68f))

    // Head outline
    drawCircle(Color(0xFF3E2D24).copy(alpha = alpha), radius = r * 0.94f, center = Offset(cx, cy))
    drawCircle(furColor.copy(alpha = alpha), radius = r * 0.84f, center = Offset(cx, cy))

    // Calico patch / tabby stripes
    if (type == CollectibleType.CALICO) {
        drawCircle(
            color = patchColor.copy(alpha = alpha * 0.9f),
            radius = r * 0.36f,
            center = Offset(cx + r * 0.42f, cy - r * 0.32f),
        )
    } else {
        drawLine(
            color = patchColor.copy(alpha = alpha),
            start = Offset(cx, cy - r * 0.78f),
            end = Offset(cx, cy - r * 0.42f),
            strokeWidth = (r * 0.16f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = patchColor.copy(alpha = alpha),
            start = Offset(cx - r * 0.3f, cy - r * 0.68f),
            end = Offset(cx - r * 0.18f, cy - r * 0.44f),
            strokeWidth = (r * 0.12f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
        )
        drawLine(
            color = patchColor.copy(alpha = alpha),
            start = Offset(cx + r * 0.3f, cy - r * 0.68f),
            end = Offset(cx + r * 0.18f, cy - r * 0.44f),
            strokeWidth = (r * 0.12f).coerceAtLeast(1f),
            cap = StrokeCap.Round,
        )
    }

    // Rosy cheeks
    drawCircle(Color(0xFFFF98A8).copy(alpha = alpha * 0.65f), radius = r * 0.16f, center = Offset(cx - r * 0.45f, cy + r * 0.22f))
    drawCircle(Color(0xFFFF98A8).copy(alpha = alpha * 0.65f), radius = r * 0.16f, center = Offset(cx + r * 0.45f, cy + r * 0.22f))

    // Eyes
    drawCircle(Color(0xFF2B1E18).copy(alpha = alpha), radius = r * 0.14f, center = Offset(cx - r * 0.32f, cy - r * 0.02f))
    drawCircle(Color(0xFF2B1E18).copy(alpha = alpha), radius = r * 0.14f, center = Offset(cx + r * 0.32f, cy - r * 0.02f))
    // Eye sparkle
    drawCircle(Color.White.copy(alpha = alpha), radius = r * 0.055f, center = Offset(cx - r * 0.36f, cy - r * 0.06f))
    drawCircle(Color.White.copy(alpha = alpha), radius = r * 0.055f, center = Offset(cx + r * 0.28f, cy - r * 0.06f))

    // Tiny nose & smile
    drawCircle(Color(0xFFFF7A96).copy(alpha = alpha), radius = r * 0.10f, center = Offset(cx, cy + r * 0.18f))
    val smile = Path().apply {
        moveTo(cx - r * 0.2f, cy + r * 0.34f)
        quadraticTo(cx - r * 0.1f, cy + r * 0.46f, cx, cy + r * 0.32f)
        quadraticTo(cx + r * 0.1f, cy + r * 0.46f, cx + r * 0.2f, cy + r * 0.34f)
    }
    drawPath(smile, color = Color(0xFF3E2D24).copy(alpha = alpha), style = Stroke(width = (r * 0.09f).coerceAtLeast(1f), cap = StrokeCap.Round))
}

@Composable
fun CrownGraphic(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height

        // Shadow path
        val body = Path().apply {
            moveTo(w * 0.12f, h * 0.80f)
            lineTo(w * 0.05f, h * 0.32f)
            lineTo(w * 0.31f, h * 0.52f)
            lineTo(w * 0.50f, h * 0.18f)
            lineTo(w * 0.69f, h * 0.52f)
            lineTo(w * 0.95f, h * 0.32f)
            lineTo(w * 0.88f, h * 0.80f)
            close()
        }
        drawPath(
            path = body,
            brush = Brush.verticalGradient(listOf(CrownGoldHighlight, CrownGold, CrownGoldShadow)),
        )
        drawPath(
            path = body,
            color = CrownGoldShadow.copy(alpha = 0.65f),
            style = Stroke(width = w * 0.045f),
        )
        // Base band
        drawRoundRect(
            brush = Brush.horizontalGradient(listOf(CrownGoldShadow, CrownGoldHighlight, CrownGoldShadow)),
            topLeft = Offset(w * 0.11f, h * 0.72f),
            size = Size(w * 0.78f, h * 0.14f),
            cornerRadius = CornerRadius(h * 0.06f, h * 0.06f),
        )
        // Tips pearls
        listOf(
            Offset(w * 0.06f, h * 0.30f),
            Offset(w * 0.50f, h * 0.15f),
            Offset(w * 0.94f, h * 0.30f),
        ).forEach { tip ->
            drawCircle(CrownGoldHighlight, radius = w * 0.075f, center = tip)
            drawCircle(CrownGoldShadow.copy(alpha = 0.4f), radius = w * 0.075f, center = tip, style = Stroke(width = w * 0.025f))
        }
    }
}

@Composable
fun VoxelHeartEmoji(modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        // 13x12 playful voxel pixel art winking kiss-heart emoji matching the welcome screenshot!
        val grid = listOf(
            "....YYYYY....",
            "..YYyyyyyYY..",
            ".YyYYYYYYYyY.",
            ".YyYBYYBYyYY.",
            "YyYYBYYYYYYyY",
            "YyYYYYYBBYYyY",
            "YyYYYYYYBYYrR",
            "YyYYYYYBBrrRr",
            ".YyYYYYYrrrr.",
            ".YyYYYYYYrr..",
            "..YYyyyyyYY..",
            "....YYYYY....",
        )
        val rows = grid.size
        val cols = grid[0].length
        val cell = minOf(size.width / cols, size.height / rows)
        val ox = (size.width - cols * cell) * 0.5f
        val oy = (size.height - rows * cell) * 0.5f

        grid.forEachIndexed { r, row ->
            row.forEachIndexed { c, ch ->
                if (ch != '.') {
                    val paletteId = when (ch) {
                        'Y' -> 0 // gold yellow
                        'y' -> 1 // warm orange edge
                        'r' -> 4 // ruby heart
                        'R' -> 7 // bright highlight heart
                        'B' -> -1 // espresso brown face
                        else -> 0
                    }
                    val pos = Offset(ox + c * cell, oy + r * cell)
                    if (paletteId == -1) {
                        drawRect(
                            color = Color(0xFF4B2E12),
                            topLeft = pos,
                            size = Size(cell * 0.96f, cell * 0.96f),
                        )
                    } else {
                        val p = BlockPalettes[paletteId]
                        drawRect(
                            color = p.base,
                            topLeft = pos,
                            size = Size(cell * 0.96f, cell * 0.96f),
                        )
                        drawRect(
                            color = p.light.copy(alpha = 0.65f),
                            topLeft = pos,
                            size = Size(cell * 0.96f, cell * 0.28f),
                        )
                        drawRect(
                            color = p.dark.copy(alpha = 0.65f),
                            topLeft = Offset(pos.x, pos.y + cell * 0.72f),
                            size = Size(cell * 0.96f, cell * 0.24f),
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun RoyalBackdrop(
    skin: GameSkin,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier = modifier
            .fillMaxSize()
            .drawWithCache {
                val bgBrush = Brush.verticalGradient(
                    colors = listOf(skin.bgTop, skin.bgMid, skin.bgBottom),
                )
                val w = size.width
                val h = size.height
                val dots = listOf(
                    Triple(0.14f, 0.12f, 26f),
                    Triple(0.86f, 0.20f, 34f),
                    Triple(0.08f, 0.58f, 28f),
                    Triple(0.92f, 0.72f, 38f),
                    Triple(0.24f, 0.88f, 22f),
                    Triple(0.76f, 0.90f, 26f),
                )
                onDrawBehind {
                    drawRect(brush = bgBrush)
                    drawCircle(
                        color = Color.White.copy(alpha = 0.045f),
                        radius = w * 0.48f,
                        center = Offset(w * 0.5f, h * 0.14f),
                    )
                    dots.forEach { (fx, fy, rad) ->
                        drawCircle(
                            color = Color.White.copy(alpha = 0.036f),
                            radius = rad,
                            center = Offset(w * fx, h * fy),
                        )
                    }
                }
            },
    ) {
        content()
    }
}

@Composable
fun GlossyArcadeButton(
    onClick: () -> Unit,
    topColor: Color,
    bottomColor: Color,
    shadowColor: Color,
    testTag: String,
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 14.dp,
    content: @Composable RowScope.() -> Unit,
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val pressOffset = if (pressed) 3.dp else 0.dp
    val shape = RoundedCornerShape(cornerRadius)

    Box(
        modifier = modifier
            .testTag(testTag)
            .heightIn(min = 52.dp)
            .graphicsLayer {
                scaleX = if (pressed) 0.985f else 1f
                scaleY = if (pressed) 0.985f else 1f
            },
    ) {
        // Bottom 3D lip shadow
        Box(
            modifier = Modifier
                .matchParentSize()
                .padding(top = 4.dp)
                .clip(shape)
                .background(shadowColor),
        )
        // Top glossy face
        Row(
            modifier = Modifier
                .matchParentSize()
                .padding(bottom = 4.dp)
                .offset(y = pressOffset)
                .clip(shape)
                .background(Brush.verticalGradient(listOf(topColor, bottomColor)))
                .clickable(
                    interactionSource = interactionSource,
                    indication = ripple(color = Color.White.copy(alpha = 0.35f)),
                    role = Role.Button,
                    onClick = onClick,
                )
                .drawBehind {
                    // Upper bright specular gloss strip
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.04f),
                            ),
                            startY = 0f,
                            endY = size.height * 0.48f,
                        ),
                        topLeft = Offset(size.width * 0.02f, 2f),
                        size = Size(size.width * 0.96f, size.height * 0.46f),
                        cornerRadius = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx()),
                    )
                }
                .padding(horizontal = 20.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
            content = content,
        )
    }
}
