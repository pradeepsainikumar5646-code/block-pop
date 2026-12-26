package com.example.game

import kotlin.random.Random

object BlockShapes {

    val ALL: List<BlockShape> = listOf(
        // Singles & Lines
        BlockShape("dot", listOf(GridPos(0, 0))),
        BlockShape("h2", listOf(GridPos(0, 0), GridPos(0, 1))),
        BlockShape("v2", listOf(GridPos(0, 0), GridPos(1, 0))),
        BlockShape("h3", listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2))),
        BlockShape("v3", listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0))),
        BlockShape("h4", listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(0, 3))),
        BlockShape("v4", listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0), GridPos(3, 0))),
        BlockShape("h5", listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(0, 3), GridPos(0, 4))),
        BlockShape("v5", listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0), GridPos(3, 0), GridPos(4, 0))),

        // Squares & Rectangles
        BlockShape("sq2", listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 0), GridPos(1, 1))),
        BlockShape(
            "sq3",
            listOf(
                GridPos(0, 0), GridPos(0, 1), GridPos(0, 2),
                GridPos(1, 0), GridPos(1, 1), GridPos(1, 2),
                GridPos(2, 0), GridPos(2, 1), GridPos(2, 2),
            ),
        ),
        BlockShape(
            "rect2x3",
            listOf(
                GridPos(0, 0), GridPos(0, 1), GridPos(0, 2),
                GridPos(1, 0), GridPos(1, 1), GridPos(1, 2),
            ),
        ),
        BlockShape(
            "rect3x2",
            listOf(
                GridPos(0, 0), GridPos(0, 1),
                GridPos(1, 0), GridPos(1, 1),
                GridPos(2, 0), GridPos(2, 1),
            ),
        ),

        // Small corners (2x2 L)
        BlockShape("c1", listOf(GridPos(0, 0), GridPos(1, 0), GridPos(1, 1))),
        BlockShape("c2", listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 0))),
        BlockShape("c3", listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 1))),
        BlockShape("c4", listOf(GridPos(0, 1), GridPos(1, 0), GridPos(1, 1))),

        // Big corners (3x3 L)
        BlockShape(
            "L_bl",
            listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0), GridPos(2, 1), GridPos(2, 2)),
        ),
        BlockShape(
            "L_br",
            listOf(GridPos(0, 2), GridPos(1, 2), GridPos(2, 0), GridPos(2, 1), GridPos(2, 2)),
        ),
        BlockShape(
            "L_tl",
            listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(1, 0), GridPos(2, 0)),
        ),
        BlockShape(
            "L_tr",
            listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(1, 2), GridPos(2, 2)),
        ),

        // Standard Tetris L / J
        BlockShape("j_right", listOf(GridPos(0, 2), GridPos(1, 0), GridPos(1, 1), GridPos(1, 2))),
        BlockShape("l_left", listOf(GridPos(0, 0), GridPos(1, 0), GridPos(1, 1), GridPos(1, 2))),
        BlockShape("l_tall", listOf(GridPos(0, 0), GridPos(1, 0), GridPos(2, 0), GridPos(2, 1))),
        BlockShape("j_tall", listOf(GridPos(0, 1), GridPos(1, 1), GridPos(2, 0), GridPos(2, 1))),

        // T shapes
        BlockShape("t_down", listOf(GridPos(0, 0), GridPos(0, 1), GridPos(0, 2), GridPos(1, 1))),
        BlockShape("t_up", listOf(GridPos(0, 1), GridPos(1, 0), GridPos(1, 1), GridPos(1, 2))),
        BlockShape("t_right", listOf(GridPos(0, 0), GridPos(1, 0), GridPos(1, 1), GridPos(2, 0))),
        BlockShape("t_left", listOf(GridPos(0, 1), GridPos(1, 0), GridPos(1, 1), GridPos(2, 1))),

        // S / Z shapes
        BlockShape("s_h", listOf(GridPos(0, 1), GridPos(0, 2), GridPos(1, 0), GridPos(1, 1))),
        BlockShape("z_h", listOf(GridPos(0, 0), GridPos(0, 1), GridPos(1, 1), GridPos(1, 2))),
        BlockShape("s_v", listOf(GridPos(0, 0), GridPos(1, 0), GridPos(1, 1), GridPos(2, 1))),
        BlockShape("z_v", listOf(GridPos(0, 1), GridPos(1, 0), GridPos(1, 1), GridPos(2, 0))),
    )

    private val byId = ALL.associateBy { it.id }

    fun findById(id: String): BlockShape? = byId[id]

    private val FRIENDLY_IDS = listOf(
        "h2", "v2", "h3", "v3", "sq2", "c1", "c2", "c3", "c4",
        "j_right", "l_left", "t_down", "t_up", "t_right", "t_left", "dot",
    )

    private val HEAVY_IDS = listOf("sq3", "h5", "v5", "L_bl", "L_br", "L_tl", "L_tr", "rect2x3", "rect3x2")

    fun generateTray(
        board: List<List<BoardCell?>>,
        nextUid: () -> Long,
        remainingTargets: Map<CollectibleType, Int>? = null,
        random: Random = Random.Default,
        colorCount: Int = 8,
    ): List<TrayPiece> {
        val occupied = board.sumOf { row -> row.count { it != null } }
        val occupancyRatio = occupied.toFloat() / (BOARD_SIZE * BOARD_SIZE)

        // Pick 3 pieces, ensuring at least one is guaranteed placeable if ANY shape fits
        val result = mutableListOf<TrayPiece>()
        val usedColors = mutableSetOf<Int>()

        repeat(3) { index ->
            val pool = when {
                occupancyRatio > 0.62f || index == 0 -> {
                    ALL.filter { it.id in FRIENDLY_IDS || it.offsets.size <= 4 }
                }
                random.nextFloat() < 0.24f -> {
                    ALL.filter { it.id in HEAVY_IDS }
                }
                else -> ALL
            }

            // Favor placeable shapes gently so the game feels fun and responsive
            val placeable = pool.filter { PuzzleEngine.canShapeFitAnywhere(board, it) }
            val chosen = if (placeable.isNotEmpty() && (index == 0 || random.nextFloat() < 0.78f)) {
                placeable.random(random)
            } else {
                val anyFit = ALL.filter { PuzzleEngine.canShapeFitAnywhere(board, it) }
                if (index == 0 && anyFit.isNotEmpty()) anyFit.random(random) else pool.random(random)
            }

            val availableColors = (0 until colorCount).filter { it !in usedColors }
            val colorId = (if (availableColors.isNotEmpty()) availableColors else (0 until colorCount).toList()).random(random)
            usedColors.add(colorId)

            // Guarantee a needed collectible badge on slot 1 (prioritizing highest remaining target),
            // plus a generous chance on other slots so collecting targets always feels brisk and fair.
            val openEntries = remainingTargets?.filterValues { it > 0 }?.entries?.sortedByDescending { it.value }.orEmpty()
            var collectible: CollectibleType? = null
            var collectibleIdx: Int? = null
            if (openEntries.isNotEmpty() && (index == 0 || random.nextFloat() < 0.65f)) {
                collectible = if (index == 0) openEntries.first().key else openEntries.random(random).key
                collectibleIdx = random.nextInt(chosen.offsets.size)
            }

            result.add(
                TrayPiece(
                    uid = nextUid(),
                    shape = chosen,
                    colorId = colorId,
                    collectibleCellIndex = collectibleIdx,
                    collectible = collectible,
                ),
            )
        }
        return result
    }
}
