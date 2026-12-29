package com.petar.smrdici.utils

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalConfiguration

data class WindowInfo(
    val isSmallWidth: Boolean,   // Ekrani širine < 400dp (S22)
    val isSmallHeight: Boolean,  // Ekrani visine < 700dp
    val screenWidthDp: Int,
    val screenHeightDp: Int
)

@Composable
fun rememberWindowInfo(): WindowInfo {
    val configuration = LocalConfiguration.current
    return WindowInfo(
        isSmallWidth = configuration.screenWidthDp < 400,
        isSmallHeight = configuration.screenHeightDp < 700,
        screenWidthDp = configuration.screenWidthDp,
        screenHeightDp = configuration.screenHeightDp
    )
}