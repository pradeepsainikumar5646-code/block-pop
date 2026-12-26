package com.example.ui.screens

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.components.GlossyArcadeButton
import com.example.ui.components.RoyalBackdrop
import com.example.ui.components.VoxelHeartEmoji
import com.example.ui.theme.AccentCyanLink
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GameSkin
import com.example.ui.theme.GlossGreenBottom
import com.example.ui.theme.GlossGreenShadow
import com.example.ui.theme.GlossGreenTop
import com.example.ui.theme.ModalBorderLight
import com.example.ui.theme.NunitoFontFamily

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
    skin: GameSkin,
    onAccept: () -> Unit,
    onOpenTerms: () -> Unit,
    onOpenPrivacy: () -> Unit,
) {
    var visible by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { visible = true }
    val cardScale by animateFloatAsState(
        targetValue = if (visible) 1f else 0.88f,
        animationSpec = spring(dampingRatio = 0.62f, stiffness = Spring.StiffnessMediumLow),
        label = "welcome_scale",
    )

    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_welcome_hero)
    } else {
        null
    }

    RoyalBackdrop(skin = skin) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 24.dp, vertical = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .graphicsLayer {
                        scaleX = cardScale
                        scaleY = cardScale
                    },
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Hero 3D glossy blocks art banner
                AsyncImage(
                    model = R.drawable.img_welcome_hero,
                    contentDescription = stringResource(R.string.cd_welcome_hero),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(24.dp))
                        .border(2.dp, Color.White.copy(alpha = 0.25f), RoundedCornerShape(24.dp)),
                )

                // Overlapping playful card + voxel winking kiss-heart badge
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .offset(y = (-28).dp),
                    contentAlignment = Alignment.TopCenter,
                ) {
                    // Main rounded royal-blue welcome card
                    Column(
                        modifier = Modifier
                            .padding(top = 48.dp)
                            .fillMaxWidth()
                            .shadow(16.dp, RoundedCornerShape(24.dp))
                            .clip(RoundedCornerShape(24.dp))
                            .background(
                                Brush.verticalGradient(
                                    listOf(skin.modalOuter, skin.modalInner),
                                ),
                            )
                            .border(2.dp, ModalBorderLight.copy(alpha = 0.7f), RoundedCornerShape(24.dp))
                            .padding(top = 60.dp, bottom = 26.dp, start = 22.dp, end = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        Text(
                            text = stringResource(R.string.welcome_title),
                            fontFamily = FredokaFontFamily,
                            fontWeight = FontWeight.Bold,
                            fontSize = 25.sp,
                            color = Color.White,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(10.dp))

                        FlowRow(
                            horizontalArrangement = Arrangement.Center,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = stringResource(R.string.welcome_subtitle_prefix),
                                fontFamily = NunitoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                            Text(
                                text = stringResource(R.string.welcome_terms_label),
                                fontFamily = NunitoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = AccentCyanLink,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable(onClick = onOpenTerms)
                                    .padding(horizontal = 2.dp),
                            )
                            Text(
                                text = stringResource(R.string.welcome_subtitle_middle),
                                fontFamily = NunitoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                            Text(
                                text = stringResource(R.string.welcome_privacy_label),
                                fontFamily = NunitoFontFamily,
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 15.sp,
                                color = AccentCyanLink,
                                textDecoration = TextDecoration.Underline,
                                modifier = Modifier
                                    .clickable(onClick = onOpenPrivacy)
                                    .padding(horizontal = 2.dp),
                            )
                            Text(
                                text = ".",
                                fontFamily = NunitoFontFamily,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 15.sp,
                                color = Color.White.copy(alpha = 0.92f),
                            )
                        }

                        Spacer(modifier = Modifier.height(24.dp))

                        GlossyArcadeButton(
                            onClick = onAccept,
                            topColor = GlossGreenTop,
                            bottomColor = GlossGreenBottom,
                            shadowColor = GlossGreenShadow,
                            testTag = "accept_terms_button",
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(58.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.welcome_accept_button),
                                fontFamily = FredokaFontFamily,
                                fontWeight = FontWeight.Bold,
                                fontSize = 21.sp,
                                color = Color.White,
                            )
                        }
                    }

                    // Voxel winking heart-kiss emoji overlapping the top edge
                    VoxelHeartEmoji(
                        modifier = Modifier.size(112.dp),
                    )
                }
            }
        }
    }
}
