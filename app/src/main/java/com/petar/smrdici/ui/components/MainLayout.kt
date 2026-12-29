package com.petar.smrdici.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController

// 60.dp floating pill height (44.dp item + 8.dp top/bottom padding) + 12.dp bottom margin above system nav bars
val FloatingBottomNavBarHeight = 72.dp

val LocalBottomBarPadding = compositionLocalOf { 0.dp }

@Composable
fun MainLayout(
    navController: NavController? = null,
    content: @Composable () -> Unit
) {
    val navBarBottomInset = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val bottomBarPadding = if (navController != null) {
        FloatingBottomNavBarHeight + navBarBottomInset
    } else {
        navBarBottomInset
    }

    Box(modifier = Modifier.fillMaxSize()) {
        CompositionLocalProvider(LocalBottomBarPadding provides bottomBarPadding) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.statusBars)
                    .consumeWindowInsets(WindowInsets.navigationBars)
            ) {
                content()
            }
        }

        navController?.let {
            BottomNavBar(
                navController = it,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}
