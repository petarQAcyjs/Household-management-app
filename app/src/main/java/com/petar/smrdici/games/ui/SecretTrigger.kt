package com.petar.smrdici.games.ui

import android.os.SystemClock
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback

fun Modifier.secretGamesTrigger(
    requiredClicks: Int = 5,
    timeoutMs: Long = 1500L,
    onUnlock: () -> Unit
): Modifier = composed {
    val haptic = LocalHapticFeedback.current
    var clickCount by remember { mutableIntStateOf(0) }
    var lastClickTime by remember { mutableLongStateOf(0L) }

    this.clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null // Bez vizuelnog ripple efekta da ostane potpuno skriveno
    ) {
        val now = SystemClock.elapsedRealtime()
        if (now - lastClickTime > timeoutMs) {
            clickCount = 1
        } else {
            clickCount++
        }
        lastClickTime = now

        haptic.performHapticFeedback(HapticFeedbackType.LongPress)

        if (clickCount >= requiredClicks) {
            clickCount = 0
            lastClickTime = 0L
            onUnlock()
        }
    }
}