package com.example.game

import androidx.compose.runtime.Immutable

@Immutable
data class PlayerStats(
    val bestScore: Int = 0,
    val bestCombo: Int = 0,
    val totalLinesCleared: Int = 0,
    val totalBlocksPlaced: Int = 0,
    val maxLinesSingleMove: Int = 0,
    val allClearCount: Int = 0,
    val highestLevel: Int = 1,
    val skinsUsed: Int = 1,
)

@Immutable
data class AchievementDef(
    val id: String,
    val title: String,
    val description: String,
    val rarity: String,
    val goal: Int,
    val progressOf: (PlayerStats) -> Int,
)

object AchievementsCatalog {
    val ALL: List<AchievementDef> = listOf(
        AchievementDef(
            id = "first_blast",
            title = "First Spark",
            description = "Clear your very first line",
            rarity = "Common",
            goal = 1,
            progressOf = { it.totalLinesCleared },
        ),
        AchievementDef(
            id = "double_blast",
            title = "Double Blast",
            description = "Clear 2 lines in a single move",
            rarity = "Common",
            goal = 2,
            progressOf = { it.maxLinesSingleMove },
        ),
        AchievementDef(
            id = "triple_threat",
            title = "Triple Threat",
            description = "Clear 3 or more lines at once",
            rarity = "Rare",
            goal = 3,
            progressOf = { it.maxLinesSingleMove },
        ),
        AchievementDef(
            id = "combo_starter",
            title = "Combo Fever",
            description = "Reach a 3x combo streak",
            rarity = "Common",
            goal = 3,
            progressOf = { it.bestCombo },
        ),
        AchievementDef(
            id = "combo_king",
            title = "Combo Master",
            description = "Reach a 6x combo streak",
            rarity = "Ultra Rare",
            goal = 6,
            progressOf = { it.bestCombo },
        ),
        AchievementDef(
            id = "score_250",
            title = "Rising Star",
            description = "Score 250 points in a game",
            rarity = "Common",
            goal = 250,
            progressOf = { it.bestScore },
        ),
        AchievementDef(
            id = "score_1000",
            title = "Score Master",
            description = "Score 1,000 points in a game",
            rarity = "Rare",
            goal = 1000,
            progressOf = { it.bestScore },
        ),
        AchievementDef(
            id = "score_3000",
            title = "Grand Champion",
            description = "Score 3,000 points in a game",
            rarity = "Ultra Rare",
            goal = 3000,
            progressOf = { it.bestScore },
        ),
        AchievementDef(
            id = "line_hunter",
            title = "Line Blaster",
            description = "Clear 25 total lines",
            rarity = "Rare",
            goal = 25,
            progressOf = { it.totalLinesCleared },
        ),
        AchievementDef(
            id = "block_builder",
            title = "Block Architect",
            description = "Place 50 puzzle pieces",
            rarity = "Common",
            goal = 50,
            progressOf = { it.totalBlocksPlaced },
        ),
        AchievementDef(
            id = "adventure_hero",
            title = "Adventure Master",
            description = "Unlock Level 3 in Levels mode",
            rarity = "Rare",
            goal = 3,
            progressOf = { it.highestLevel },
        ),
        AchievementDef(
            id = "all_clear",
            title = "Clean Sweep",
            description = "Wipe the entire 8x8 board clear",
            rarity = "Ultra Rare",
            goal = 1,
            progressOf = { it.allClearCount },
        ),
    )

    fun newlyUnlocked(stats: PlayerStats, alreadyUnlocked: Set<String>): List<AchievementDef> =
        ALL.filter { def -> def.id !in alreadyUnlocked && def.progressOf(stats) >= def.goal }
}
