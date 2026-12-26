package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.BOARD_SIZE
import com.example.game.CollectibleType
import com.example.game.GameMode
import com.example.game.GameUiState
import com.example.game.GameViewModel
import com.example.game.PuzzleEngine
import com.example.game.TrayPiece
import com.example.ui.components.BoardCanvas
import com.example.ui.components.CrownGraphic
import com.example.ui.components.DragController
import com.example.ui.components.FloatingDragOverlay
import com.example.ui.components.PraiseCalloutOverlay
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.SnapPreview
import com.example.ui.components.TrayPieceCanvas
import com.example.ui.components.drawPetBadgeInRect
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CrownGold
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameSkin
import com.example.ui.theme.GlossGoldBottom
import com.example.ui.theme.GlossGoldTop
import com.example.ui.theme.GlossGreenTop
import com.example.ui.theme.ModalBorderLight
import com.example.ui.theme.NunitoFontFamily
import kotlin.math.roundToInt

@Composable
fun BlockPopApp(
    state: GameUiState,
    viewModel: GameViewModel,
    onExitApp: () -> Unit = {},
) {
    var showExitConfirm by remember { mutableStateOf(false) }

    // Handle Android back button for modals, mode navigation, and exit confirmation
    BackHandler(enabled = true) {
        when {
            showExitConfirm -> showExitConfirm = false
            state.activeInfoDialog != null -> viewModel.closeInfoDialog()
            state.showAchievements -> viewModel.closeAchievements()
            state.showLevelsMap -> viewModel.closeLevelsMap()
            state.showSettings -> viewModel.closeSettings()
            state.mode == GameMode.ADVENTURE -> viewModel.switchMode(GameMode.CLASSIC)
            else -> showExitConfirm = true
        }
    }

    if (state.isLoading) {
        RoyalBackdrop(skin = state.skin) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = CrownGold, strokeWidth = 4.dp)
            }
        }
        return
    }

    if (!state.acceptedTerms) {
        Box(modifier = Modifier.fillMaxSize()) {
            WelcomeScreen(
                skin = state.skin,
                onAccept = viewModel::acceptTerms,
                onOpenTerms = { viewModel.openInfoDialog(com.example.game.InfoDialogType.TERMS) },
                onOpenPrivacy = { viewModel.openInfoDialog(com.example.game.InfoDialogType.PRIVACY) },
            )
            state.activeInfoDialog?.let { dialogType ->
                InfoModal(
                    skin = state.skin,
                    type = dialogType,
                    onDismiss = viewModel::closeInfoDialog,
                )
            }
        }
        return
    }

    // High-performance drag controller (read ONLY inside Canvas draw scopes -> ZERO lag!)
    var boardRectInRoot by remember { mutableStateOf(Rect.Zero) }
    val dragController = remember { DragController() }

    val density = LocalDensity.current
    val touchLiftPx = with(density) {
        if (boardRectInRoot.width > 0f) {
            ((boardRectInRoot.width / BOARD_SIZE) * 1.9f).coerceIn(58.dp.toPx(), 108.dp.toPx())
        } else {
            76.dp.toPx()
        }
    }

    fun computeAnchor(piece: TrayPiece, pointerInRoot: Offset): Pair<Int, Int> {
        if (boardRectInRoot.width <= 0f) return Int.MIN_VALUE to Int.MIN_VALUE
        val padding = boardRectInRoot.width * 0.022f
        val cellSize = (boardRectInRoot.width - padding * 2f) / BOARD_SIZE
        val pieceW = piece.shape.cols * cellSize
        val pieceH = piece.shape.rows * cellSize
        val pieceTopLeftX = pointerInRoot.x - pieceW * 0.5f
        val pieceTopLeftY = pointerInRoot.y - touchLiftPx - pieceH * 0.5f
        val anchorCol = ((pieceTopLeftX - (boardRectInRoot.left + padding)) / cellSize).roundToInt()
        val anchorRow = ((pieceTopLeftY - (boardRectInRoot.top + padding)) / cellSize).roundToInt()
        return anchorRow to anchorCol
    }

    fun computeSnapForAnchor(piece: TrayPiece, anchorRow: Int, anchorCol: Int): SnapPreview? {
        if (anchorRow == Int.MIN_VALUE || anchorCol == Int.MIN_VALUE) return null
        val board = state.board
        if (!PuzzleEngine.canPlace(board, piece.shape, anchorRow, anchorCol)) return null
        val (previewRows, previewCols) = PuzzleEngine.previewLinesToClear(board, piece.shape, anchorRow, anchorCol)
        return SnapPreview(
            piece = piece,
            anchorRow = anchorRow,
            anchorCol = anchorCol,
            previewClearRows = previewRows,
            previewClearCols = previewCols,
        )
    }

    RoyalBackdrop(skin = state.skin) {
        Box(modifier = Modifier.fillMaxSize()) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top Bar (Crown + Best Score | Mode Chip | Settings Gear)
                TopHudBar(
                    skin = state.skin,
                    mode = state.mode,
                    bestScore = state.bestScore,
                    vibrationEnabled = state.settings.vibrationEnabled,
                    onToggleMode = {
                        if (state.mode == GameMode.CLASSIC) {
                            viewModel.openLevelsMap()
                        } else {
                            viewModel.switchMode(GameMode.CLASSIC)
                        }
                    },
                    onOpenAchievements = viewModel::openAchievements,
                    onOpenSettings = viewModel::openSettings,
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(),
                )

                // Score / Adventure Level Header
                if (state.mode == GameMode.CLASSIC) {
                    Spacer(modifier = Modifier.height(6.dp))
                    AnimatedScoreDisplay(
                        score = state.score,
                        combo = state.combo,
                        isNewBest = state.isNewBest,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                } else {
                    Spacer(modifier = Modifier.height(6.dp))
                    AdventureHeaderBanner(
                        skin = state.skin,
                        levelNumber = state.levelNumber,
                        score = state.score,
                        targetScore = state.levelTargetScore,
                        targets = state.levelTargets,
                        remaining = state.levelRemaining,
                        onOpenLevelsMap = viewModel::openLevelsMap,
                        modifier = Modifier
                            .widthIn(max = 520.dp)
                            .fillMaxWidth(),
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                }

                // Main 8x8 Board Area (adapts to available container height & width!)
                val boardDesc = stringResource(R.string.cd_game_board)
                BoxWithConstraints(
                    modifier = Modifier
                        .weight(1f)
                        .widthIn(max = 520.dp)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center,
                ) {
                    val boardSide = minOf(maxWidth, maxHeight)
                    BoardCanvas(
                        board = state.board,
                        skin = state.skin,
                        dragController = dragController,
                        clearEffects = state.clearEffects,
                        lastPlacedCells = state.lastPlacedCells,
                        shakeToken = state.boardShakeToken,
                        modifier = Modifier
                            .size(boardSide)
                            .semantics { contentDescription = boardDesc }
                            .onGloballyPositioned { coords ->
                                val next = coords.boundsInRoot()
                                if (next != boardRectInRoot) boardRectInRoot = next
                            },
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Bottom 3-piece Drag Tray
                Row(
                    modifier = Modifier
                        .widthIn(max = 520.dp)
                        .fillMaxWidth()
                        .height(126.dp)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    state.tray.forEachIndexed { idx, piece ->
                        TraySlot(
                            piece = piece,
                            isDraggingThis = dragController.draggingTrayIndex == idx,
                            canFit = piece?.let { PuzzleEngine.canShapeFitAnywhere(state.board, it.shape) } ?: false,
                            onDragStart = { startPointerInRoot ->
                                if (piece != null) {
                                    viewModel.onPiecePicked()
                                    val (ar, ac) = computeAnchor(piece, startPointerInRoot)
                                    dragController.start(
                                        idx,
                                        piece,
                                        startPointerInRoot,
                                        ar,
                                        ac,
                                        computeSnapForAnchor(piece, ar, ac),
                                    )
                                }
                            },
                            onDragMove = { pointerInRoot ->
                                if (piece != null) {
                                    val (ar, ac) = computeAnchor(piece, pointerInRoot)
                                    if (dragController.updatePointer(pointerInRoot, ar, ac)) {
                                        val nextSnap = computeSnapForAnchor(piece, ar, ac)
                                        dragController.updateSnap(nextSnap)
                                        if (nextSnap != null) {
                                            viewModel.onHoverSnap(
                                                nextSnap.previewClearRows.isNotEmpty() ||
                                                    nextSnap.previewClearCols.isNotEmpty(),
                                            )
                                        }
                                    }
                                }
                            },
                            onDragEnd = {
                                val snap = dragController.end()
                                if (snap != null) {
                                    viewModel.tryPlacePiece(idx, snap.anchorRow, snap.anchorCol)
                                }
                            },
                            onDragCancel = {
                                dragController.end()
                            },
                            slotIndex = idx,
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxSize(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(8.dp))
            }

            // Isolated zero-recomposition floating drag overlay
            FloatingDragOverlay(
                dragController = dragController,
                boardRectProvider = { boardRectInRoot },
                touchLiftPxProvider = { touchLiftPx },
            )

            // Floating Combo / Praise callout ("FANTASTIC!", "Combo 3!")
            PraiseCalloutOverlay(
                event = state.praiseEvent,
                boardRect = boardRectInRoot,
            )

            // Settings Modal
            if (state.showSettings) {
                SettingsModal(
                    skin = state.skin,
                    mode = state.mode,
                    settings = state.settings,
                    onClose = viewModel::closeSettings,
                    onToggleSound = viewModel::toggleSound,
                    onToggleBgm = viewModel::toggleBgm,
                    onToggleVibration = viewModel::toggleVibration,
                    onChangeVibrationIntensity = viewModel::setVibrationIntensity,
                    onVibrationPreview = viewModel::previewVibrationPulse,
                    onSwitchMode = viewModel::switchMode,
                    onOpenAchievements = viewModel::openAchievements,
                    onOpenHowToPlay = { viewModel.openInfoDialog(com.example.game.InfoDialogType.HOW_TO_PLAY) },
                    onReplay = viewModel::replayCurrentMode,
                    onCycleSkin = viewModel::cycleSkin,
                    onRequestExit = {
                        viewModel.closeSettings()
                        showExitConfirm = true
                    },
                )
            }

            // Level Clear Modal
            if (state.isLevelClear) {
                LevelClearModal(
                    skin = state.skin,
                    levelNumber = state.levelNumber,
                    score = state.score,
                    onNextLevel = viewModel::nextAdventureLevel,
                )
            }

            // Game Over Modal
            if (state.isGameOver) {
                GameOverModal(
                    skin = state.skin,
                    score = state.score,
                    bestScore = state.bestScore,
                    bestCombo = state.bestCombo,
                    isNewBest = state.isNewBest,
                    isAdventure = state.mode == GameMode.ADVENTURE,
                    onRetry = viewModel::replayCurrentMode,
                    onRequestExit = { showExitConfirm = true },
                )
            }

            // Info Dialog (How to Play / Terms / Privacy)
            state.activeInfoDialog?.let { dialogType ->
                InfoModal(
                    skin = state.skin,
                    type = dialogType,
                    onDismiss = viewModel::closeInfoDialog,
                )
            }

            // Exit Confirmation Modal
            if (showExitConfirm) {
                ExitConfirmModal(
                    skin = state.skin,
                    onConfirmExit = onExitApp,
                    onCancel = { showExitConfirm = false },
                )
            }

            // Levels Map / Selector Modal
            if (state.showLevelsMap) {
                LevelsMapModal(
                    skin = state.skin,
                    highestUnlockedLevel = state.highestUnlockedLevel,
                    currentLevel = state.levelNumber,
                    onSelectLevel = viewModel::selectAdventureLevel,
                    onClose = viewModel::closeLevelsMap,
                )
            }

            // Achievements Modal
            if (state.showAchievements) {
                AchievementsModal(
                    skin = state.skin,
                    stats = state.stats,
                    unlockedIds = state.unlockedAchievements,
                    onClose = viewModel::closeAchievements,
                )
            }

            // Floating Achievement Unlocked Toast
            state.achievementToast?.let { unlocked ->
                AchievementUnlockedToast(
                    achievement = unlocked,
                    skin = state.skin,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .windowInsetsPadding(WindowInsets.safeDrawing)
                        .padding(top = 56.dp, start = 20.dp, end = 20.dp),
                )
            }
        }
    }
}

@Composable
private fun TopHudBar(
    skin: GameSkin,
    mode: GameMode,
    bestScore: Int,
    vibrationEnabled: Boolean,
    onToggleMode: () -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.height(52.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Golden Crown + Best Score (exact match to Screenshot 5!)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            CrownGraphic(
                modifier = Modifier
                    .size(34.dp)
                    .semantics { contentDescription = "Best score crown" },
            )
            Text(
                text = bestScore.toString(),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 24.sp,
                color = CrownGold,
            )
        }

        // Right controls: Compact Mode pill + Settings gear
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .clip(RoundedCornerShape(50))
                    .background(skin.modalOuter.copy(alpha = if (mode == GameMode.CLASSIC) 0.78f else 0.58f))
                    .border(
                        width = if (mode == GameMode.CLASSIC) 1.5.dp else 1.dp,
                        color = if (mode == GameMode.CLASSIC) CrownGold.copy(alpha = 0.85f) else Color.White.copy(alpha = 0.25f),
                        shape = RoundedCornerShape(50),
                    )
                    .clickable(onClick = onToggleMode)
                    .testTag("mode_switch_pill")
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = if (mode == GameMode.CLASSIC) Icons.Rounded.SportsEsports else Icons.Rounded.Extension,
                    contentDescription = stringResource(R.string.cd_mode_switch),
                    tint = Color.White,
                    modifier = Modifier.size(18.dp),
                )
                Text(
                    text = if (mode == GameMode.CLASSIC) {
                        stringResource(R.string.mode_adventure)
                    } else {
                        stringResource(R.string.mode_classic)
                    },
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 14.sp,
                    color = Color.White,
                )
            }

            IconButton(
                onClick = onOpenAchievements,
                modifier = Modifier.testTag("open_achievements_button"),
            ) {
                Icon(
                    imageVector = Icons.Rounded.EmojiEvents,
                    contentDescription = stringResource(R.string.cd_open_achievements),
                    tint = CrownGold,
                    modifier = Modifier.size(27.dp),
                )
            }

            IconButton(
                onClick = onOpenSettings,
                modifier = Modifier.testTag("open_settings_button"),
            ) {
                Box {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = stringResource(R.string.cd_open_settings),
                        tint = Color(0xFFBBD0F7),
                        modifier = Modifier.size(30.dp),
                    )
                    // Small vibration status pill badge matching Screenshot 5 top-right gear!
                    if (!vibrationEnabled) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .offset(x = 3.dp, y = (-2).dp)
                                .size(11.dp)
                                .clip(CircleShape)
                                .background(AlertRed)
                                .border(1.5.dp, Color.White, CircleShape),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AnimatedScoreDisplay(
    score: Int,
    combo: Int,
    isNewBest: Boolean,
) {
    // Smoothly rolls up score numbers like a real arcade jackpot counter!
    val displayedScore by animateIntAsState(
        targetValue = score,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "rolling_score",
    )
    val pop = remember { Animatable(1f) }
    val glowAlpha = remember { Animatable(0f) }

    LaunchedEffect(score) {
        if (score > 0) {
            pop.snapTo(1.24f)
            glowAlpha.snapTo(0.75f)
            pop.animateTo(1f, spring(dampingRatio = 0.48f, stiffness = Spring.StiffnessMedium))
            glowAlpha.animateTo(0f, tween(340))
        }
    }

    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(modifier = Modifier.size(width = 168.dp, height = 68.dp)) {
                val a = glowAlpha.value
                if (a > 0.01f) {
                    drawCircle(
                        color = (if (combo >= 2 || isNewBest) CrownGold else Color(0xFF7CE8FF)).copy(alpha = a * 0.45f),
                        radius = size.minDimension * (0.65f + (1f - a) * 0.55f),
                    )
                }
            }
            Text(
                text = displayedScore.toString(),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 54.sp,
                color = if (isNewBest && score > 0) CrownGold else Color.White,
                modifier = Modifier
                    .testTag("score_display")
                    .graphicsLayer {
                        scaleX = pop.value
                        scaleY = pop.value
                    },
            )
        }
        if (combo >= 2) {
            Box(
                modifier = Modifier
                    .offset(y = (-6).dp)
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(GlossGoldTop, GlossGoldBottom)))
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "COMBO x$combo",
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color(0xFF472C00),
                )
            }
        }
    }
}

@Composable
private fun AdventureHeaderBanner(
    skin: GameSkin,
    levelNumber: Int,
    score: Int,
    targetScore: Int,
    targets: Map<CollectibleType, Int>,
    remaining: Map<CollectibleType, Int>,
    onOpenLevelsMap: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val totalGoal = targets.values.sum().coerceAtLeast(1)
    val done = (totalGoal - remaining.values.sum()).coerceIn(0, totalGoal)
    val catProgress = done.toFloat() / totalGoal
    val scoreProgress = if (targetScore > 0) (score.toFloat() / targetScore).coerceIn(0f, 1f) else 0f
    val progress = maxOf(catProgress, scoreProgress)

    Row(
        modifier = modifier
            .shadow(10.dp, RoundedCornerShape(20.dp))
            .clip(RoundedCornerShape(20.dp))
            .background(Brush.verticalGradient(listOf(skin.modalOuter, skin.modalInner)))
            .border(1.5.dp, ModalBorderLight.copy(alpha = 0.7f), RoundedCornerShape(20.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        // Level badge + progress bar (tap to open Levels Map!)
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .minimumInteractiveComponentSize()
                .clip(RoundedCornerShape(12.dp))
                .clickable(onClick = onOpenLevelsMap)
                .testTag("adventure_level_badge")
                .padding(horizontal = 4.dp, vertical = 2.dp),
        ) {
            Text(
                text = stringResource(R.string.adventure_level_label),
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                color = Color.White.copy(alpha = 0.85f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(Brush.verticalGradient(listOf(GlossGoldTop, GlossGoldBottom)))
                    .padding(horizontal = 12.dp, vertical = 2.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = levelNumber.toString(),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    color = Color(0xFF472C00),
                )
            }
            Spacer(modifier = Modifier.height(4.dp))
            Box(
                modifier = Modifier
                    .width(54.dp)
                    .height(6.dp)
                    .clip(RoundedCornerShape(50))
                    .background(skin.modalWell),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(progress.coerceAtLeast(0.08f))
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                        .background(GlossGreenTop),
                )
            }
        }

        // Score readout
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = stringResource(R.string.adventure_score_label),
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 11.sp,
                color = Color.White.copy(alpha = 0.82f),
            )
            Text(
                text = score.toString(),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 22.sp,
                color = Color.White,
            )
            Text(
                text = "/ $targetScore",
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 11.sp,
                color = CrownGold.copy(alpha = 0.9f),
            )
        }

        // Cute Cat Collectible target tracker (matches Screenshot 4!)
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(14.dp))
                .background(skin.modalWell.copy(alpha = 0.85f))
                .padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            targets.keys.forEach { type ->
                val left = remaining[type] ?: 0
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Canvas(modifier = Modifier.size(30.dp)) {
                        drawPetBadgeInRect(
                            type = type,
                            topLeft = Offset.Zero,
                            badgeSize = size.minDimension,
                            alpha = if (left == 0) 0.5f else 1f,
                        )
                    }
                    if (left == 0) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = "Completed",
                            tint = GlossGreenTop,
                            modifier = Modifier.size(16.dp),
                        )
                    } else {
                        Text(
                            text = left.toString(),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TraySlot(
    piece: TrayPiece?,
    isDraggingThis: Boolean,
    canFit: Boolean,
    onDragStart: (Offset) -> Unit,
    onDragMove: (Offset) -> Unit,
    onDragEnd: () -> Unit,
    onDragCancel: () -> Unit,
    slotIndex: Int,
    modifier: Modifier = Modifier,
) {
    var slotOriginInRoot by remember { mutableStateOf(Offset.Zero) }
    val desc = stringResource(R.string.cd_tray_piece)

    BoxWithConstraints(
        modifier = modifier
            .testTag("tray_slot_$slotIndex")
            .semantics { contentDescription = desc }
            .onGloballyPositioned { coords ->
                slotOriginInRoot = coords.boundsInRoot().topLeft
            }
            .pointerInput(piece?.uid) {
                if (piece == null) return@pointerInput
                detectDragGestures(
                    onDragStart = { localOffset ->
                        onDragStart(slotOriginInRoot + localOffset)
                    },
                    onDrag = { change, _ ->
                        change.consume()
                        onDragMove(slotOriginInRoot + change.position)
                    },
                    onDragEnd = { onDragEnd() },
                    onDragCancel = { onDragCancel() },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        if (piece != null) {
            val density = LocalDensity.current
            val maxDim = maxOf(piece.shape.rows, piece.shape.cols, 3)
            val cellDp = minOf(maxWidth / (maxDim + 0.6f), maxHeight / (maxDim + 0.6f)).coerceAtMost(28.dp)
            val cellPx = with(density) { cellDp.toPx() }

            TrayPieceCanvas(
                piece = piece,
                cellSizePx = cellPx,
                isDimmed = isDraggingThis || !canFit,
                modifier = Modifier.fillMaxSize(),
            )
        }
    }
}
