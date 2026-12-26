package com.example.ui.theme

import androidx.compose.ui.graphics.Color

// Classic Royal Blue Block Pop Palette (inspired by the reference screenshots)
val RoyalTop = Color(0xFF3E60B8)
val RoyalMid = Color(0xFF2F4DA0)
val RoyalBottom = Color(0xFF233B7E)

val BoardFrameBorder = Color(0xFF5D7ED6)
val BoardBg = Color(0xFF151F42)
val BoardCellEmpty = Color(0xFF1B2852)
val BoardCellLine = Color(0xFF223163)

val ModalOuterBlue = Color(0xFF5C7FE0)
val ModalInnerBlue = Color(0xFF3A56AD)
val ModalWellBlue = Color(0xFF2D448F)
val ModalBorderLight = Color(0xFF7D9BF0)

val GlossGreenTop = Color(0xFF63EA1B)
val GlossGreenBottom = Color(0xFF32B205)
val GlossGreenShadow = Color(0xFF1E7B00)

val GlossSlateTop = Color(0xFF8C9BB8)
val GlossSlateBottom = Color(0xFF6B7B99)
val GlossSlateShadow = Color(0xFF47546E)

val GlossGoldTop = Color(0xFFFFE15A)
val GlossGoldBottom = Color(0xFFF3A700)
val GlossGoldShadow = Color(0xFFB57200)

val GlossRedTop = Color(0xFFFF5F6D)
val GlossRedBottom = Color(0xFFD92B3A)
val GlossRedShadow = Color(0xFF961522)

val CrownGold = Color(0xFFFFCA28)
val CrownGoldHighlight = Color(0xFFFFEC8B)
val CrownGoldShadow = Color(0xFFB27900)

val AccentCyanLink = Color(0xFF2EE8FF)
val AlertRed = Color(0xFFFF3B30)
val ComboYellow = Color(0xFFFFE44D)

// Glossy 3D Block Color Triples: (main, lightBevel, darkBevel)
data class BlockPaletteEntry(
    val id: Int,
    val base: Color,
    val light: Color,
    val highlight: Color,
    val dark: Color,
    val shadow: Color,
    val glow: Color,
)

val BlockPalettes = listOf(
    // 0: Gold Yellow (matches screenshot L-block)
    BlockPaletteEntry(
        id = 0,
        base = Color(0xFFF3BE30),
        light = Color(0xFFFFE173),
        highlight = Color(0xFFFFF4B8),
        dark = Color(0xFFC88E14),
        shadow = Color(0xFF9A6808),
        glow = Color(0xFFFFD84A),
    ),
    // 1: Vibrant Orange (matches screenshot 1x2 piece)
    BlockPaletteEntry(
        id = 1,
        base = Color(0xFFF17D28),
        light = Color(0xFFFFB266),
        highlight = Color(0xFFFFD8AD),
        dark = Color(0xFFC4520F),
        shadow = Color(0xFF923907),
        glow = Color(0xFFFF9640),
    ),
    // 2: Amethyst Purple (matches screenshot T-piece)
    BlockPaletteEntry(
        id = 2,
        base = Color(0xFF8F45CE),
        light = Color(0xFFBD7FF2),
        highlight = Color(0xFFE0BDFF),
        dark = Color(0xFF66249E),
        shadow = Color(0xFF491578),
        glow = Color(0xFFB86BFF),
    ),
    // 3: Sky Cyan
    BlockPaletteEntry(
        id = 3,
        base = Color(0xFF27B6E8),
        light = Color(0xFF7BE1FF),
        highlight = Color(0xFFC6F3FF),
        dark = Color(0xFF0E82B4),
        shadow = Color(0xFF085D85),
        glow = Color(0xFF4BD4FF),
    ),
    // 4: Ruby Coral Red
    BlockPaletteEntry(
        id = 4,
        base = Color(0xFFE63E4D),
        light = Color(0xFFFF838D),
        highlight = Color(0xFFFFC1C6),
        dark = Color(0xFFB21E2D),
        shadow = Color(0xFF82121E),
        glow = Color(0xFFFF5F6D),
    ),
    // 5: Emerald Green
    BlockPaletteEntry(
        id = 5,
        base = Color(0xFF39C14C),
        light = Color(0xFF86ED8B),
        highlight = Color(0xFFC8F9C9),
        dark = Color(0xFF1D8C2E),
        shadow = Color(0xFF12631F),
        glow = Color(0xFF62E673),
    ),
    // 6: Royal Cobalt Blue
    BlockPaletteEntry(
        id = 6,
        base = Color(0xFF3967E8),
        light = Color(0xFF7DA3FF),
        highlight = Color(0xFFBFD4FF),
        dark = Color(0xFF1E43B4),
        shadow = Color(0xFF132C82),
        glow = Color(0xFF6290FF),
    ),
    // 7: Bubblegum Pink
    BlockPaletteEntry(
        id = 7,
        base = Color(0xFFEC4E9A),
        light = Color(0xFFFF91C7),
        highlight = Color(0xFFFFCAE4),
        dark = Color(0xFFBB246E),
        shadow = Color(0xFF88154E),
        glow = Color(0xFFFF75B6),
    ),
)

enum class GameSkin(
    val storageKey: String,
    val bgTop: Color,
    val bgMid: Color,
    val bgBottom: Color,
    val boardBg: Color,
    val cellEmpty: Color,
    val cellLine: Color,
    val boardBorder: Color,
    val modalOuter: Color,
    val modalInner: Color,
    val modalWell: Color,
) {
    CLASSIC(
        storageKey = "classic",
        bgTop = RoyalTop,
        bgMid = RoyalMid,
        bgBottom = RoyalBottom,
        boardBg = BoardBg,
        cellEmpty = BoardCellEmpty,
        cellLine = BoardCellLine,
        boardBorder = BoardFrameBorder,
        modalOuter = ModalOuterBlue,
        modalInner = ModalInnerBlue,
        modalWell = ModalWellBlue,
    ),
    SUNSET(
        storageKey = "sunset",
        bgTop = Color(0xFF6A3A8E),
        bgMid = Color(0xFF8A386A),
        bgBottom = Color(0xFF47214C),
        boardBg = Color(0xFF281232),
        cellEmpty = Color(0xFF331942),
        cellLine = Color(0xFF452459),
        boardBorder = Color(0xFFD67AA8),
        modalOuter = Color(0xFFA8548B),
        modalInner = Color(0xFF6B2E66),
        modalWell = Color(0xFF4D1F4B),
    ),
    FOREST(
        storageKey = "forest",
        bgTop = Color(0xFF1F7A6E),
        bgMid = Color(0xFF175B58),
        bgBottom = Color(0xFF0E3C3C),
        boardBg = Color(0xFF0D2B2A),
        cellEmpty = Color(0xFF123937),
        cellLine = Color(0xFF1A4C49),
        boardBorder = Color(0xFF4ABEA8),
        modalOuter = Color(0xFF359E8E),
        modalInner = Color(0xFF1F6A62),
        modalWell = Color(0xFF154B46),
    );

    companion object {
        fun fromKey(key: String?): GameSkin =
            entries.firstOrNull { it.storageKey == key } ?: CLASSIC
    }
}
