package com.example.game

import androidx.compose.runtime.Immutable

const val BOARD_SIZE = 8

enum class GameMode {
    CLASSIC,
    ADVENTURE,
}

enum class CollectibleType(val id: Int) {
    CALICO(1),
    GINGER(2),
    SKY_TABBY(3);

    companion object {
        fun fromId(id: Int): CollectibleType? = entries.firstOrNull { it.id == id }
    }
}

@Immutable
data class GridPos(val row: Int, val col: Int)

@Immutable
data class BoardCell(
    val colorId: Int,
    val collectible: CollectibleType? = null,
)

@Immutable
data class BlockShape(
    val id: String,
    val offsets: List<GridPos>,
) {
    val rows: Int = (offsets.maxOfOrNull { it.row } ?: 0) + 1
    val cols: Int = (offsets.maxOfOrNull { it.col } ?: 0) + 1
}

@Immutable
data class TrayPiece(
    val uid: Long,
    val shape: BlockShape,
    val colorId: Int,
    val collectibleCellIndex: Int? = null,
    val collectible: CollectibleType? = null,
)

@Immutable
data class LevelConfig(
    val levelNumber: Int,
    val targets: Map<CollectibleType, Int>,
    val prefilled: List<Triple<Int, Int, BoardCell>>,
    val targetScore: Int,
)

@Immutable
data class PraiseEvent(
    val id: Long,
    val label: String,
    val comboCount: Int,
    val pointsEarned: Int,
    val linesCleared: Int,
    val centerRow: Float,
    val centerCol: Float,
)

@Immutable
data class ClearEffect(
    val id: Long,
    val clearedCells: List<Pair<GridPos, BoardCell>>,
    val clearedRows: List<Int>,
    val clearedCols: List<Int>,
    val primaryColorId: Int,
)

@Immutable
data class GameSettings(
    val soundEnabled: Boolean = true,
    val bgmEnabled: Boolean = false,
    val vibrationEnabled: Boolean = true,
    val vibrationIntensity: Float = 0.7f,
)
