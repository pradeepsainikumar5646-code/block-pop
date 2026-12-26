package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.BOARD_SIZE
import com.example.game.BlockShapes
import com.example.game.BoardCell
import com.example.game.CollectibleType
import com.example.game.GameSettings
import com.example.game.PlayerStats
import com.example.game.TrayPiece
import com.example.ui.theme.GameSkin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.blockPopDataStore: DataStore<Preferences> by preferencesDataStore(name = "block_pop_prefs")

data class SavedClassicSession(
    val board: List<List<BoardCell?>>,
    val tray: List<TrayPiece?>,
    val score: Int,
    val combo: Int,
)

data class PersistedState(
    val acceptedTerms: Boolean = false,
    val bestScore: Int = 0,
    val bestCombo: Int = 0,
    val currentLevel: Int = 1,
    val skin: GameSkin = GameSkin.CLASSIC,
    val settings: GameSettings = GameSettings(),
    val classicSession: SavedClassicSession? = null,
    val stats: PlayerStats = PlayerStats(),
    val unlockedAchievements: Set<String> = emptySet(),
)

class GamePreferencesRepository(private val context: Context) {

    private object Keys {
        val ACCEPTED_TERMS = booleanPreferencesKey("accepted_terms")
        val BEST_SCORE = intPreferencesKey("best_score")
        val BEST_COMBO = intPreferencesKey("best_combo")
        val CURRENT_LEVEL = intPreferencesKey("current_level")
        val SKIN_KEY = stringPreferencesKey("skin_key")
        val SOUND_ENABLED = booleanPreferencesKey("sound_enabled")
        val BGM_ENABLED = booleanPreferencesKey("bgm_enabled")
        val VIBRATION_ENABLED = booleanPreferencesKey("vibration_enabled")
        val VIBRATION_INTENSITY = floatPreferencesKey("vibration_intensity")
        val CLASSIC_BOARD = stringPreferencesKey("classic_board")
        val CLASSIC_TRAY = stringPreferencesKey("classic_tray")
        val CLASSIC_SCORE = intPreferencesKey("classic_score")
        val CLASSIC_COMBO = intPreferencesKey("classic_combo")
        val TOTAL_LINES_CLEARED = intPreferencesKey("total_lines_cleared")
        val TOTAL_BLOCKS_PLACED = intPreferencesKey("total_blocks_placed")
        val MAX_LINES_SINGLE_MOVE = intPreferencesKey("max_lines_single_move")
        val ALL_CLEAR_COUNT = intPreferencesKey("all_clear_count")
        val UNLOCKED_ACHIEVEMENTS = stringPreferencesKey("unlocked_achievements")
    }

    val stateFlow: Flow<PersistedState> = context.blockPopDataStore.data.map { prefs ->
        val boardStr = prefs[Keys.CLASSIC_BOARD]
        val trayStr = prefs[Keys.CLASSIC_TRAY]
        val score = prefs[Keys.CLASSIC_SCORE] ?: 0
        val combo = prefs[Keys.CLASSIC_COMBO] ?: 0
        val session = if (!boardStr.isNullOrBlank() && !trayStr.isNullOrBlank()) {
            val board = decodeBoard(boardStr)
            val tray = decodeTray(trayStr)
            if (board != null && tray != null) SavedClassicSession(board, tray, score, combo) else null
        } else {
            null
        }

        PersistedState(
            acceptedTerms = prefs[Keys.ACCEPTED_TERMS] ?: false,
            bestScore = prefs[Keys.BEST_SCORE] ?: 0,
            bestCombo = prefs[Keys.BEST_COMBO] ?: 0,
            currentLevel = (prefs[Keys.CURRENT_LEVEL] ?: 1).coerceAtLeast(1),
            skin = GameSkin.fromKey(prefs[Keys.SKIN_KEY]),
            settings = GameSettings(
                soundEnabled = prefs[Keys.SOUND_ENABLED] ?: true,
                bgmEnabled = prefs[Keys.BGM_ENABLED] ?: false,
                vibrationEnabled = prefs[Keys.VIBRATION_ENABLED] ?: true,
                vibrationIntensity = (prefs[Keys.VIBRATION_INTENSITY] ?: 0.7f).coerceIn(0f, 1f),
            ),
            classicSession = session,
            stats = PlayerStats(
                bestScore = prefs[Keys.BEST_SCORE] ?: 0,
                bestCombo = prefs[Keys.BEST_COMBO] ?: 0,
                totalLinesCleared = prefs[Keys.TOTAL_LINES_CLEARED] ?: 0,
                totalBlocksPlaced = prefs[Keys.TOTAL_BLOCKS_PLACED] ?: 0,
                maxLinesSingleMove = prefs[Keys.MAX_LINES_SINGLE_MOVE] ?: 0,
                allClearCount = prefs[Keys.ALL_CLEAR_COUNT] ?: 0,
                highestLevel = (prefs[Keys.CURRENT_LEVEL] ?: 1).coerceAtLeast(1),
            ),
            unlockedAchievements = prefs[Keys.UNLOCKED_ACHIEVEMENTS]
                ?.split(',')
                ?.filter { it.isNotBlank() }
                ?.toSet()
                .orEmpty(),
        )
    }

    suspend fun acceptTerms() {
        context.blockPopDataStore.edit { it[Keys.ACCEPTED_TERMS] = true }
    }

    suspend fun updateSettings(settings: GameSettings) {
        context.blockPopDataStore.edit {
            it[Keys.SOUND_ENABLED] = settings.soundEnabled
            it[Keys.BGM_ENABLED] = settings.bgmEnabled
            it[Keys.VIBRATION_ENABLED] = settings.vibrationEnabled
            it[Keys.VIBRATION_INTENSITY] = settings.vibrationIntensity.coerceIn(0f, 1f)
        }
    }

    suspend fun updateSkin(skin: GameSkin) {
        context.blockPopDataStore.edit { it[Keys.SKIN_KEY] = skin.storageKey }
    }

    suspend fun updateBestStats(score: Int, combo: Int) {
        context.blockPopDataStore.edit { prefs ->
            val currentBest = prefs[Keys.BEST_SCORE] ?: 0
            if (score > currentBest) prefs[Keys.BEST_SCORE] = score
            val currentCombo = prefs[Keys.BEST_COMBO] ?: 0
            if (combo > currentCombo) prefs[Keys.BEST_COMBO] = combo
        }
    }

    suspend fun updateLevel(level: Int) {
        context.blockPopDataStore.edit { prefs ->
            val current = prefs[Keys.CURRENT_LEVEL] ?: 1
            prefs[Keys.CURRENT_LEVEL] = maxOf(current, level).coerceAtLeast(1)
        }
    }

    suspend fun saveStatsAndAchievements(stats: PlayerStats, unlockedIds: Set<String>) {
        context.blockPopDataStore.edit { prefs ->
            prefs[Keys.BEST_SCORE] = maxOf(prefs[Keys.BEST_SCORE] ?: 0, stats.bestScore)
            prefs[Keys.BEST_COMBO] = maxOf(prefs[Keys.BEST_COMBO] ?: 0, stats.bestCombo)
            prefs[Keys.TOTAL_LINES_CLEARED] = stats.totalLinesCleared
            prefs[Keys.TOTAL_BLOCKS_PLACED] = stats.totalBlocksPlaced
            prefs[Keys.MAX_LINES_SINGLE_MOVE] = stats.maxLinesSingleMove
            prefs[Keys.ALL_CLEAR_COUNT] = stats.allClearCount
            prefs[Keys.CURRENT_LEVEL] = maxOf(prefs[Keys.CURRENT_LEVEL] ?: 1, stats.highestLevel)
            prefs[Keys.UNLOCKED_ACHIEVEMENTS] = unlockedIds.joinToString(",")
        }
    }

    suspend fun saveClassicSession(
        board: List<List<BoardCell?>>,
        tray: List<TrayPiece?>,
        score: Int,
        combo: Int,
    ) {
        context.blockPopDataStore.edit {
            it[Keys.CLASSIC_BOARD] = encodeBoard(board)
            it[Keys.CLASSIC_TRAY] = encodeTray(tray)
            it[Keys.CLASSIC_SCORE] = score
            it[Keys.CLASSIC_COMBO] = combo
        }
    }

    suspend fun clearClassicSession() {
        context.blockPopDataStore.edit {
            it.remove(Keys.CLASSIC_BOARD)
            it.remove(Keys.CLASSIC_TRAY)
            it.remove(Keys.CLASSIC_SCORE)
            it.remove(Keys.CLASSIC_COMBO)
        }
    }

    private fun encodeBoard(board: List<List<BoardCell?>>): String = buildString {
        for (r in 0 until BOARD_SIZE) {
            for (c in 0 until BOARD_SIZE) {
                val cell = board[r][c]
                if (cell == null) {
                    append('.')
                } else {
                    append(cell.colorId)
                }
                if (c < BOARD_SIZE - 1) append(',')
            }
            if (r < BOARD_SIZE - 1) append(';')
        }
    }

    private fun decodeBoard(encoded: String): List<List<BoardCell?>>? {
        val rows = encoded.split(';')
        if (rows.size != BOARD_SIZE) return null
        return rows.map { rowStr ->
            val cols = rowStr.split(',')
            if (cols.size != BOARD_SIZE) return null
            cols.map { token ->
                if (token == ".") null else token.toIntOrNull()?.let { BoardCell(it.coerceIn(0, 7)) }
            }
        }
    }

    private fun encodeTray(tray: List<TrayPiece?>): String =
        tray.joinToString("|") { piece ->
            if (piece == null) {
                "_"
            } else {
                val colId = piece.collectible?.id ?: -1
                val colIdx = piece.collectibleCellIndex ?: -1
                "${piece.uid}:${piece.shape.id}:${piece.colorId}:$colIdx:$colId"
            }
        }

    private fun decodeTray(encoded: String): List<TrayPiece?>? {
        val tokens = encoded.split('|')
        if (tokens.size != 3) return null
        return tokens.map { token ->
            if (token == "_") {
                null
            } else {
                val parts = token.split(':')
                if (parts.size < 3) return null
                val uid = parts[0].toLongOrNull() ?: return null
                val shape = BlockShapes.findById(parts[1]) ?: return null
                val colorId = parts[2].toIntOrNull()?.coerceIn(0, 7) ?: 0
                val colIdx = parts.getOrNull(3)?.toIntOrNull()?.takeIf { it >= 0 }
                val colType = parts.getOrNull(4)?.toIntOrNull()?.let { CollectibleType.fromId(it) }
                TrayPiece(
                    uid = uid,
                    shape = shape,
                    colorId = colorId,
                    collectibleCellIndex = colIdx,
                    collectible = colType,
                )
            }
        }
    }
}
