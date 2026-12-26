package com.example.game

object PuzzleEngine {

    fun emptyBoard(): List<List<BoardCell?>> =
        List(BOARD_SIZE) { List(BOARD_SIZE) { null } }

    fun createBoardWithStarterBlocks(level: LevelConfig? = null): List<List<BoardCell?>> {
        val mutable = MutableList(BOARD_SIZE) { MutableList<BoardCell?>(BOARD_SIZE) { null } }
        if (level != null) {
            level.prefilled.forEach { (r, c, cell) ->
                if (r in 0 until BOARD_SIZE && c in 0 until BOARD_SIZE) {
                    mutable[r][c] = cell
                }
            }
        }
        return mutable.map { it.toList() }
    }

    fun canPlace(
        board: List<List<BoardCell?>>,
        shape: BlockShape,
        anchorRow: Int,
        anchorCol: Int,
    ): Boolean {
        for (offset in shape.offsets) {
            val r = anchorRow + offset.row
            val c = anchorCol + offset.col
            if (r !in 0 until BOARD_SIZE || c !in 0 until BOARD_SIZE) return false
            if (board[r][c] != null) return false
        }
        return true
    }

    fun canShapeFitAnywhere(board: List<List<BoardCell?>>, shape: BlockShape): Boolean {
        for (r in 0..BOARD_SIZE - shape.rows) {
            for (c in 0..BOARD_SIZE - shape.cols) {
                if (canPlace(board, shape, r, c)) return true
            }
        }
        return false
    }

    fun hasAnyValidMove(board: List<List<BoardCell?>>, tray: List<TrayPiece?>): Boolean {
        val remaining = tray.filterNotNull()
        if (remaining.isEmpty()) return true
        return remaining.any { canShapeFitAnywhere(board, it.shape) }
    }

    fun previewLinesToClear(
        board: List<List<BoardCell?>>,
        shape: BlockShape,
        anchorRow: Int,
        anchorCol: Int,
    ): Pair<Set<Int>, Set<Int>> {
        if (!canPlace(board, shape, anchorRow, anchorCol)) return emptySet<Int>() to emptySet()
        // Zero-allocation row/col check using simple bitmasks (8x8 fits in 8 bits!)
        var rowMask = 0
        var colMask = 0
        val offsets = shape.offsets
        for (i in offsets.indices) {
            val r = anchorRow + offsets[i].row
            val c = anchorCol + offsets[i].col
            rowMask = rowMask or (1 shl r)
            colMask = colMask or (1 shl c)
        }
        var fullRows: MutableSet<Int>? = null
        for (r in 0 until BOARD_SIZE) {
            if ((rowMask and (1 shl r)) == 0) continue
            var allFilled = true
            for (c in 0 until BOARD_SIZE) {
                if (board[r][c] == null && !coversCell(offsets, anchorRow, anchorCol, r, c)) {
                    allFilled = false
                    break
                }
            }
            if (allFilled) {
                if (fullRows == null) fullRows = HashSet(4)
                fullRows.add(r)
            }
        }
        var fullCols: MutableSet<Int>? = null
        for (c in 0 until BOARD_SIZE) {
            if ((colMask and (1 shl c)) == 0) continue
            var allFilled = true
            for (r in 0 until BOARD_SIZE) {
                if (board[r][c] == null && !coversCell(offsets, anchorRow, anchorCol, r, c)) {
                    allFilled = false
                    break
                }
            }
            if (allFilled) {
                if (fullCols == null) fullCols = HashSet(4)
                fullCols.add(c)
            }
        }
        return (fullRows ?: emptySet()) to (fullCols ?: emptySet())
    }

    private fun coversCell(
        offsets: List<GridPos>,
        anchorRow: Int,
        anchorCol: Int,
        r: Int,
        c: Int,
    ): Boolean {
        for (i in offsets.indices) {
            if (anchorRow + offsets[i].row == r && anchorCol + offsets[i].col == c) return true
        }
        return false
    }

    data class PlacementOutcome(
        val board: List<List<BoardCell?>>,
        val clearedRows: List<Int>,
        val clearedCols: List<Int>,
        val clearedCells: List<Pair<GridPos, BoardCell>>,
        val collectedCounts: Map<CollectibleType, Int>,
        val placedCellsCount: Int,
        val pointsEarned: Int,
        val newCombo: Int,
        val isAllClear: Boolean,
    )

    fun placePiece(
        board: List<List<BoardCell?>>,
        piece: TrayPiece,
        anchorRow: Int,
        anchorCol: Int,
        currentCombo: Int,
    ): PlacementOutcome? {
        if (!canPlace(board, piece.shape, anchorRow, anchorCol)) return null

        val mutable = board.map { it.toMutableList() }
        piece.shape.offsets.forEachIndexed { idx, offset ->
            val r = anchorRow + offset.row
            val c = anchorCol + offset.col
            val badge = if (piece.collectibleCellIndex == idx) piece.collectible else null
            mutable[r][c] = BoardCell(colorId = piece.colorId, collectible = badge)
        }

        val fullRows = (0 until BOARD_SIZE).filter { r -> mutable[r].all { it != null } }
        val fullCols = (0 until BOARD_SIZE).filter { c -> (0 until BOARD_SIZE).all { r -> mutable[r][c] != null } }
        val linesCleared = fullRows.size + fullCols.size

        val clearedPositions = linkedSetOf<GridPos>()
        fullRows.forEach { r -> for (c in 0 until BOARD_SIZE) clearedPositions.add(GridPos(r, c)) }
        fullCols.forEach { c -> for (r in 0 until BOARD_SIZE) clearedPositions.add(GridPos(r, c)) }

        val clearedCells = mutableListOf<Pair<GridPos, BoardCell>>()
        val collected = mutableMapOf<CollectibleType, Int>()
        for (pos in clearedPositions) {
            val cell = mutable[pos.row][pos.col]
            if (cell != null) {
                clearedCells.add(pos to cell)
                cell.collectible?.let { type ->
                    collected[type] = (collected[type] ?: 0) + 1
                }
                mutable[pos.row][pos.col] = null
            }
        }

        val placedCount = piece.shape.offsets.size
        val newCombo = if (linesCleared > 0) currentCombo + 1 else 0
        val isAllClear = linesCleared > 0 && mutable.all { row -> row.all { it == null } }

        val points = calculatePoints(
            placedCount = placedCount,
            linesCleared = linesCleared,
            combo = newCombo,
            isAllClear = isAllClear,
        )

        return PlacementOutcome(
            board = mutable.map { it.toList() },
            clearedRows = fullRows,
            clearedCols = fullCols,
            clearedCells = clearedCells,
            collectedCounts = collected,
            placedCellsCount = placedCount,
            pointsEarned = points,
            newCombo = newCombo,
            isAllClear = isAllClear,
        )
    }

    fun calculatePoints(
        placedCount: Int,
        linesCleared: Int,
        combo: Int,
        isAllClear: Boolean,
    ): Int {
        if (linesCleared == 0) return placedCount
        val lineBase = when (linesCleared) {
            1 -> 10
            2 -> 30
            3 -> 60
            4 -> 100
            else -> linesCleared * 35
        }
        // Authentic Block Blast formula: placement points + base line points * (combo + 1)
        val comboMultiplier = (combo + 1).coerceAtLeast(1)
        val lineScore = lineBase * comboMultiplier
        val allClearBonus = if (isAllClear) 300 else 0
        return placedCount + lineScore + allClearBonus
    }

    fun praiseLabelFor(linesCleared: Int, combo: Int, isAllClear: Boolean): String = when {
        isAllClear -> "PERFECT!"
        linesCleared >= 4 -> "UNBELIEVABLE!"
        linesCleared == 3 -> "FANTASTIC!"
        combo >= 5 -> "AWESOME!"
        combo >= 3 || linesCleared == 2 -> "GREAT!"
        else -> "GOOD!"
    }
}
