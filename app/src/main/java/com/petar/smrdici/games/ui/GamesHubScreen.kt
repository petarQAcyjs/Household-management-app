package com.petar.smrdici.games.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.petar.smrdici.games.core.GameType
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesHubScreen(
    savedGameIds: Set<String>,
    onBack: () -> Unit,
    onGameClick: (GameType) -> Unit
) {
    var isContentVisible by remember { mutableStateOf(false) }
    var isInputEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isContentVisible = true
        delay(350L.milliseconds) // štiti od slučajnog 11./12. klika pri otvaranju
        isInputEnabled = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Igre") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Nazad"
                        )
                    }
                }
            )
        }
    ) { padding ->
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            contentPadding = PaddingValues(16.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            itemsIndexed(
                items = GameType.entries,
                key = { _, game -> game.id }
            ) { index, game ->
                val hasSaved = savedGameIds.contains(game.id)

                AnimatedVisibility(
                    visible = isContentVisible,
                    enter = fadeIn(
                        animationSpec = tween(
                            durationMillis = 300,
                            delayMillis = index * 55
                        )
                    ) + slideInVertically(
                        initialOffsetY = { it / 4 },
                        animationSpec = tween(
                            durationMillis = 350,
                            delayMillis = index * 55
                        )
                    )
                ) {
                    GameCard(
                        game = game,
                        hasSavedState = hasSaved,
                        enabled = isInputEnabled,
                        onClick = { onGameClick(game) }
                    )
                }
            }
        }
    }
}

@Composable
private fun GameCard(
    game: GameType,
    hasSavedState: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.1f),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(16.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = game.title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            if (hasSavedState) {
                Text(
                    text = "Nastavi",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.align(Alignment.End)
                )
            }
        }
    }
}