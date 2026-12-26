package com.example.game

object AdventureLevels {

    private fun buildLevel(
        levelNumber: Int,
        targets: Map<CollectibleType, Int>,
        targetScore: Int,
        pattern: List<String>,
        badges: Map<Pair<Int, Int>, CollectibleType>,
        paletteOffset: Int,
    ): LevelConfig {
        val cells = mutableListOf<Triple<Int, Int, BoardCell>>()
        pattern.forEachIndexed { r, rowStr ->
            rowStr.forEachIndexed { c, ch ->
                if (ch != '.' && r in 0 until BOARD_SIZE && c in 0 until BOARD_SIZE) {
                    val colorId = ((ch.digitToIntOrNull() ?: 0) + paletteOffset) % 8
                    val badge = badges[r to c]
                    cells.add(Triple(r, c, BoardCell(colorId = colorId, collectible = badge)))
                }
            }
        }
        return LevelConfig(
            levelNumber = levelNumber,
            targets = targets,
            prefilled = cells,
            targetScore = targetScore,
        )
    }

    fun getLevel(number: Int): LevelConfig {
        val wrapped = ((number - 1).coerceAtLeast(0)) % 8
        return when (wrapped) {
            0 -> buildLevel(
                levelNumber = number,
                targets = mapOf(
                    CollectibleType.CALICO to 3,
                    CollectibleType.GINGER to 3,
                ),
                targetScore = 150,
                pattern = listOf(
                    "........",
                    ".00..11.",
                    ".0....1.",
                    "........",
                    "........",
                    "..3..3..",
                    ".333333.",
                    "........",
                ),
                badges = mapOf(
                    (1 to 1) to CollectibleType.CALICO,
                    (1 to 6) to CollectibleType.GINGER,
                    (6 to 3) to CollectibleType.CALICO,
                ),
                paletteOffset = 0,
            )

            1 -> buildLevel(
                levelNumber = number,
                targets = mapOf(
                    CollectibleType.CALICO to 3,
                    CollectibleType.GINGER to 3,
                    CollectibleType.SKY_TABBY to 2,
                ),
                targetScore = 250,
                pattern = listOf(
                    "4......4",
                    "44....44",
                    "..0000..",
                    "..0..0..",
                    "........",
                    "11....11",
                    "11.55.11",
                    "........",
                ),
                badges = mapOf(
                    (0 to 0) to CollectibleType.SKY_TABBY,
                    (0 to 7) to CollectibleType.CALICO,
                    (2 to 3) to CollectibleType.GINGER,
                    (6 to 3) to CollectibleType.SKY_TABBY,
                ),
                paletteOffset = 0,
            )

            2 -> buildLevel(
                levelNumber = number,
                targets = mapOf(
                    CollectibleType.CALICO to 4,
                    CollectibleType.GINGER to 4,
                    CollectibleType.SKY_TABBY to 3,
                ),
                targetScore = 380,
                pattern = listOf(
                    "........",
                    "2.2..2.2",
                    ".22..22.",
                    "........",
                    "00.44.00",
                    "00.44.00",
                    "........",
                    ".333333.",
                ),
                badges = mapOf(
                    (1 to 0) to CollectibleType.CALICO,
                    (1 to 7) to CollectibleType.GINGER,
                    (4 to 3) to CollectibleType.SKY_TABBY,
                    (4 to 4) to CollectibleType.CALICO,
                    (7 to 4) to CollectibleType.GINGER,
                ),
                paletteOffset = 1,
            )

            3 -> buildLevel(
                levelNumber = number,
                targets = mapOf(
                    CollectibleType.CALICO to 4,
                    CollectibleType.GINGER to 5,
                    CollectibleType.SKY_TABBY to 4,
                ),
                targetScore = 520,
                pattern = listOf(
                    "0......0",
                    "01.22.10",
                    ".12..21.",
                    "........",
                    "55....55",
                    ".5.44.5.",
                    "44444444".replace('4', '.'),
                    "111..111",
                ),
                badges = mapOf(
                    (0 to 0) to CollectibleType.SKY_TABBY,
                    (0 to 7) to CollectibleType.CALICO,
                    (1 to 3) to CollectibleType.GINGER,
                    (4 to 0) to CollectibleType.CALICO,
                    (4 to 7) to CollectibleType.SKY_TABBY,
                    (7 to 1) to CollectibleType.GINGER,
                ),
                paletteOffset = 0,
            )

            4 -> buildLevel(
                levelNumber = number,
                targets = mapOf(
                    CollectibleType.CALICO to 5,
                    CollectibleType.GINGER to 5,
                    CollectibleType.SKY_TABBY to 4,
                ),
                targetScore = 680,
                pattern = listOf(
                    "..0..0..",
                    ".00..00.",
                    "00.22.00",
                    "...22...",
                    "...33...",
                    "11.33.11",
                    ".11..11.",
                    "..1..1..",
                ),
                badges = mapOf(
                    (0 to 2) to CollectibleType.CALICO,
                    (0 to 5) to CollectibleType.GINGER,
                    (2 to 3) to CollectibleType.SKY_TABBY,
                    (5 to 4) to CollectibleType.CALICO,
                    (7 to 2) to CollectibleType.GINGER,
                    (7 to 5) to CollectibleType.SKY_TABBY,
                ),
                paletteOffset = 2,
            )

            5 -> buildLevel(
                levelNumber = number,
                targets = mapOf(
                    CollectibleType.CALICO to 5,
                    CollectibleType.GINGER to 6,
                    CollectibleType.SKY_TABBY to 5,
                ),
                targetScore = 850,
                pattern = listOf(
                    "44....44",
                    "4..00..4",
                    "..0000..",
                    "11....11",
                    "11.55.11",
                    "..5555..",
                    "2..33..2",
                    "22....22",
                ),
                badges = mapOf(
                    (0 to 0) to CollectibleType.SKY_TABBY,
                    (0 to 7) to CollectibleType.GINGER,
                    (2 to 2) to CollectibleType.CALICO,
                    (4 to 3) to CollectibleType.GINGER,
                    (5 to 5) to CollectibleType.SKY_TABBY,
                    (7 to 0) to CollectibleType.CALICO,
                ),
                paletteOffset = 0,
            )

            6 -> buildLevel(
                levelNumber = number,
                targets = mapOf(
                    CollectibleType.CALICO to 6,
                    CollectibleType.GINGER to 6,
                    CollectibleType.SKY_TABBY to 5,
                ),
                targetScore = 1050,
                pattern = listOf(
                    "000..000",
                    "0......0",
                    "..1111..",
                    "..1..1..",
                    "..3..3..",
                    "..3333..",
                    "4......4",
                    "444..444",
                ),
                badges = mapOf(
                    (0 to 1) to CollectibleType.CALICO,
                    (0 to 6) to CollectibleType.SKY_TABBY,
                    (2 to 3) to CollectibleType.GINGER,
                    (5 to 4) to CollectibleType.CALICO,
                    (7 to 1) to CollectibleType.GINGER,
                    (7 to 6) to CollectibleType.SKY_TABBY,
                ),
                paletteOffset = 3,
            )

            else -> buildLevel(
                levelNumber = number,
                targets = mapOf(
                    CollectibleType.CALICO to 6 + (number / 8),
                    CollectibleType.GINGER to 6 + (number / 8),
                    CollectibleType.SKY_TABBY to 6 + (number / 8),
                ),
                targetScore = 1200 + ((number - 8).coerceAtLeast(0) * 180),
                pattern = listOf(
                    "1.1..2.2",
                    ".110022.",
                    "11.00.22",
                    "...44...",
                    "...44...",
                    "33.55.77",
                    ".335577.",
                    "3.3..7.7",
                ),
                badges = mapOf(
                    (0 to 0) to CollectibleType.CALICO,
                    (0 to 7) to CollectibleType.GINGER,
                    (1 to 3) to CollectibleType.SKY_TABBY,
                    (3 to 4) to CollectibleType.CALICO,
                    (6 to 4) to CollectibleType.GINGER,
                    (7 to 0) to CollectibleType.SKY_TABBY,
                    (7 to 7) to CollectibleType.CALICO,
                ),
                paletteOffset = number % 8,
            )
        }
    }
}
