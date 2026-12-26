package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ExitToApp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Checkroom
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.AchievementDef
import com.example.game.AchievementsCatalog
import com.example.game.GameMode
import com.example.game.GameSettings
import com.example.game.InfoDialogType
import com.example.game.PlayerStats
import com.example.ui.components.CrownGraphic
import com.example.ui.components.GlossyArcadeButton
import com.example.ui.theme.AlertRed
import com.example.ui.theme.CrownGold
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameSkin
import com.example.ui.theme.GlossGoldBottom
import com.example.ui.theme.GlossGoldShadow
import com.example.ui.theme.GlossGoldTop
import com.example.ui.theme.GlossGreenBottom
import com.example.ui.theme.GlossGreenShadow
import com.example.ui.theme.GlossGreenTop
import com.example.ui.theme.GlossRedBottom
import com.example.ui.theme.GlossRedShadow
import com.example.ui.theme.GlossRedTop
import com.example.ui.theme.GlossSlateBottom
import com.example.ui.theme.GlossSlateShadow
import com.example.ui.theme.GlossSlateTop
import com.example.ui.theme.ModalBorderLight
import com.example.ui.theme.NunitoFontFamily

@Composable
private fun DimBackdrop(
    onDismiss: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    var shown by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { shown = true }
    val scale by animateFloatAsState(
        targetValue = if (shown) 1f else 0.86f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = Spring.StiffnessMedium),
        label = "modal_scale",
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFF0A1436).copy(alpha = 0.72f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = { onDismiss?.invoke() },
            )
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 420.dp)
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {},
                ),
        ) {
            content()
        }
    }
}

@Composable
fun SettingsModal(
    skin: GameSkin,
    mode: GameMode,
    settings: GameSettings,
    onClose: () -> Unit,
    onToggleSound: () -> Unit,
    onToggleBgm: () -> Unit,
    onToggleVibration: () -> Unit,
    onChangeVibrationIntensity: (Float) -> Unit,
    onVibrationPreview: () -> Unit,
    onSwitchMode: (GameMode) -> Unit,
    onOpenAchievements: () -> Unit,
    onOpenHowToPlay: () -> Unit,
    onReplay: () -> Unit,
    onCycleSkin: () -> Unit,
    onRequestExit: () -> Unit,
) {
    val skinName = when (skin) {
        GameSkin.CLASSIC -> stringResource(R.string.skin_classic)
        GameSkin.SUNSET -> stringResource(R.string.skin_sunset)
        GameSkin.FOREST -> stringResource(R.string.skin_forest)
    }

    DimBackdrop(onDismiss = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(skin.modalOuter)
                .border(2.dp, ModalBorderLight.copy(alpha = 0.55f), RoundedCornerShape(26.dp))
                .padding(bottom = 18.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header bar with Settings title and X button
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.settings_title),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("close_settings_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_settings),
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            // Inner recessed body (matches Screenshot 1 layout!)
            Column(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(skin.modalInner)
                    .padding(horizontal = 14.dp, vertical = 18.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Top row: Sound, BGM, Vibration icons with mute slash
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.Top,
                ) {
                    ToggleIconColumn(
                        icon = Icons.Rounded.VolumeUp,
                        label = stringResource(R.string.settings_sound),
                        enabled = settings.soundEnabled,
                        testTag = "toggle_sound_button",
                        onClick = onToggleSound,
                        modifier = Modifier.weight(1f),
                    )
                    ToggleIconColumn(
                        icon = Icons.Rounded.MusicNote,
                        label = stringResource(R.string.settings_bgm),
                        enabled = settings.bgmEnabled,
                        testTag = "toggle_bgm_button",
                        onClick = onToggleBgm,
                        modifier = Modifier.weight(1f),
                    )
                    ToggleIconColumn(
                        icon = Icons.Rounded.Vibration,
                        label = stringResource(R.string.settings_vibration),
                        enabled = settings.vibrationEnabled,
                        showDotBadge = true,
                        testTag = "toggle_vibration_button",
                        onClick = onToggleVibration,
                        modifier = Modifier.weight(1f),
                    )
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Working Vibration intensity slider (- / slider / +)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(skin.modalWell.copy(alpha = 0.7f))
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(
                        onClick = {
                            val next = (settings.vibrationIntensity - 0.15f).coerceIn(0f, 1f)
                            onChangeVibrationIntensity(next)
                            onVibrationPreview()
                        },
                        modifier = Modifier.testTag("vibration_minus_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Remove,
                            contentDescription = stringResource(R.string.cd_decrease_vibration),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                    Slider(
                        value = if (settings.vibrationEnabled) settings.vibrationIntensity else 0f,
                        onValueChange = onChangeVibrationIntensity,
                        onValueChangeFinished = onVibrationPreview,
                        colors = SliderDefaults.colors(
                            thumbColor = Color.White,
                            activeTrackColor = GlossGreenTop,
                            inactiveTrackColor = Color.White.copy(alpha = 0.25f),
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("vibration_slider"),
                    )
                    IconButton(
                        onClick = {
                            val next = (settings.vibrationIntensity + 0.15f).coerceIn(0f, 1f)
                            onChangeVibrationIntensity(next)
                            onVibrationPreview()
                        },
                        modifier = Modifier.testTag("vibration_plus_button"),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Add,
                            contentDescription = stringResource(R.string.cd_increase_vibration),
                            tint = Color.White,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(Color.White.copy(alpha = 0.16f)),
                )
                Spacer(modifier = Modifier.height(16.dp))

                // Mode Switch button (Classic <-> Adventure Levels)
                val nextMode = if (mode == GameMode.CLASSIC) GameMode.ADVENTURE else GameMode.CLASSIC
                GlossyArcadeButton(
                    onClick = { onSwitchMode(nextMode) },
                    topColor = GlossGreenTop,
                    bottomColor = GlossGreenBottom,
                    shadowColor = GlossGreenShadow,
                    testTag = "settings_mode_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = if (mode == GameMode.CLASSIC) Icons.Rounded.SportsEsports else Icons.Rounded.Extension,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = if (mode == GameMode.CLASSIC) {
                            stringResource(R.string.settings_adventure_mode)
                        } else {
                            stringResource(R.string.settings_classic_mode)
                        },
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // How to Play button
                GlossyArcadeButton(
                    onClick = onOpenHowToPlay,
                    topColor = GlossGreenTop,
                    bottomColor = GlossGreenBottom,
                    shadowColor = GlossGreenShadow,
                    testTag = "settings_how_to_play_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.HelpOutline,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_how_to_play),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Achievements button
                GlossyArcadeButton(
                    onClick = onOpenAchievements,
                    topColor = GlossGoldTop,
                    bottomColor = GlossGoldBottom,
                    shadowColor = GlossGoldShadow,
                    testTag = "settings_achievements_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.EmojiEvents,
                        contentDescription = null,
                        tint = Color(0xFF472C00),
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_achievements_button),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color(0xFF472C00),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Replay button
                GlossyArcadeButton(
                    onClick = onReplay,
                    topColor = GlossGreenTop,
                    bottomColor = GlossGreenBottom,
                    shadowColor = GlossGreenShadow,
                    testTag = "settings_replay_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Refresh,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(27.dp),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Text(
                        text = stringResource(R.string.settings_replay),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Skin Switcher button (cycles Classic Blue / Sunset Arcade / Emerald Forest)
                GlossyArcadeButton(
                    onClick = onCycleSkin,
                    topColor = GlossSlateTop,
                    bottomColor = GlossSlateBottom,
                    shadowColor = GlossSlateShadow,
                    testTag = "settings_skin_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Checkroom,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.settings_skin_prefix) + skinName,
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = Color.White,
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))

                // Exit Game button
                GlossyArcadeButton(
                    onClick = onRequestExit,
                    topColor = GlossRedTop,
                    bottomColor = GlossRedBottom,
                    shadowColor = GlossRedShadow,
                    testTag = "settings_exit_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(54.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = stringResource(R.string.settings_exit_button),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
private fun ToggleIconColumn(
    icon: ImageVector,
    label: String,
    enabled: Boolean,
    testTag: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showDotBadge: Boolean = false,
) {
    Column(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(48.dp),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = Color.White.copy(alpha = if (enabled) 1f else 0.72f),
                modifier = Modifier.size(38.dp),
            )
            if (!enabled) {
                Canvas(modifier = Modifier.size(40.dp)) {
                    drawLine(
                        color = AlertRed,
                        start = Offset(size.width * 0.85f, size.height * 0.12f),
                        end = Offset(size.width * 0.15f, size.height * 0.88f),
                        strokeWidth = 10f,
                        cap = StrokeCap.Round,
                    )
                }
            } else if (showDotBadge) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = (-2).dp, y = 2.dp)
                        .size(11.dp)
                        .clip(CircleShape)
                        .background(GlossGreenTop)
                        .border(1.5.dp, Color.White, CircleShape),
                )
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = label,
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.ExtraBold,
            fontSize = 14.sp,
            color = Color.White,
        )
    }
}

@Composable
fun GameOverModal(
    skin: GameSkin,
    score: Int,
    bestScore: Int,
    bestCombo: Int,
    isNewBest: Boolean,
    isAdventure: Boolean,
    canWatchAdToContinue: Boolean = false,
    onWatchAdContinue: () -> Unit = {},
    onRetry: () -> Unit,
    onRequestExit: () -> Unit,
) {
    DimBackdrop {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(skin.modalOuter, skin.modalInner)))
                .border(2.dp, ModalBorderLight.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            if (isNewBest) {
                CrownGraphic(modifier = Modifier.size(64.dp))
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(GlossGoldTop, GlossGoldBottom)))
                        .padding(horizontal = 16.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(R.string.new_best_badge),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp,
                        color = Color(0xFF472C00),
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
            }

            Text(
                text = stringResource(R.string.game_over_title),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 30.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )

            Spacer(modifier = Modifier.height(18.dp))

            // Score stat well
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(18.dp))
                    .background(skin.modalWell)
                    .padding(vertical = 18.dp, horizontal = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.final_score_label),
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color.White.copy(alpha = 0.8f),
                )
                Text(
                    text = score.toString(),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 48.sp,
                    color = CrownGold,
                )
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                ) {
                    StatMini(label = stringResource(R.string.best_score_label), value = bestScore.toString())
                    StatMini(label = stringResource(R.string.best_combo_label), value = "${bestCombo}x")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            if (canWatchAdToContinue) {
                GlossyArcadeButton(
                    onClick = onWatchAdContinue,
                    topColor = GlossGoldTop,
                    bottomColor = GlossGoldBottom,
                    shadowColor = GlossGoldShadow,
                    testTag = "watch_ad_continue_button",
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(58.dp),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PlayCircleFilled,
                        contentDescription = null,
                        tint = Color(0xFF3E2600),
                        modifier = Modifier.size(26.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.watch_ad_continue_button),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 19.sp,
                        color = Color(0xFF3E2600),
                    )
                }

                Spacer(modifier = Modifier.height(12.dp))
            }

            GlossyArcadeButton(
                onClick = onRetry,
                topColor = GlossGreenTop,
                bottomColor = GlossGreenBottom,
                shadowColor = GlossGreenShadow,
                testTag = "play_again_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
                Spacer(modifier = Modifier.width(10.dp))
                Text(
                    text = if (isAdventure) {
                        stringResource(R.string.retry_level_button)
                    } else {
                        stringResource(R.string.play_again_button)
                    },
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 21.sp,
                    color = Color.White,
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            GlossyArcadeButton(
                onClick = onRequestExit,
                topColor = GlossRedTop,
                bottomColor = GlossRedBottom,
                shadowColor = GlossRedShadow,
                testTag = "gameover_exit_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.settings_exit_button),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
private fun StatMini(label: String, value: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = label,
            fontFamily = NunitoFontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 13.sp,
            color = Color.White.copy(alpha = 0.72f),
        )
        Text(
            text = value,
            fontFamily = FredokaFontFamily,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            color = Color.White,
        )
    }
}

@Composable
fun LevelClearModal(
    skin: GameSkin,
    levelNumber: Int,
    score: Int,
    onNextLevel: () -> Unit,
) {
    DimBackdrop {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(skin.modalOuter, skin.modalInner)))
                .border(2.dp, ModalBorderLight.copy(alpha = 0.75f), RoundedCornerShape(26.dp))
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.Bottom,
            ) {
                Icon(Icons.Rounded.Star, contentDescription = null, tint = CrownGold, modifier = Modifier.size(40.dp))
                Icon(Icons.Rounded.Star, contentDescription = null, tint = CrownGold, modifier = Modifier.size(56.dp))
                Icon(Icons.Rounded.Star, contentDescription = null, tint = CrownGold, modifier = Modifier.size(40.dp))
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = "Level $levelNumber",
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 18.sp,
                color = CrownGold,
            )
            Text(
                text = stringResource(R.string.level_clear_title),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 32.sp,
                color = Color.White,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(GlossGreenTop, GlossGreenBottom)))
                    .padding(horizontal = 14.dp, vertical = 4.dp),
            ) {
                Text(
                    text = stringResource(R.string.level_unlocked_next_format, levelNumber + 1),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = Color.White,
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(skin.modalWell)
                    .padding(vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = stringResource(R.string.final_score_label),
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color.White.copy(alpha = 0.78f),
                )
                Text(
                    text = score.toString(),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 42.sp,
                    color = Color.White,
                )
            }
            Spacer(modifier = Modifier.height(22.dp))
            GlossyArcadeButton(
                onClick = onNextLevel,
                topColor = GlossGoldTop,
                bottomColor = GlossGoldBottom,
                shadowColor = GlossGoldShadow,
                testTag = "next_level_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(58.dp),
            ) {
                Text(
                    text = stringResource(R.string.next_level_button),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 22.sp,
                    color = Color(0xFF3E2600),
                )
            }
        }
    }
}

@Composable
fun InfoModal(
    skin: GameSkin,
    type: InfoDialogType,
    onDismiss: () -> Unit,
) {
    val (titleRes, bodyRes) = when (type) {
        InfoDialogType.HOW_TO_PLAY -> R.string.how_to_play_title to R.string.how_to_play_body
        InfoDialogType.TERMS -> R.string.terms_title to R.string.terms_body
        InfoDialogType.PRIVACY -> R.string.privacy_title to R.string.privacy_body
    }

    DimBackdrop(onDismiss = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(20.dp, RoundedCornerShape(24.dp))
                .clip(RoundedCornerShape(24.dp))
                .background(Brush.verticalGradient(listOf(skin.modalOuter, skin.modalInner)))
                .border(2.dp, ModalBorderLight.copy(alpha = 0.65f), RoundedCornerShape(24.dp))
                .padding(horizontal = 22.dp, vertical = 22.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = stringResource(titleRes),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 25.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(14.dp))
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(16.dp))
                    .background(skin.modalWell)
                    .padding(16.dp),
            ) {
                Text(
                    text = stringResource(bodyRes),
                    fontFamily = NunitoFontFamily,
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 15.sp,
                    lineHeight = 22.sp,
                    color = Color.White.copy(alpha = 0.94f),
                )
            }
            Spacer(modifier = Modifier.height(18.dp))
            GlossyArcadeButton(
                onClick = onDismiss,
                topColor = GlossGreenTop,
                bottomColor = GlossGreenBottom,
                shadowColor = GlossGreenShadow,
                testTag = "info_dialog_ok_button",
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
            ) {
                Text(
                    text = stringResource(R.string.dialog_ok_button),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 19.sp,
                    color = Color.White,
                )
            }
        }
    }
}

@Composable
fun ExitConfirmModal(
    skin: GameSkin,
    onConfirmExit: () -> Unit,
    onCancel: () -> Unit,
) {
    DimBackdrop(onDismiss = onCancel) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(Brush.verticalGradient(listOf(skin.modalOuter, skin.modalInner)))
                .border(2.dp, ModalBorderLight.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                .padding(horizontal = 24.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ExitToApp,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(44.dp),
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.exit_dialog_title),
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 28.sp,
                color = Color.White,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.exit_dialog_body),
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.SemiBold,
                fontSize = 15.sp,
                color = Color.White.copy(alpha = 0.88f),
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                GlossyArcadeButton(
                    onClick = onCancel,
                    topColor = GlossGreenTop,
                    bottomColor = GlossGreenBottom,
                    shadowColor = GlossGreenShadow,
                    testTag = "exit_cancel_button",
                    modifier = Modifier
                        .weight(1f)
                        .height(54.dp),
                ) {
                    Text(
                        text = stringResource(R.string.exit_cancel_button),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = Color.White,
                    )
                }
                GlossyArcadeButton(
                    onClick = onConfirmExit,
                    topColor = GlossRedTop,
                    bottomColor = GlossRedBottom,
                    shadowColor = GlossRedShadow,
                    testTag = "exit_confirm_button",
                    modifier = Modifier
                        .weight(0.8f)
                        .height(54.dp),
                ) {
                    Text(
                        text = stringResource(R.string.exit_confirm_button),
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 17.sp,
                        color = Color.White,
                    )
                }
            }
        }
    }
}

@Composable
fun LevelsMapModal(
    skin: GameSkin,
    highestUnlockedLevel: Int,
    currentLevel: Int,
    onSelectLevel: (Int) -> Unit,
    onClose: () -> Unit,
) {
    // Always display at least 20 levels and expand dynamically as player climbs (Unlimited!)
    val totalShown = maxOf(20, ((highestUnlockedLevel + 11) / 4) * 4)
    val levelsList = remember(totalShown) { (1..totalShown).toList() }

    DimBackdrop(onDismiss = onClose) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(skin.modalOuter)
                .border(2.dp, ModalBorderLight.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.levels_map_title),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 27.sp,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("close_levels_map_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_settings),
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            // Progress subtitle (keeps levels expanding dynamically without showing "unlimited")
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(Brush.horizontalGradient(listOf(GlossGoldTop, GlossGoldBottom)))
                    .padding(horizontal = 16.dp, vertical = 5.dp)
                    .testTag("levels_unlocked_badge"),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(R.string.levels_unlocked_format, highestUnlockedLevel),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    color = Color(0xFF472C00),
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Scrollable grid of glossy candy level buttons
            LazyVerticalGrid(
                columns = GridCells.Fixed(4),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(340.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(skin.modalInner)
                    .padding(14.dp),
            ) {
                items(levelsList, key = { it }) { lvl ->
                    val isCompleted = lvl < highestUnlockedLevel
                    val isUnlocked = lvl <= highestUnlockedLevel
                    val isCurrent = lvl == currentLevel && isUnlocked

                    val (top, bottom, shadow) = when {
                        isCurrent -> Triple(GlossGoldTop, GlossGoldBottom, GlossGoldShadow)
                        isCompleted -> Triple(GlossGreenTop, GlossGreenBottom, GlossGreenShadow)
                        else -> Triple(GlossSlateTop.copy(alpha = 0.7f), GlossSlateBottom.copy(alpha = 0.7f), GlossSlateShadow.copy(alpha = 0.7f))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(62.dp)
                            .testTag("level_tile_$lvl"),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Cushion bottom lip
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(top = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(shadow),
                        )
                        // Candy face
                        Column(
                            modifier = Modifier
                                .matchParentSize()
                                .padding(bottom = 4.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.verticalGradient(listOf(top, bottom)))
                                .then(
                                    if (isCurrent) {
                                        Modifier.border(2.dp, Color.White, RoundedCornerShape(14.dp))
                                    } else {
                                        Modifier
                                    },
                                )
                                .clickable(enabled = isUnlocked) { onSelectLevel(lvl) },
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            if (isUnlocked) {
                                Text(
                                    text = lvl.toString(),
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 20.sp,
                                    color = if (isCurrent) Color(0xFF472C00) else Color.White,
                                )
                                if (isCompleted) {
                                    Icon(
                                        imageVector = Icons.Rounded.CheckCircle,
                                        contentDescription = "Completed",
                                        tint = Color.White.copy(alpha = 0.92f),
                                        modifier = Modifier.size(14.dp),
                                    )
                                } else if (isCurrent) {
                                    Icon(
                                        imageVector = Icons.Rounded.Star,
                                        contentDescription = "Current",
                                        tint = Color(0xFF472C00),
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            } else {
                                Icon(
                                    imageVector = Icons.Rounded.Lock,
                                    contentDescription = "Locked",
                                    tint = Color.White.copy(alpha = 0.6f),
                                    modifier = Modifier.size(20.dp),
                                )
                                Text(
                                    text = lvl.toString(),
                                    fontFamily = NunitoFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    color = Color.White.copy(alpha = 0.65f),
                                )
                            }
                        }
                    }
                }

                item(span = { GridItemSpan(4) }) {
                    Text(
                        text = stringResource(R.string.levels_more_coming),
                        fontFamily = NunitoFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.78f),
                        textAlign = TextAlign.Center,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp, bottom = 4.dp),
                    )
                }
            }
        }
    }
}

@Composable
fun AchievementsModal(
    skin: GameSkin,
    stats: PlayerStats,
    unlockedIds: Set<String>,
    onClose: () -> Unit,
) {
    val totalCount = AchievementsCatalog.ALL.size
    val unlockedCount = AchievementsCatalog.ALL.count { it.id in unlockedIds }
    val completionFraction = if (totalCount > 0) unlockedCount.toFloat() / totalCount else 0f

    DimBackdrop(onDismiss = onClose) {
        Column(
            modifier = Modifier
                .widthIn(max = 390.dp)
                .fillMaxWidth()
                .shadow(22.dp, RoundedCornerShape(26.dp))
                .clip(RoundedCornerShape(26.dp))
                .background(skin.modalOuter)
                .border(2.dp, ModalBorderLight.copy(alpha = 0.65f), RoundedCornerShape(26.dp))
                .padding(bottom = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            // Header
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
            ) {
                Text(
                    text = stringResource(R.string.achievements_title),
                    fontFamily = FredokaFontFamily,
                    fontWeight = FontWeight.Bold,
                    fontSize = 26.sp,
                    color = Color.White,
                    modifier = Modifier.align(Alignment.Center),
                )
                IconButton(
                    onClick = onClose,
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .testTag("close_achievements_button"),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.cd_close_settings),
                        tint = Color.White.copy(alpha = 0.85f),
                        modifier = Modifier.size(30.dp),
                    )
                }
            }

            // Progress summary badge + bar
            Row(
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Brush.horizontalGradient(listOf(GlossGoldTop, GlossGoldBottom)))
                        .padding(horizontal = 12.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = "$unlockedCount / $totalCount Unlocked",
                        fontFamily = FredokaFontFamily,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = Color(0xFF472C00),
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(10.dp)
                        .clip(RoundedCornerShape(50))
                        .background(skin.modalInner),
                ) {
                    if (completionFraction > 0f) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(completionFraction.coerceIn(0.04f, 1f))
                                .height(10.dp)
                                .clip(RoundedCornerShape(50))
                                .background(
                                    Brush.horizontalGradient(listOf(GlossGoldTop, GlossGoldBottom)),
                                ),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Scrollable achievements list
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .height(390.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(skin.modalInner)
                    .padding(12.dp),
            ) {
                items(AchievementsCatalog.ALL, key = { it.id }) { def ->
                    val unlocked = def.id in unlockedIds
                    val progress = def.progressOf(stats).coerceIn(0, def.goal)
                    val fraction = (progress.toFloat() / def.goal.coerceAtLeast(1)).coerceIn(0f, 1f)
                    val (rarityBg, rarityText) = when (def.rarity) {
                        "Ultra Rare" -> Color(0xFFFFD54F).copy(alpha = 0.24f) to Color(0xFFFFE082)
                        "Rare" -> Color(0xFF4FC3F7).copy(alpha = 0.22f) to Color(0xFF81D4FA)
                        else -> Color.White.copy(alpha = 0.14f) to Color.White.copy(alpha = 0.85f)
                    }

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                if (unlocked) {
                                    Color(0xFF28416E)
                                } else {
                                    Color.White.copy(alpha = 0.07f)
                                },
                            )
                            .border(
                                width = if (unlocked) 1.6.dp else 1.dp,
                                color = if (unlocked) CrownGold.copy(alpha = 0.88f) else Color.White.copy(alpha = 0.14f),
                                shape = RoundedCornerShape(16.dp),
                            )
                            .padding(12.dp)
                            .testTag("achievement_card_${def.id}"),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        // Circular trophy / lock badge
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (unlocked) {
                                        Brush.verticalGradient(listOf(GlossGoldTop, GlossGoldBottom))
                                    } else {
                                        Brush.verticalGradient(
                                            listOf(
                                                GlossSlateTop.copy(alpha = 0.65f),
                                                GlossSlateBottom.copy(alpha = 0.65f),
                                            ),
                                        )
                                    },
                                )
                                .border(
                                    width = 1.5.dp,
                                    color = if (unlocked) Color.White.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.2f),
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = if (unlocked) Icons.Rounded.EmojiEvents else Icons.Rounded.Lock,
                                contentDescription = if (unlocked) def.title else "${def.title} locked",
                                tint = if (unlocked) Color(0xFF472C00) else Color.White.copy(alpha = 0.75f),
                                modifier = Modifier.size(26.dp),
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = def.title,
                                    fontFamily = FredokaFontFamily,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = if (unlocked) Color.White else Color.White.copy(alpha = 0.9f),
                                    modifier = Modifier.weight(1f, fill = false),
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(50))
                                        .background(rarityBg)
                                        .padding(horizontal = 7.dp, vertical = 2.dp),
                                ) {
                                    Text(
                                        text = def.rarity,
                                        fontFamily = NunitoFontFamily,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 9.sp,
                                        color = rarityText,
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(2.dp))

                            Text(
                                text = def.description,
                                fontFamily = NunitoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color.White.copy(alpha = 0.75f),
                            )

                            Spacer(modifier = Modifier.height(6.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(50))
                                        .background(Color.Black.copy(alpha = 0.28f)),
                                ) {
                                    if (fraction > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(fraction.coerceIn(0.06f, 1f))
                                                .height(7.dp)
                                                .clip(RoundedCornerShape(50))
                                                .background(
                                                    if (unlocked) {
                                                        Brush.horizontalGradient(listOf(GlossGreenTop, GlossGreenBottom))
                                                    } else {
                                                        Brush.horizontalGradient(listOf(GlossGoldTop, GlossGoldBottom))
                                                    },
                                                ),
                                        )
                                    }
                                }
                                Text(
                                    text = "$progress/${def.goal}",
                                    fontFamily = NunitoFontFamily,
                                    fontWeight = FontWeight.ExtraBold,
                                    fontSize = 11.sp,
                                    color = if (unlocked) Color(0xFFB9F6CA) else Color.White.copy(alpha = 0.8f),
                                )
                            }
                        }

                        if (unlocked) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = "Unlocked",
                                tint = GlossGreenTop,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AchievementUnlockedToast(
    achievement: AchievementDef,
    skin: GameSkin,
    modifier: Modifier = Modifier,
) {
    var visible by remember(achievement.id) { mutableStateOf(false) }
    LaunchedEffect(achievement.id) { visible = true }

    val scale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.72f,
        animationSpec = spring(dampingRatio = 0.58f, stiffness = Spring.StiffnessMedium),
        label = "toast_scale",
    )
    val alpha by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "toast_alpha",
    )

    Row(
        modifier = modifier
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
                this.alpha = alpha
            }
            .shadow(16.dp, RoundedCornerShape(50))
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    listOf(skin.modalInner.copy(alpha = 0.96f), skin.modalOuter.copy(alpha = 0.96f)),
                ),
            )
            .border(2.dp, CrownGold, RoundedCornerShape(50))
            .padding(start = 8.dp, end = 18.dp, top = 7.dp, bottom = 7.dp)
            .testTag("achievement_unlocked_toast"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .size(38.dp)
                .clip(CircleShape)
                .background(Brush.verticalGradient(listOf(GlossGoldTop, GlossGoldBottom)))
                .border(1.5.dp, Color.White.copy(alpha = 0.8f), CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = achievement.title,
                tint = Color(0xFF472C00),
                modifier = Modifier.size(22.dp),
            )
        }

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Text(
                text = stringResource(R.string.achievement_unlocked_label),
                fontFamily = NunitoFontFamily,
                fontWeight = FontWeight.ExtraBold,
                fontSize = 10.sp,
                color = CrownGold,
            )
            Text(
                text = achievement.title,
                fontFamily = FredokaFontFamily,
                fontWeight = FontWeight.Bold,
                fontSize = 15.sp,
                color = Color.White,
            )
        }
    }
}



