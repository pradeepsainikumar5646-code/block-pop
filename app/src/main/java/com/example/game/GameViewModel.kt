package com.example.game

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GamePreferencesRepository
import com.example.ui.theme.GameSkin
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class InfoDialogType {
    HOW_TO_PLAY,
    TERMS,
    PRIVACY,
}

data class GameUiState(
    val isLoading: Boolean = true,
    val acceptedTerms: Boolean = false,
    val mode: GameMode = GameMode.CLASSIC,
    val board: List<List<BoardCell?>> = PuzzleEngine.emptyBoard(),
    val tray: List<TrayPiece?> = listOf(null, null, null),
    val score: Int = 0,
    val bestScore: Int = 0,
    val combo: Int = 0,
    val bestCombo: Int = 0,
    val isNewBest: Boolean = false,
    val skin: GameSkin = GameSkin.CLASSIC,
    val settings: GameSettings = GameSettings(),
    val showSettings: Boolean = false,
    val showLevelsMap: Boolean = false,
    val showAchievements: Boolean = false,
    val activeInfoDialog: InfoDialogType? = null,
    val isGameOver: Boolean = false,
    val isLevelClear: Boolean = false,
    val reviveUsedThisRound: Boolean = false,
    // Adventure mode state
    val levelNumber: Int = 1,
    val highestUnlockedLevel: Int = 1,
    val levelTargetScore: Int = 150,
    val levelTargets: Map<CollectibleType, Int> = emptyMap(),
    val levelRemaining: Map<CollectibleType, Int> = emptyMap(),
    // Achievements & Stats
    val stats: PlayerStats = PlayerStats(),
    val unlockedAchievements: Set<String> = emptySet(),
    val achievementToast: AchievementDef? = null,
    // Live FX
    val praiseEvent: PraiseEvent? = null,
    val clearEffects: List<ClearEffect> = emptyList(),
    val lastPlacedCells: Set<GridPos> = emptySet(),
    val boardShakeToken: Long = 0L,
)

class GameViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = GamePreferencesRepository(application)
    val feedback = SoundAndHaptics(application)

    private var uidCounter = System.currentTimeMillis()
    private var fxCounter = 0L

    private fun nextUid(): Long = ++uidCounter
    private fun nextFxId(): Long = ++fxCounter

    private val _uiState = MutableStateFlow(GameUiState())
    val uiState: StateFlow<GameUiState> = _uiState.asStateFlow()

    init {
        viewModelScope.launch {
            val saved = repo.stateFlow.first()
            feedback.updateSettings(saved.settings)

            val startLevel = AdventureLevels.getLevel(saved.currentLevel)
            val initialBoard = PuzzleEngine.createBoardWithStarterBlocks(startLevel)
            val initialTray = BlockShapes.generateTray(
                board = initialBoard,
                nextUid = ::nextUid,
                remainingTargets = startLevel.targets,
            )

            _uiState.value = GameUiState(
                isLoading = false,
                acceptedTerms = saved.acceptedTerms,
                mode = GameMode.ADVENTURE,
                board = initialBoard,
                tray = initialTray,
                score = 0,
                bestScore = saved.bestScore,
                combo = 0,
                bestCombo = saved.bestCombo,
                skin = saved.skin,
                settings = saved.settings,
                levelNumber = startLevel.levelNumber,
                highestUnlockedLevel = saved.currentLevel,
                levelTargetScore = startLevel.targetScore,
                levelTargets = startLevel.targets,
                levelRemaining = startLevel.targets,
                stats = saved.stats,
                unlockedAchievements = saved.unlockedAchievements,
                isGameOver = false,
            )
        }
    }

    private fun createInvitingClassicStartBoard(): List<List<BoardCell?>> {
        // Fresh clean 8x8 board matching the reference Classic screenshot!
        val mutable = MutableList(BOARD_SIZE) { MutableList<BoardCell?>(BOARD_SIZE) { null } }
        // Place a subtle playful starter piece in the center (like the yellow L in the screenshot)
        mutable[2][4] = BoardCell(colorId = 0)
        mutable[3][2] = BoardCell(colorId = 0)
        mutable[3][3] = BoardCell(colorId = 0)
        mutable[3][4] = BoardCell(colorId = 0)
        return mutable.map { it.toList() }
    }

    fun acceptTerms() {
        feedback.playButton()
        _uiState.update { it.copy(acceptedTerms = true) }
        viewModelScope.launch { repo.acceptTerms() }
    }

    fun openSettings() {
        feedback.playButton()
        _uiState.update { it.copy(showSettings = true) }
    }

    fun closeSettings() {
        feedback.playButton()
        _uiState.update { it.copy(showSettings = false) }
    }

    fun openInfoDialog(type: InfoDialogType) {
        feedback.playButton()
        _uiState.update { it.copy(activeInfoDialog = type) }
    }

    fun closeInfoDialog() {
        feedback.playButton()
        _uiState.update { it.copy(activeInfoDialog = null) }
    }

    fun toggleSound() {
        val next = _uiState.value.settings.let { it.copy(soundEnabled = !it.soundEnabled) }
        updateSettingsInternal(next)
        if (next.soundEnabled) feedback.playButton()
    }

    fun toggleBgm() {
        val next = _uiState.value.settings.let { it.copy(bgmEnabled = !it.bgmEnabled) }
        updateSettingsInternal(next)
        feedback.playButton()
    }

    fun toggleVibration() {
        val current = _uiState.value.settings
        val next = current.copy(
            vibrationEnabled = !current.vibrationEnabled,
            vibrationIntensity = if (!current.vibrationEnabled && current.vibrationIntensity < 0.2f) {
                0.6f
            } else {
                current.vibrationIntensity
            },
        )
        updateSettingsInternal(next)
        if (next.vibrationEnabled) feedback.previewVibration(next.vibrationIntensity)
    }

    fun setVibrationIntensity(value: Float) {
        val clamped = value.coerceIn(0f, 1f)
        val next = _uiState.value.settings.copy(
            vibrationEnabled = clamped > 0.02f,
            vibrationIntensity = clamped,
        )
        updateSettingsInternal(next)
    }

    fun previewVibrationPulse() {
        feedback.previewVibration(_uiState.value.settings.vibrationIntensity)
    }

    private fun updateSettingsInternal(next: GameSettings) {
        feedback.updateSettings(next)
        _uiState.update { it.copy(settings = next) }
        viewModelScope.launch { repo.updateSettings(next) }
    }

    fun cycleSkin() {
        feedback.playButton()
        val entries = GameSkin.entries
        val nextIdx = (entries.indexOf(_uiState.value.skin) + 1) % entries.size
        val nextSkin = entries[nextIdx]
        _uiState.update { it.copy(skin = nextSkin) }
        viewModelScope.launch { repo.updateSkin(nextSkin) }
    }

    fun openLevelsMap() {
        feedback.playButton()
        _uiState.update { it.copy(showLevelsMap = true, showSettings = false) }
    }

    fun closeLevelsMap() {
        feedback.playButton()
        _uiState.update { it.copy(showLevelsMap = false) }
    }

    fun selectAdventureLevel(levelNum: Int) {
        if (levelNum < 1 || levelNum > _uiState.value.highestUnlockedLevel) return
        feedback.playButton()
        _uiState.update { it.copy(showLevelsMap = false) }
        startAdventureLevel(levelNum)
    }

    fun switchMode(mode: GameMode) {
        feedback.playButton()
        if (mode == GameMode.CLASSIC) {
            startClassicGame(keepSettingsOpen = false)
        } else {
            _uiState.update { it.copy(showLevelsMap = true, showSettings = false) }
        }
    }

    fun replayCurrentMode() {
        feedback.playButton()
        val current = _uiState.value
        if (current.mode == GameMode.CLASSIC) {
            startClassicGame(keepSettingsOpen = false)
        } else {
            startAdventureLevel(current.levelNumber)
        }
    }

    fun openAchievements() {
        feedback.playButton()
        _uiState.update { it.copy(showAchievements = true, showSettings = false) }
    }

    fun closeAchievements() {
        feedback.playButton()
        _uiState.update { it.copy(showAchievements = false) }
    }

    fun onHoverSnap(willClear: Boolean) {
        feedback.playHoverSnap(willClear)
    }

    fun nextAdventureLevel() {
        feedback.playButton()
        val nextLevel = _uiState.value.levelNumber + 1
        val newHighest = maxOf(_uiState.value.highestUnlockedLevel, nextLevel)
        val updatedStats = _uiState.value.stats.copy(highestLevel = newHighest)
        val newlyUnlocked = AchievementsCatalog.newlyUnlocked(updatedStats, _uiState.value.unlockedAchievements)
        val updatedUnlocked = _uiState.value.unlockedAchievements + newlyUnlocked.map { it.id }
        if (newlyUnlocked.isNotEmpty()) {
            feedback.playAchievement()
        }
        _uiState.update {
            it.copy(
                highestUnlockedLevel = newHighest,
                stats = updatedStats,
                unlockedAchievements = updatedUnlocked,
                achievementToast = newlyUnlocked.firstOrNull() ?: it.achievementToast,
            )
        }
        viewModelScope.launch { repo.saveStatsAndAchievements(updatedStats, updatedUnlocked) }
        newlyUnlocked.firstOrNull()?.let { toast ->
            viewModelScope.launch {
                delay(2800)
                _uiState.update { s -> if (s.achievementToast?.id == toast.id) s.copy(achievementToast = null) else s }
            }
        }
        startAdventureLevel(nextLevel)
    }

    private fun startClassicGame(keepSettingsOpen: Boolean) {
        val board = createInvitingClassicStartBoard()
        val tray = BlockShapes.generateTray(board, ::nextUid)
        _uiState.update {
            it.copy(
                mode = GameMode.CLASSIC,
                board = board,
                tray = tray,
                score = 0,
                combo = 0,
                isNewBest = false,
                showSettings = keepSettingsOpen,
                isGameOver = false,
                isLevelClear = false,
                reviveUsedThisRound = false,
                praiseEvent = null,
                clearEffects = emptyList(),
                lastPlacedCells = emptySet(),
            )
        }
        viewModelScope.launch { repo.saveClassicSession(board, tray, 0, 0) }
    }

    private fun startAdventureLevel(levelNum: Int) {
        val config = AdventureLevels.getLevel(levelNum)
        val board = PuzzleEngine.createBoardWithStarterBlocks(config)
        val tray = BlockShapes.generateTray(
            board = board,
            nextUid = ::nextUid,
            remainingTargets = config.targets,
        )
        _uiState.update {
            it.copy(
                mode = GameMode.ADVENTURE,
                board = board,
                tray = tray,
                score = 0,
                combo = 0,
                isNewBest = false,
                showSettings = false,
                isGameOver = false,
                isLevelClear = false,
                reviveUsedThisRound = false,
                levelNumber = config.levelNumber,
                levelTargetScore = config.targetScore,
                levelTargets = config.targets,
                levelRemaining = config.targets,
                praiseEvent = null,
                clearEffects = emptyList(),
                lastPlacedCells = emptySet(),
            )
        }
    }

    fun continueAfterRewardedAd() {
        val current = _uiState.value
        if (!current.isGameOver || current.reviveUsedThisRound) return

        // Clear the center 4x4 area so the player gets generous breathing room to continue!
        val mutable = current.board.map { it.toMutableList() }
        val clearedCells = mutableListOf<Pair<GridPos, BoardCell>>()
        for (r in 2..5) {
            for (c in 2..5) {
                mutable[r][c]?.let { cell ->
                    clearedCells.add(GridPos(r, c) to cell)
                    mutable[r][c] = null
                }
            }
        }
        val clearedBoard = mutable.map { it.toList() }
        val freshTray = BlockShapes.generateTray(
            board = clearedBoard,
            nextUid = ::nextUid,
            remainingTargets = if (current.mode == GameMode.ADVENTURE) current.levelRemaining else null,
        )

        feedback.playLevelClear()
        val fx = if (clearedCells.isNotEmpty()) {
            ClearEffect(
                id = nextFxId(),
                clearedCells = clearedCells,
                clearedRows = listOf(3, 4),
                clearedCols = listOf(3, 4),
                primaryColorId = 0,
            )
        } else {
            null
        }

        _uiState.update {
            it.copy(
                board = clearedBoard,
                tray = freshTray,
                isGameOver = false,
                reviveUsedThisRound = true,
                clearEffects = if (fx != null) it.clearEffects + fx else it.clearEffects,
                boardShakeToken = nextFxId(),
            )
        }
        if (fx != null) {
            viewModelScope.launch {
                delay(560)
                _uiState.update { state ->
                    state.copy(clearEffects = state.clearEffects.filterNot { it.id == fx.id })
                }
            }
        }
    }

    fun onPiecePicked() {
        feedback.playPick()
    }

    fun tryPlacePiece(trayIndex: Int, anchorRow: Int, anchorCol: Int): Boolean {
        val current = _uiState.value
        if (current.isGameOver || current.isLevelClear) return false
        val piece = current.tray.getOrNull(trayIndex) ?: return false

        val outcome = PuzzleEngine.placePiece(
            board = current.board,
            piece = piece,
            anchorRow = anchorRow,
            anchorCol = anchorCol,
            currentCombo = current.combo,
        ) ?: return false

        val petBonus = if (current.mode == GameMode.ADVENTURE) {
            outcome.collectedCounts.values.sum() * 20
        } else {
            0
        }
        val movePoints = outcome.pointsEarned + petBonus
        val newScore = current.score + movePoints
        val isNewBest = newScore > current.bestScore && newScore > 0
        val newBestScore = maxOf(current.bestScore, newScore)
        val newBestCombo = maxOf(current.bestCombo, outcome.newCombo)

        // Update Adventure remaining collectibles
        val updatedRemaining = if (current.mode == GameMode.ADVENTURE) {
            current.levelRemaining.mapValues { (type, count) ->
                (count - (outcome.collectedCounts[type] ?: 0)).coerceAtLeast(0)
            }
        } else {
            current.levelRemaining
        }

        val levelWon = current.mode == GameMode.ADVENTURE &&
            current.levelTargetScore > 0 &&
            newScore >= current.levelTargetScore
        val newHighestUnlocked = if (levelWon) {
            maxOf(current.highestUnlockedLevel, current.levelNumber + 1)
        } else {
            current.highestUnlockedLevel
        }

        // Remove placed piece from tray; refill if empty
        val updatedTray = current.tray.toMutableList()
        updatedTray[trayIndex] = null
        val finalTray = if (updatedTray.all { it == null } && !levelWon) {
            BlockShapes.generateTray(
                board = outcome.board,
                nextUid = ::nextUid,
                remainingTargets = if (current.mode == GameMode.ADVENTURE) updatedRemaining else null,
            )
        } else {
            updatedTray.toList()
        }

        val linesCleared = outcome.clearedRows.size + outcome.clearedCols.size
        val gameOver = !levelWon && !PuzzleEngine.hasAnyValidMove(outcome.board, finalTray)

        // Build FX events
        val placedPositions = piece.shape.offsets.map {
            GridPos(anchorRow + it.row, anchorCol + it.col)
        }.toSet()

        val fxEffect = if (linesCleared > 0) {
            ClearEffect(
                id = nextFxId(),
                clearedCells = outcome.clearedCells,
                clearedRows = outcome.clearedRows,
                clearedCols = outcome.clearedCols,
                primaryColorId = piece.colorId,
            )
        } else {
            null
        }

        val praise = if (linesCleared > 0) {
            val avgR = outcome.clearedCells.map { it.first.row }.average().toFloat()
            val avgC = outcome.clearedCells.map { it.first.col }.average().toFloat()
            PraiseEvent(
                id = nextFxId(),
                label = PuzzleEngine.praiseLabelFor(linesCleared, outcome.newCombo, outcome.isAllClear),
                comboCount = outcome.newCombo,
                pointsEarned = movePoints,
                linesCleared = linesCleared,
                centerRow = avgR,
                centerCol = avgC,
            )
        } else {
            null
        }

        // Play audio & haptics
        when {
            levelWon -> feedback.playLevelClear()
            linesCleared > 0 -> feedback.playClear(linesCleared, outcome.newCombo)
            else -> feedback.playPlace()
        }

        // Update cumulative stats & check newly unlocked Achievements!
        val updatedStats = current.stats.copy(
            bestScore = newBestScore,
            bestCombo = newBestCombo,
            totalLinesCleared = current.stats.totalLinesCleared + linesCleared,
            totalBlocksPlaced = current.stats.totalBlocksPlaced + 1,
            maxLinesSingleMove = maxOf(current.stats.maxLinesSingleMove, linesCleared),
            allClearCount = current.stats.allClearCount + (if (outcome.isAllClear) 1 else 0),
            highestLevel = maxOf(current.stats.highestLevel, newHighestUnlocked),
        )
        val newlyUnlocked = AchievementsCatalog.newlyUnlocked(updatedStats, current.unlockedAchievements)
        val updatedUnlocked = current.unlockedAchievements + newlyUnlocked.map { it.id }
        if (newlyUnlocked.isNotEmpty()) {
            viewModelScope.launch {
                delay(180)
                feedback.playAchievement()
            }
        }

        if (gameOver) {
            viewModelScope.launch {
                delay(320)
                feedback.playGameOver()
            }
        }

        _uiState.update {
            it.copy(
                board = outcome.board,
                tray = finalTray,
                score = newScore,
                bestScore = newBestScore,
                combo = outcome.newCombo,
                bestCombo = newBestCombo,
                isNewBest = it.isNewBest || isNewBest,
                highestUnlockedLevel = newHighestUnlocked,
                levelRemaining = updatedRemaining,
                isLevelClear = levelWon,
                isGameOver = gameOver,
                stats = updatedStats,
                unlockedAchievements = updatedUnlocked,
                achievementToast = newlyUnlocked.firstOrNull() ?: it.achievementToast,
                praiseEvent = praise ?: it.praiseEvent,
                clearEffects = if (fxEffect != null) it.clearEffects + fxEffect else it.clearEffects,
                lastPlacedCells = placedPositions,
                boardShakeToken = if (linesCleared >= 2 || outcome.isAllClear) nextFxId() else it.boardShakeToken,
            )
        }

        // Persist asynchronously
        viewModelScope.launch {
            repo.saveStatsAndAchievements(updatedStats, updatedUnlocked)
            if (current.mode == GameMode.CLASSIC) {
                if (gameOver) {
                    repo.clearClassicSession()
                } else {
                    repo.saveClassicSession(outcome.board, finalTray, newScore, outcome.newCombo)
                }
            }
        }

        newlyUnlocked.firstOrNull()?.let { toast ->
            viewModelScope.launch {
                delay(2800)
                _uiState.update { s -> if (s.achievementToast?.id == toast.id) s.copy(achievementToast = null) else s }
            }
        }

        // Auto-clear transient FX
        viewModelScope.launch {
            delay(180)
            _uiState.update { state ->
                if (state.lastPlacedCells == placedPositions) state.copy(lastPlacedCells = emptySet()) else state
            }
        }
        if (fxEffect != null) {
            viewModelScope.launch {
                delay(560)
                _uiState.update { state ->
                    state.copy(clearEffects = state.clearEffects.filterNot { it.id == fxEffect.id })
                }
            }
        }
        if (praise != null) {
            viewModelScope.launch {
                delay(1200)
                _uiState.update { state ->
                    if (state.praiseEvent?.id == praise.id) state.copy(praiseEvent = null) else state
                }
            }
        }

        return true
    }

    override fun onCleared() {
        super.onCleared()
        feedback.release()
    }
}
