package com.petar.smrdici.games.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SecretUnlockOverlay(
    imageResId: Int,
    onAnimationFinished: () -> Unit
) {
    val scale = remember { Animatable(0.4f) }
    val alpha = remember { Animatable(1f) }
    val glowAlpha = remember { Animatable(0f) }
    val glowColor = Color(0xFF3F8CFF) // ista plava kao TodayActivitiesCard

    LaunchedEffect(Unit) {
        launch {
            scale.animateTo(
                targetValue = 2.8f,
                animationSpec = tween(durationMillis = 1300, easing = FastOutSlowInEasing)
            )
        }
        launch {
            glowAlpha.animateTo(1f, tween(550))
            glowAlpha.animateTo(0f, tween(750))
        }
        launch {
            delay(650L.milliseconds)
            alpha.animateTo(0f, tween(650))
        }
        delay(1320L.milliseconds)
        onAnimationFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = glowAlpha.value * 0.45f))
            // Hvata sve zalutale klikove (11., 12. klik) da ne prođu dalje!
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            ),
        contentAlignment = Alignment.Center
    ) {
        // Svetleći sjaj iza slike
        Box(
            modifier = Modifier
                .size(220.dp)
                .graphicsLayer {
                    scaleX = scale.value * 1.4f
                    scaleY = scale.value * 1.4f
                    this.alpha = glowAlpha.value
                }
                .background(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            glowColor.copy(alpha = 0.9f),
                            glowColor.copy(alpha = 0.3f),
                            Color.Transparent
                        )
                    )
                )
        )

        Image(
            painter = painterResource(id = imageResId),
            contentDescription = null,
            modifier = Modifier
                .size(180.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                }
        )
    }
}