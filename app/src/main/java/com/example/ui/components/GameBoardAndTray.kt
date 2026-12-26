package com.example.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.geometry.Rect
import com.example.game.BOARD_SIZE
import com.example.game.BoardCell
import com.example.game.ClearEffect
import com.example.game.GridPos
import com.example.game.PraiseEvent
import com.example.game.TrayPiece
import com.example.ui.theme.BlockPalettes
import com.example.ui.theme.ComboYellow
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameSkin
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

// Pre-computed unit burst direction vectors — ZERO trig calls during 60/120fps gameplay!
private const val BURST_DIR_COUNT = 12
private val BURST_DX = FloatArray(BURST_DIR_COUNT) { i ->
    cos(i * 2.0 * PI / BURST_DIR_COUNT).toFloat()
}
private val BURST_DY = FloatArray(BURST_DIR_COUNT) { i ->
    sin(i * 2.0 * PI / BURST_DIR_COUNT).toFloat()
}

data class SnapPreview(
    val piece: TrayPiece,
    val anchorRow: Int,
    val anchorCol: Int,
    val previewClearRows: Set<Int>,
    val previewClearCols: Set<Int>,
)

/**
 * High-performance drag state holder read ONLY in Canvas draw scopes.
 * Also caches last cell anchor to avoid redundant collision checks while sliding inside a cell!
 */
@Stable
class DragController {
    var draggingTrayIndex by mutableIntStateOf(-1)
    var draggingPiece by mutableStateOf<TrayPiece?>(null)
    var pointerInRoot by mutableStateOf(Offset.Zero)
    var snapPreview by mutableStateOf<SnapPreview?>(null)

    private var lastAnchorRow: Int = Int.MIN_VALUE
    private var lastAnchorCol: Int = Int.MIN_VALUE

    fun start(trayIndex: Int, piece: TrayPiece, pointer: Offset, anchorRow: Int, anchorCol: Int, snap: SnapPreview?) {
        draggingTrayIndex = trayIndex
        draggingPiece = piece
        pointerInRoot = pointer
        lastAnchorRow = anchorRow
        lastAnchorCol = anchorCol
        snapPreview = snap
    }

    /** Returns true ONLY if the finger crossed into a new grid cell anchor. */
    fun updatePointer(pointer: Offset, anchorRow: Int, anchorCol: Int): Boolean {
        pointerInRoot = pointer
        if (anchorRow == lastAnchorRow && anchorCol == lastAnchorCol) {
            return false
        }
        lastAnchorRow = anchorRow
        lastAnchorCol = anchorCol
        return true
    }

    fun updateSnap(snap: SnapPreview?) {
        snapPreview = snap
    }

    fun end(): SnapPreview? {
        val result = snapPreview
        draggingTrayIndex = -1
        draggingPiece = null
        snapPreview = null
        lastAnchorRow = Int.MIN_VALUE
        lastAnchorCol = Int.MIN_VALUE
        return result
    }
}

@Composable
fun BoardCanvas(
    board: List<List<BoardCell?>>,
    skin: GameSkin,
    dragController: DragController,
    clearEffects: List<ClearEffect>,
    lastPlacedCells: Set<GridPos>,
    shakeToken: Long,
    modifier: Modifier = Modifier,
) {
    // Pack lastPlacedCells into a single 64-bit Long bitmask -> O(1) zero-boxing check!
    val placedMask = remember(lastPlacedCells) {
        var mask = 0L
        for (pos in lastPlacedCells) {
            if (pos.row in 0 until BOARD_SIZE && pos.col in 0 until BOARD_SIZE) {
                mask = mask or (1L shl (pos.row * BOARD_SIZE + pos.col))
            }
        }
        mask
    }

    // Placement pop animation (read in draw scope only!)
    val popScale = remember { Animatable(1f) }
    LaunchedEffect(placedMask) {
        if (placedMask != 0L) {
            popScale.snapTo(0.84f)
            popScale.animateTo(1f, spring(dampingRatio = 0.52f, stiffness = Spring.StiffnessMediumLow))
        }
    }

    // Crisp punchy micro-shake on multi-line clears
    val shakeOffset = remember { Animatable(0f) }
    LaunchedEffect(shakeToken) {
        if (shakeToken > 0L) {
            listOf(-10f, 8f, -5f, 3f, 0f).forEach { target ->
                shakeOffset.animateTo(target, tween(durationMillis = 30))
            }
        }
    }

    // Line-clear animation progress (read directly in Canvas draw scope — zero recomposition!)
    val latestEffectId = clearEffects.lastOrNull()?.id ?: 0L
    val fxAnim = remember { Animatable(1f) }
    LaunchedEffect(latestEffectId) {
        if (latestEffectId > 0L) {
            fxAnim.snapTo(0f)
            fxAnim.animateTo(1f, tween(durationMillis = 500, easing = FastOutSlowInEasing))
        }
    }

    // Precompute preview row/col bitmasks when drag snap changes — zero Set lookup per cell!
    Canvas(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = shakeOffset.value
            },
    ) {
        val w = size.width
        val h = size.height
        val boardSide = minOf(w, h)
        val padding = boardSide * 0.022f
        val innerSide = boardSide - padding * 2f
        val cellSize = innerSide / BOARD_SIZE
        val radius = boardSide * 0.036f
        val cellCorner = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
        val clearGlowCorner = CornerRadius(cellSize * 0.24f, cellSize * 0.24f)

        // Recessed outer border shadow + dark navy backing
        drawRoundRect(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(0f, boardSide * 0.01f),
            size = Size(boardSide, boardSide),
            cornerRadius = CornerRadius(radius, radius),
        )
        drawRoundRect(
            color = skin.boardBg,
            topLeft = Offset.Zero,
            size = Size(boardSide, boardSide),
            cornerRadius = CornerRadius(radius, radius),
        )
        drawRoundRect(
            color = skin.boardBorder.copy(alpha = 0.55f),
            topLeft = Offset(1.5f, 1.5f),
            size = Size(boardSide - 3f, boardSide - 3f),
            cornerRadius = CornerRadius(radius, radius),
            style = Stroke(width = 1.8.dp.toPx()),
        )

        // Soft rounded candy tray pockets
        val emptyGap = cellSize * 0.06f
        val emptySize = Size(cellSize - emptyGap * 2f, cellSize - emptyGap * 2f)
        for (r in 0 until BOARD_SIZE) {
            val y = padding + r * cellSize + emptyGap
            for (c in 0 until BOARD_SIZE) {
                val x = padding + c * cellSize + emptyGap
                drawRoundRect(
                    color = skin.cellEmpty,
                    topLeft = Offset(x, y),
                    size = emptySize,
                    cornerRadius = cellCorner,
                )
            }
        }

        // Convert preview rows/cols to fast integer bitmasks
        val snap = dragController.snapPreview
        var previewRowMask = 0
        var previewColMask = 0
        if (snap != null) {
            for (r in snap.previewClearRows) previewRowMask = previewRowMask or (1 shl r)
            for (c in snap.previewClearCols) previewColMask = previewColMask or (1 shl c)
        }
        val hasPreClear = snap != null && (previewRowMask != 0 || previewColMask != 0)
        val previewColorId = snap?.piece?.colorId ?: 0
        val currentPop = popScale.value

        // Outer soft rainbow neon halo behind rows/cols that are about to clear (matches Screenshot 1!)
        if (hasPreClear) {
            val outerGlowCorner = CornerRadius(cellSize * 0.34f, cellSize * 0.34f)
            val padOuter = cellSize * 0.22f
            val padMid = cellSize * 0.10f
            for (r in 0 until BOARD_SIZE) {
                if ((previewRowMask and (1 shl r)) != 0) {
                    val ry = padding + r * cellSize
                    drawRoundRect(
                        color = Color(0xFFB36BFF).copy(alpha = 0.28f),
                        topLeft = Offset(padding - padOuter, ry - padOuter),
                        size = Size(innerSide + padOuter * 2f, cellSize + padOuter * 2f),
                        cornerRadius = outerGlowCorner,
                    )
                    drawRoundRect(
                        color = Color(0xFF3BF5FF).copy(alpha = 0.42f),
                        topLeft = Offset(padding - padMid, ry - padMid),
                        size = Size(innerSide + padMid * 2f, cellSize + padMid * 2f),
                        cornerRadius = outerGlowCorner,
                    )
                }
            }
            for (c in 0 until BOARD_SIZE) {
                if ((previewColMask and (1 shl c)) != 0) {
                    val cxCol = padding + c * cellSize
                    drawRoundRect(
                        color = Color(0xFFB36BFF).copy(alpha = 0.28f),
                        topLeft = Offset(cxCol - padOuter, padding - padOuter),
                        size = Size(cellSize + padOuter * 2f, innerSide + padOuter * 2f),
                        cornerRadius = outerGlowCorner,
                    )
                    drawRoundRect(
                        color = Color(0xFF3BF5FF).copy(alpha = 0.42f),
                        topLeft = Offset(cxCol - padMid, padding - padMid),
                        size = Size(cellSize + padMid * 2f, innerSide + padMid * 2f),
                        cornerRadius = outerGlowCorner,
                    )
                }
            }
        }

        // Draw board blocks — blocks inside clearing lines transform to match the dragged piece color!
        for (r in 0 until BOARD_SIZE) {
            val rowCells = board[r]
            val rowWillClear = (previewRowMask and (1 shl r)) != 0
            val y = padding + r * cellSize
            for (c in 0 until BOARD_SIZE) {
                val cell = rowCells[c] ?: continue
                val bit = 1L shl (r * BOARD_SIZE + c)
                val scale = if (placedMask != 0L && (placedMask and bit) != 0L) currentPop else 1f
                val x = padding + c * cellSize
                val willClearCell = hasPreClear && (rowWillClear || (previewColMask and (1 shl c)) != 0)
                drawGlossyBlock(
                    colorId = if (willClearCell) previewColorId else cell.colorId,
                    topLeft = Offset(x, y),
                    cellSize = cellSize,
                    collectible = cell.collectible,
                    scale = scale,
                )
                if (willClearCell) {
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.22f),
                        topLeft = Offset(x + 2f, y + 2f),
                        size = Size(cellSize - 4f, cellSize - 4f),
                        cornerRadius = clearGlowCorner,
                    )
                }
            }
        }

        // Electric rainbow neon crisp rim around every clearing row & column
        if (hasPreClear) {
            val rainbowHorizontal = Brush.horizontalGradient(
                colors = listOf(
                    Color(0xFFE07BFF),
                    Color(0xFF42F5FF),
                    Color(0xFF7BFF9F),
                    Color(0xFFFFEA61),
                    Color(0xFFFF88B5),
                ),
            )
            val rainbowVertical = Brush.verticalGradient(
                colors = listOf(
                    Color(0xFFE07BFF),
                    Color(0xFF42F5FF),
                    Color(0xFF7BFF9F),
                    Color(0xFFFFEA61),
                    Color(0xFFFF88B5),
                ),
            )
            val stripCorner = CornerRadius(cellSize * 0.22f, cellSize * 0.22f)
            val glowStroke = Stroke(width = 9f)
            val crispWhiteStroke = Stroke(width = 3.2f)
            for (r in 0 until BOARD_SIZE) {
                if ((previewRowMask and (1 shl r)) != 0) {
                    val ry = padding + r * cellSize
                    drawRoundRect(
                        brush = rainbowHorizontal,
                        topLeft = Offset(padding - 2f, ry - 2f),
                        size = Size(innerSide + 4f, cellSize + 4f),
                        cornerRadius = stripCorner,
                        style = glowStroke,
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(padding, ry),
                        size = Size(innerSide, cellSize),
                        cornerRadius = stripCorner,
                        style = crispWhiteStroke,
                    )
                }
            }
            for (c in 0 until BOARD_SIZE) {
                if ((previewColMask and (1 shl c)) != 0) {
                    val cxCol = padding + c * cellSize
                    drawRoundRect(
                        brush = rainbowVertical,
                        topLeft = Offset(cxCol - 2f, padding - 2f),
                        size = Size(cellSize + 4f, innerSide + 4f),
                        cornerRadius = stripCorner,
                        style = glowStroke,
                    )
                    drawRoundRect(
                        color = Color.White.copy(alpha = 0.92f),
                        topLeft = Offset(cxCol, padding),
                        size = Size(cellSize, innerSide),
                        cornerRadius = stripCorner,
                        style = crispWhiteStroke,
                    )
                }
            }
        }

        // Drag ghost snap preview
        if (snap != null) {
            snap.piece.shape.offsets.forEachIndexed { idx, off ->
                val gr = snap.anchorRow + off.row
                val gc = snap.anchorCol + off.col
                if (gr in 0 until BOARD_SIZE && gc in 0 until BOARD_SIZE) {
                    val badge = if (snap.piece.collectibleCellIndex == idx) snap.piece.collectible else null
                    drawGlossyBlock(
                        colorId = snap.piece.colorId,
                        topLeft = Offset(padding + gc * cellSize, padding + gr * cellSize),
                        cellSize = cellSize,
                        alpha = if (hasPreClear) 0.72f else 0.44f,
                        collectible = badge,
                    )
                }
            }
        }

        // Juicy candy blast FX: expanding shockwave ring + bright white flash beam + confetti shards!
        val fxProgress = fxAnim.value
        if (clearEffects.isNotEmpty() && fxProgress < 1f) {
            val inv = 1f - fxProgress
            val invSq = inv * inv
            val gravity = fxProgress * fxProgress * cellSize * 0.9f
            clearEffects.forEach { effect ->
                val beamPalette = BlockPalettes[effect.primaryColorId.coerceIn(0, 7)]
                val beamColor = beamPalette.glow

                // 1. White-hot flash collapsing into colored candy energy beam
                val beamThickness = cellSize * (0.3f + inv * 0.7f)
                val beamOffset = (cellSize - beamThickness) * 0.5f
                val beamCorner = CornerRadius(beamThickness * 0.5f, beamThickness * 0.5f)
                effect.clearedRows.forEach { r ->
                    val ry = padding + r * cellSize
                    drawRoundRect(
                        color = beamColor.copy(alpha = inv * 0.85f),
                        topLeft = Offset(padding, ry + beamOffset),
                        size = Size(innerSide, beamThickness),
                        cornerRadius = beamCorner,
                    )
                    if (fxProgress < 0.42f) {
                        val whiteAlpha = (1f - fxProgress / 0.42f) * 0.88f
                        drawRoundRect(
                            color = Color.White.copy(alpha = whiteAlpha),
                            topLeft = Offset(padding, ry + cellSize * 0.25f),
                            size = Size(innerSide, cellSize * 0.5f),
                            cornerRadius = beamCorner,
                        )
                    }
                }
                effect.clearedCols.forEach { c ->
                    val cxCol = padding + c * cellSize
                    drawRoundRect(
                        color = beamColor.copy(alpha = inv * 0.85f),
                        topLeft = Offset(cxCol + beamOffset, padding),
                        size = Size(beamThickness, innerSide),
                        cornerRadius = beamCorner,
                    )
                    if (fxProgress < 0.42f) {
                        val whiteAlpha = (1f - fxProgress / 0.42f) * 0.88f
                        drawRoundRect(
                            color = Color.White.copy(alpha = whiteAlpha),
                            topLeft = Offset(cxCol + cellSize * 0.25f, padding),
                            size = Size(cellSize * 0.5f, innerSide),
                            cornerRadius = beamCorner,
                        )
                    }
                }

                // 2. Expanding shockwave ring from the blast center
                if (effect.clearedCells.isNotEmpty()) {
                    var sumX = 0f
                    var sumY = 0f
                    for (pair in effect.clearedCells) {
                        sumX += pair.first.col + 0.5f
                        sumY += pair.first.row + 0.5f
                    }
                    val count = effect.clearedCells.size
                    val blastCenter = Offset(
                        padding + (sumX / count) * cellSize,
                        padding + (sumY / count) * cellSize,
                    )
                    val shockRadius = cellSize * (0.4f + fxProgress * 4.2f)
                    drawCircle(
                        color = beamPalette.highlight.copy(alpha = invSq * 0.82f),
                        radius = shockRadius,
                        center = blastCenter,
                        style = Stroke(width = (cellSize * 0.16f * inv).coerceAtLeast(1.5f)),
                    )
                }

                // 3. Flying glossy candy confetti + sparkling star dots (zero trig calls!)
                effect.clearedCells.forEachIndexed { idx, (pos, cell) ->
                    val cx = padding + (pos.col + 0.5f) * cellSize
                    val cy = padding + (pos.row + 0.5f) * cellSize
                    val pPalette = BlockPalettes[cell.colorId.coerceIn(0, 7)]

                    // Shrinking popping tile
                    if (fxProgress < 0.42f) {
                        val sScale = (1f - fxProgress / 0.42f).coerceIn(0f, 1f)
                        drawGlossyBlock(
                            colorId = cell.colorId,
                            topLeft = Offset(padding + pos.col * cellSize, padding + pos.row * cellSize),
                            cellSize = cellSize,
                            alpha = sScale,
                            scale = 0.35f + sScale * 0.72f,
                        )
                    }

                    // 3 crisp particles per cleared cell using precomputed direction table
                    for (p in 0 until 3) {
                        val dirIdx = (idx * 3 + p * 4) % BURST_DIR_COUNT
                        val speed = 0.85f + (p * 0.48f) + ((idx % 2) * 0.25f)
                        val dist = fxProgress * cellSize * speed
                        val px = cx + BURST_DX[dirIdx] * dist
                        val py = cy + BURST_DY[dirIdx] * dist + gravity
                        if (p == 0) {
                            // Bright white star spark
                            drawCircle(
                                color = Color.White.copy(alpha = inv),
                                radius = cellSize * (0.11f * inv + 0.025f),
                                center = Offset(px, py),
                            )
                        } else {
                            // Mini rounded candy shard flying outward
                            val shardSize = cellSize * (0.19f * inv + 0.05f)
                            drawRoundRect(
                                color = (if (p == 1) pPalette.light else pPalette.glow).copy(alpha = inv),
                                topLeft = Offset(px - shardSize * 0.5f, py - shardSize * 0.5f),
                                size = Size(shardSize, shardSize),
                                cornerRadius = CornerRadius(shardSize * 0.3f, shardSize * 0.3f),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TrayPieceCanvas(
    piece: TrayPiece,
    cellSizePx: Float,
    modifier: Modifier = Modifier,
    isDimmed: Boolean = false,
) {
    // Gentle spring pop-in when a new tray piece appears!
    val entryScale = remember(piece.uid) { Animatable(0.68f) }
    LaunchedEffect(piece.uid) {
        entryScale.animateTo(1f, spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow))
    }

    Canvas(
        modifier = modifier.graphicsLayer {
            val s = entryScale.value
            scaleX = s
            scaleY = s
        },
    ) {
        val totalW = piece.shape.cols * cellSizePx
        val totalH = piece.shape.rows * cellSizePx
        val ox = (size.width - totalW) * 0.5f
        val oy = (size.height - totalH) * 0.5f

        piece.shape.offsets.forEachIndexed { idx, off ->
            val badge = if (piece.collectibleCellIndex == idx) piece.collectible else null
            drawGlossyBlock(
                colorId = piece.colorId,
                topLeft = Offset(ox + off.col * cellSizePx, oy + off.row * cellSizePx),
                cellSize = cellSizePx,
                alpha = if (isDimmed) 0.2f else 1f,
                collectible = badge,
                drawDropShadow = !isDimmed,
            )
        }
    }
}

/**
 * Isolated draw-only overlay for silky smooth 60/120fps dragging with ZERO recompositions.
 */
@Composable
fun FloatingDragOverlay(
    dragController: DragController,
    boardRectProvider: () -> Rect,
    touchLiftPxProvider: () -> Float,
) {
    Canvas(modifier = Modifier.fillMaxSize()) {
        val piece = dragController.draggingPiece ?: return@Canvas
        val pointer = dragController.pointerInRoot
        val boardRect = boardRectProvider()
        val lift = touchLiftPxProvider()

        val cellSize = if (boardRect.width > 0f) {
            (boardRect.width * (1f - 0.044f)) / BOARD_SIZE
        } else {
            48f
        }
        val pieceW = piece.shape.cols * cellSize
        val pieceH = piece.shape.rows * cellSize
        val topLeftX = pointer.x - pieceW * 0.5f
        val topLeftY = pointer.y - lift - pieceH * 0.5f

        piece.shape.offsets.forEachIndexed { idx, off ->
            val badge = if (piece.collectibleCellIndex == idx) piece.collectible else null
            drawGlossyBlock(
                colorId = piece.colorId,
                topLeft = Offset(topLeftX + off.col * cellSize, topLeftY + off.row * cellSize),
                cellSize = cellSize,
                alpha = 0.96f,
                collectible = badge,
                scale = 1.04f,
                drawDropShadow = true,
            )
        }
    }
}

@Composable
fun PraiseCalloutOverlay(
    event: PraiseEvent?,
    boardRect: Rect,
    modifier: Modifier = Modifier,
) {
    if (event == null || boardRect.width <= 0f) return

    val scale = remember(event.id) { Animatable(0.4f) }
    val alpha = remember(event.id) { Animatable(1f) }
    val riseY = remember(event.id) { Animatable(0f) }

    LaunchedEffect(event.id) {
        scale.animateTo(1.18f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMediumLow))
        scale.animateTo(1.0f, tween(130))
        riseY.animateTo(-58f, tween(740, easing = FastOutSlowInEasing))
        alpha.animateTo(0f, tween(280))
    }

    val centerY = boardRect.top + (boardRect.height * 0.38f)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Box(
            modifier = Modifier
                .offset { IntOffset(0, (centerY + riseY.value).roundToInt()) }
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
                .drawWithCache {
                    val halo = Brush.radialGradient(
                        colors = listOf(
                            ComboYellow.copy(alpha = 0.45f),
                            Color(0xFF4BE2FF).copy(alpha = 0.22f),
                            Color.Transparent,
                        ),
                        radius = 175f,
                    )
                    onDrawBehind {
                        drawCircle(brush = halo, radius = 175f)
                    }
                },
            contentAlignment = Alignment.Center,
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                val mainText = if (event.comboCount >= 2) {
                    "Combo ${event.comboCount}!\n${event.label}"
                } else {
                    event.label
                }
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = mainText,
                        style = TextStyle(
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (event.comboCount >= 2) 32.sp else 36.sp,
                            lineHeight = 37.sp,
                            textAlign = TextAlign.Center,
                        ),
                        color = Color(0xFF0E2363),
                        modifier = Modifier.offset(x = 2.dp, y = 3.dp),
                    )
                    Text(
                        text = mainText,
                        style = TextStyle(
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = if (event.comboCount >= 2) 32.sp else 36.sp,
                            lineHeight = 37.sp,
                            textAlign = TextAlign.Center,
                            brush = Brush.verticalGradient(listOf(Color.White, ComboYellow)),
                        ),
                    )
                }
                // Celebratory +POINTS badge
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "+${event.pointsEarned}",
                        style = TextStyle(
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            textAlign = TextAlign.Center,
                        ),
                        color = Color(0xFF0E2363),
                        modifier = Modifier.offset(x = 2.dp, y = 2.dp),
                    )
                    Text(
                        text = "+${event.pointsEarned}",
                        style = TextStyle(
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 30.sp,
                            textAlign = TextAlign.Center,
                        ),
                        color = Color(0xFF7BFF4F),
                    )
                }
            }
        }
    }
}
