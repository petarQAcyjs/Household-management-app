package com.petar.smrdici.games.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.petar.smrdici.games.core.GameType
import kotlinx.coroutines.delay
import kotlin.time.Duration.Companion.milliseconds

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GamesHubScreen(
    savedGameIds: Set<String>,
    waitingForPartnerGameIds: Set<String> = emptySet(),
    onBack: () -> Unit,
    onGameClick: (GameType) -> Unit
) {
    var isContentVisible by remember { mutableStateOf(false) }
    var isInputEnabled by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        isContentVisible = true
        delay(350L.milliseconds)
        isInputEnabled = true
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Игре") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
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
                val isWaiting = waitingForPartnerGameIds.contains(game.id)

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
                        isWaitingForPartner = isWaiting,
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
    isWaitingForPartner: Boolean = false,
    enabled: Boolean,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(20.dp),
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(0.95f),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant,
            disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            if (isWaitingForPartner) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "Чека те!",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onTertiaryContainer,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            } else if (hasSavedState) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        text = "Настави",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.align(Alignment.Center),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GameIconBadge(
                    game = game,
                    modifier = Modifier.size(76.dp)
                )
                Text(
                    text = game.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun GameIconBadge(
    game: GameType,
    modifier: Modifier = Modifier
) {
    val (topColor, bottomColor) = when (game.id.lowercase()) {
        "sudoku" -> Color(0xFF4F72A3) to Color(0xFF354F78)
        "killer_sudoku", "killersudoku" -> Color(0xFF6B995C) to Color(0xFF486B3D)
        "mini_sudoku", "minisudoku" -> Color(0xFFA8648D) to Color(0xFF784363)
        "takuzu" -> Color(0xFF4D8E91) to Color(0xFF336366)
        "word_search", "wordsearch" -> Color(0xFF8368B3) to Color(0xFF5A4580)
        "block_escape", "blockescape" -> Color(0xFFB36B59) to Color(0xFF80483A)
        "couple_quiz", "couplequiz" -> Color(0xFFD96B84) to Color(0xFFA64259)
        else -> Color(0xFF607D8B) to Color(0xFF455A64)
    }

    val accent = Color(0xFFF6B749)
    val tileWhite = Color(0xFFF5F5F7)
    val tileMuted = Color.White.copy(alpha = 0.28f)

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(22.dp))
            .background(Brush.verticalGradient(listOf(topColor, bottomColor))),
        contentAlignment = Alignment.Center
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp)
        ) {
            val w = size.width
            val h = size.height
            val gap = w * 0.08f
            val r = CornerRadius(w * 0.12f, w * 0.12f)

            when (game.id.lowercase()) {
                "sudoku" -> {
                    val cell = (w - gap * 2) / 3f
                    for (row in 0..2) {
                        for (col in 0..2) {
                            val color = when {
                                row == 1 && col == 1 -> accent
                                (row + col) % 2 == 0 -> tileWhite
                                else -> tileMuted
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(col * (cell + gap), row * (cell + gap)),
                                size = Size(cell, cell),
                                cornerRadius = r
                            )
                        }
                    }
                }

                "killer_sudoku", "killersudoku" -> {
                    val cell = (w - gap * 2) / 3f
                    drawRoundRect(accent, Offset(0f, 0f), Size(cell * 2 + gap, cell), r)
                    drawRoundRect(tileWhite, Offset((cell + gap) * 2, 0f), Size(cell, cell * 2 + gap), r)
                    drawRoundRect(tileWhite, Offset(0f, cell + gap), Size(cell, cell * 2 + gap), r)
                    drawRoundRect(tileMuted, Offset(cell + gap, cell + gap), Size(cell, cell), r)
                    drawRoundRect(accent, Offset(cell + gap, (cell + gap) * 2), Size(cell * 2 + gap, cell), r)
                }

                "mini_sudoku", "minisudoku" -> {
                    val cell = (w - gap) / 2f
                    drawRoundRect(tileWhite, Offset(0f, 0f), Size(cell, cell), r)
                    drawRoundRect(accent, Offset(cell + gap, 0f), Size(cell, cell), r)
                    drawRoundRect(tileMuted, Offset(0f, cell + gap), Size(cell, cell), r)
                    drawRoundRect(tileWhite, Offset(cell + gap, cell + gap), Size(cell, cell), r)
                }

                "takuzu" -> {
                    val rad = w * 0.19f
                    val leftX = w * 0.27f
                    val rightX = w * 0.73f
                    val topY = h * 0.27f
                    val botY = h * 0.73f
                    drawCircle(accent, rad, Offset(leftX, topY))
                    drawCircle(tileWhite, rad, Offset(rightX, topY))
                    drawCircle(tileWhite, rad, Offset(leftX, botY))
                    drawCircle(accent, rad, Offset(rightX, botY))
                }

                "word_search", "wordsearch" -> {
                    val cell = (w - gap * 2) / 3f
                    for (row in 0..2) {
                        for (col in 0..2) {
                            drawRoundRect(
                                color = if (row == col) accent else tileMuted,
                                topLeft = Offset(col * (cell + gap), row * (cell + gap)),
                                size = Size(cell, cell),
                                cornerRadius = CornerRadius(cell * 0.3f, cell * 0.3f)
                            )
                        }
                    }
                    drawRoundRect(
                        color = tileWhite,
                        topLeft = Offset(0f, cell + gap),
                        size = Size(w, cell),
                        cornerRadius = CornerRadius(cell * 0.5f, cell * 0.5f)
                    )
                }

                "block_escape", "blockescape" -> {
                    val cell = (w - gap * 2) / 3f
                    drawRoundRect(tileWhite, Offset(0f, 0f), Size(cell * 2 + gap, cell), r)
                    drawRoundRect(tileWhite, Offset((cell + gap) * 2, 0f), Size(cell, cell * 2 + gap), r)
                    drawRoundRect(accent, Offset(0f, cell + gap), Size(cell * 1.6f, cell), r)
                    drawRoundRect(tileWhite, Offset(cell + gap, (cell + gap) * 2), Size(cell * 2 + gap, cell), r)
                }

                "couple_quiz", "couplequiz" -> {
                    val rad = w * 0.28f
                    val centerY = h * 0.5f
                    drawCircle(
                        color = tileWhite.copy(alpha = 0.9f),
                        radius = rad,
                        center = Offset(w * 0.36f, centerY)
                    )
                    drawCircle(
                        color = accent.copy(alpha = 0.85f),
                        radius = rad,
                        center = Offset(w * 0.64f, centerY)
                    )
                }

                else -> {
                    drawCircle(tileWhite, w * 0.32f, Offset(w / 2f, h / 2f))
                }
            }
        }
    }
}