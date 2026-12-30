package com.hearingvault.app.ui.screens.splash

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.hearingvault.app.ui.theme.LightBlueAccent
import com.hearingvault.app.ui.theme.LightBlueSoft
import com.hearingvault.app.ui.theme.NavyMid
import com.hearingvault.app.ui.theme.NavyPrimary
import com.hearingvault.app.ui.theme.NavyRich
import com.hearingvault.app.ui.theme.PureWhite
import com.hearingvault.app.ui.theme.SkyBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Animated healthcare splash screen featuring pulsing acoustic waves,
 * the Hearing Vault logo badge, app title, and smooth entrance timing.
 */
@Composable
fun SplashScreen(onFinished: () -> Unit) {
    val logoScale = remember { Animatable(0.45f) }
    val logoAlpha = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val titleOffsetY = remember { Animatable(24f) }
    val subtitleAlpha = remember { Animatable(0f) }

    val infiniteTransition = rememberInfiniteTransition(label = "splash_waves")
    val wave1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_1",
    )
    val wave2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 700, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_2",
    )
    val wave3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, delayMillis = 1400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_3",
    )
    val pulseBar by infiniteTransition.animateFloat(
        initialValue = 0.35f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "pulse_bar",
    )

    LaunchedEffect(Unit) {
        launch {
            logoAlpha.animateTo(1f, animationSpec = tween(420, easing = FastOutSlowInEasing))
        }
        launch {
            logoScale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessLow,
                ),
            )
        }
        delay(280)
        launch {
            titleAlpha.animateTo(1f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }
        launch {
            titleOffsetY.animateTo(0f, animationSpec = tween(520, easing = FastOutSlowInEasing))
        }
        delay(220)
        launch {
            subtitleAlpha.animateTo(1f, animationSpec = tween(480, easing = FastOutSlowInEasing))
        }
        delay(1500)
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(NavyPrimary, NavyRich, NavyMid),
                )
            ),
    ) {
        // Subtle glowing corner accents
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = LightBlueAccent.copy(alpha = 0.10f),
                radius = size.minDimension * 0.62f,
                center = Offset(size.width * 0.88f, size.height * 0.12f),
            )
            drawCircle(
                color = SkyBlue.copy(alpha = 0.12f),
                radius = size.minDimension * 0.55f,
                center = Offset(size.width * 0.12f, size.height * 0.90f),
            )
        }

        // Centered brand emblem + animated acoustic waves
        Column(
            modifier = Modifier
                .align(Alignment.Center)
                .padding(horizontal = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier.size(220.dp),
                contentAlignment = Alignment.Center,
            ) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val baseR = 52.dp.toPx()
                    val maxExtra = 58.dp.toPx()
                    listOf(wave1, wave2, wave3).forEach { progress ->
                        val radius = baseR + progress * maxExtra
                        val alpha = (1f - progress) * 0.42f
                        drawCircle(
                            color = LightBlueAccent.copy(alpha = alpha),
                            radius = radius,
                            center = center,
                            style = Stroke(width = 2.dp.toPx()),
                        )
                    }
                }

                // Soft outer translucent halo
                Box(
                    modifier = Modifier
                        .size(120.dp)
                        .scale(logoScale.value)
                        .alpha(logoAlpha.value)
                        .background(LightBlueSoft.copy(alpha = 0.16f), CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    // Crisp white rounded healthcare emblem
                    Surface(
                        modifier = Modifier.size(92.dp),
                        shape = RoundedCornerShape(28.dp),
                        color = PureWhite,
                        shadowElevation = 14.dp,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = "Hearing Vault logo",
                                tint = NavyPrimary,
                                modifier = Modifier.size(50.dp),
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Text(
                text = "Hearing Vault",
                style = MaterialTheme.typography.displaySmall.copy(
                    fontSize = 34.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                ),
                color = PureWhite,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .alpha(titleAlpha.value)
                    .offset { IntOffset(0, titleOffsetY.value.roundToInt()) },
            )

            Spacer(modifier = Modifier.height(8.dp))

            Text(
                text = "Personal Hearing Health Vault",
                style = MaterialTheme.typography.bodyLarge.copy(
                    letterSpacing = 0.4.sp,
                ),
                color = LightBlueSoft.copy(alpha = 0.90f),
                textAlign = TextAlign.Center,
                modifier = Modifier.alpha(subtitleAlpha.value),
            )
        }

        // Bottom animated equalizer indicator
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 48.dp)
                .alpha(subtitleAlpha.value),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val multipliers = listOf(0.55f, 1.0f, 0.7f, 0.9f, 0.5f)
                multipliers.forEachIndexed { idx, base ->
                    val dynamic = if (idx % 2 == 0) pulseBar else (1.35f - pulseBar).coerceIn(0.35f, 1f)
                    val barHeight = (18f * base * dynamic).coerceAtLeast(6f)
                    Box(
                        modifier = Modifier
                            .size(width = 4.dp, height = barHeight.dp)
                            .background(LightBlueAccent, RoundedCornerShape(999.dp)),
                    )
                }
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "Secure • Private • Clinical Grade",
                style = MaterialTheme.typography.labelMedium.copy(letterSpacing = 0.8.sp),
                color = LightBlueSoft.copy(alpha = 0.72f),
            )
        }
    }
}
