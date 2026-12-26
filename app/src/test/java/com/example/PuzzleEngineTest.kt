package com.example

import com.example.game.BOARD_SIZE
import com.example.game.BlockShapes
import com.example.game.BoardCell
import com.example.game.CollectibleType
import com.example.game.PuzzleEngine
import com.example.game.TrayPiece
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class PuzzleEngineTest {

    @Test
    fun canPlace_checksBoundsAndCollisions() {
        val board = PuzzleEngine.emptyBoard().map { it.toMutableList() }
        board[0][0] = BoardCell(colorId = 0)
        val dot = BlockShapes.findById("dot")!!
        val h2 = BlockShapes.findById("h2")!!

        assertFalse(PuzzleEngine.canPlace(board, dot, 0, 0))
        assertTrue(PuzzleEngine.canPlace(board, dot, 0, 1))
        assertFalse(PuzzleEngine.canPlace(board, h2, 0, BOARD_SIZE - 1))
        assertTrue(PuzzleEngine.canPlace(board, h2, 0, BOARD_SIZE - 2))
    }

    @Test
    fun placePiece_clearsFullRowAndCountsCollectibles() {
        val board = PuzzleEngine.emptyBoard().map { it.toMutableList() }
        for (c in 0 until BOARD_SIZE - 1) {
            board[3][c] = BoardCell(
                colorId = 1,
                collectible = if (c == 2) CollectibleType.CALICO else null,
            )
        }
        val dot = TrayPiece(
            uid = 1L,
            shape = BlockShapes.findById("dot")!!,
            colorId = 2,
            collectibleCellIndex = 0,
            collectible = CollectibleType.GINGER,
        )

        val outcome = PuzzleEngine.placePiece(board, dot, 3, BOARD_SIZE - 1, currentCombo = 1)
        assertNotNull(outcome)
        assertEquals(listOf(3), outcome!!.clearedRows)
        assertTrue(outcome.clearedCols.isEmpty())
        assertEquals(2, outcome.newCombo)
        assertEquals(1, outcome.collectedCounts[CollectibleType.CALICO])
        assertEquals(1, outcome.collectedCounts[CollectibleType.GINGER])
        assertTrue(outcome.isAllClear)
        assertTrue(outcome.board[3].all { it == null })
    }

    @Test
    fun placePiece_clearsRowAndColumnSimultaneously() {
        val board = PuzzleEngine.emptyBoard().map { it.toMutableList() }
        for (i in 0 until BOARD_SIZE) {
            if (i != 4) {
                board[4][i] = BoardCell(colorId = 3)
                board[i][4] = BoardCell(colorId = 4)
            }
        }
        val dot = TrayPiece(uid = 2L, shape = BlockShapes.findById("dot")!!, colorId = 0)
        val outcome = PuzzleEngine.placePiece(board, dot, 4, 4, currentCombo = 0)
        assertNotNull(outcome)
        assertEquals(listOf(4), outcome!!.clearedRows)
        assertEquals(listOf(4), outcome.clearedCols)
        assertEquals(1, outcome.newCombo)
        assertTrue(outcome.isAllClear)
    }

    @Test
    fun placePiece_resetsComboWhenNoLineCleared() {
        val board = PuzzleEngine.emptyBoard()
        val sq2 = TrayPiece(uid = 3L, shape = BlockShapes.findById("sq2")!!, colorId = 5)
        val outcome = PuzzleEngine.placePiece(board, sq2, 0, 0, currentCombo = 4)
        assertNotNull(outcome)
        assertEquals(0, outcome!!.newCombo)
        assertEquals(4, outcome.pointsEarned)
    }

    @Test
    fun placePiece_returnsNullWhenBlocked() {
        val board = PuzzleEngine.emptyBoard().map { it.toMutableList() }
        board[1][1] = BoardCell(colorId = 0)
        val sq2 = TrayPiece(uid = 4L, shape = BlockShapes.findById("sq2")!!, colorId = 2)
        assertNull(PuzzleEngine.placePiece(board, sq2, 0, 0, currentCombo = 0))
    }

    @Test
    fun calculatePoints_matchesComboMultiplierAndAllClearBonus() {
        // 3 lines at combo 11 -> 60 * (11 + 1) = 720 + placement cells (3)
        assertEquals(723, PuzzleEngine.calculatePoints(placedCount = 3, linesCleared = 3, combo = 11, isAllClear = false))
        // 1 line first clear -> 10 * 2 + 1 placement cell = 21
        assertEquals(21, PuzzleEngine.calculatePoints(placedCount = 1, linesCleared = 1, combo = 1, isAllClear = false))
        // All clear bonus adds 300
        assertEquals(321, PuzzleEngine.calculatePoints(placedCount = 1, linesCleared = 1, combo = 1, isAllClear = true))
    }

    @Test
    fun hasAnyValidMove_detectsGameOver() {
        val checkerboard = List(BOARD_SIZE) { r ->
            List(BOARD_SIZE) { c ->
                if ((r + c) % 2 == 0) BoardCell(colorId = 0) else null
            }
        }
        val h2 = TrayPiece(uid = 5L, shape = BlockShapes.findById("h2")!!, colorId = 1)
        val sq2 = TrayPiece(uid = 6L, shape = BlockShapes.findById("sq2")!!, colorId = 2)
        assertFalse(PuzzleEngine.hasAnyValidMove(checkerboard, listOf(h2, sq2, null)))

        val dot = TrayPiece(uid = 7L, shape = BlockShapes.findById("dot")!!, colorId = 3)
        assertTrue(PuzzleEngine.hasAnyValidMove(checkerboard, listOf(h2, dot, null)))
    }

    @Test
    fun generateTray_returnsThreeValidPieces() {
        val board = PuzzleEngine.emptyBoard()
        var uid = 0L
        val tray = BlockShapes.generateTray(
            board = board,
            nextUid = { ++uid },
            remainingTargets = mapOf(CollectibleType.CALICO to 2),
            random = Random(42),
        )
        assertEquals(3, tray.size)
        assertTrue(PuzzleEngine.hasAnyValidMove(board, tray))
    }

    @Test
    fun generateTray_guaranteesNeededCollectibleBadge() {
        val board = PuzzleEngine.emptyBoard()
        var uid = 0L
        val tray = BlockShapes.generateTray(
            board = board,
            nextUid = { ++uid },
            remainingTargets = mapOf(
                CollectibleType.CALICO to 1,
                CollectibleType.GINGER to 4,
            ),
            random = Random(7),
        )
        assertEquals(CollectibleType.GINGER, tray[0].collectible)
        assertNotNull(tray[0].collectibleCellIndex)
    }
}
