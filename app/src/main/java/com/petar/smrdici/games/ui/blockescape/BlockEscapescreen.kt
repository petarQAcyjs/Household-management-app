package com.petar.smrdici.games.ui.blockescape

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petar.smrdici.games.core.GameStorage
import com.petar.smrdici.games.core.GameType
import com.petar.smrdici.games.engine.blockescape.*
import com.petar.smrdici.games.ui.components.GameTopBar
import com.petar.smrdici.games.ui.components.VictoryDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun BlockEscapeScreen(
    gameStorage: GameStorage,
    onBack: () -> Unit
) {
    val gameType = GameType.BLOCK_ESCAPE
    val scope = rememberCoroutineScope()
    var gameState by remember { mutableStateOf<BlockEscapeGameState?>(null) }
    val undoStack = remember { mutableStateListOf<BlockEscapeUndoEntry>() }

    LaunchedEffect(Unit) {
        val savedJson = gameStorage.getGameState(gameType).first()
        val restored = savedJson?.let { BlockEscapeGameState.fromJson(it) }
        gameState = if (restored != null && !restored.isWon) {
            restored
        } else {
            BlockEscapeLevels.createState(0).also { fresh ->
                gameStorage.saveGameState(gameType, fresh.toJson())
            }
        }
    }

    fun loadLevel(index: Int) {
        val fresh = BlockEscapeLevels.createState(index)
        undoStack.clear()
        gameState = fresh
        scope.launch { gameStorage.saveGameState(gameType, fresh.toJson()) }
    }

    fun undo() {
        val state = gameState ?: return
        if (undoStack.isEmpty()) return
        val last = undoStack.removeAt(undoStack.lastIndex)
        val next = state.copy(blocks = last.blocks, moves = last.moves, isWon = false)
        gameState = next
        scope.launch { gameStorage.saveGameState(gameType, next.toJson()) }
    }

    Scaffold(
        topBar = {
            GameTopBar(
                title = gameType.title,
                canUndo = undoStack.isNotEmpty(),
                onBack = onBack,
                onUndo = { undo() },
                onNewGame = { gameState?.let { loadLevel(it.levelIndex) } }
            )
        }
    ) { padding ->
        val state = gameState
        if (state == null) {
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val currentLevel = BlockEscapeLevels.levels[state.levelIndex]
        val hasNextLevel = state.levelIndex < BlockEscapeLevels.levels.lastIndex
        val colorScheme = MaterialTheme.colorScheme
        val density = LocalDensity.current

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Informacije o nivou i brojač poteza
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Nivo ${currentLevel.number}: ${currentLevel.name}",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = colorScheme.secondaryContainer
                ) {
                    Text(
                        text = "Potezi: ${state.moves}",
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        style = MaterialTheme.typography.labelLarge,
                        color = colorScheme.onSecondaryContainer
                    )
                }
            }

            // Tabla 6x6
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .background(colorScheme.surfaceVariant.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                    .border(2.dp, colorScheme.onSurface.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
            ) {
                val boardWidthPx = with(density) { maxWidth.toPx() }
                val cellSizePx = boardWidthPx / state.gridSize
                val cellSizeDp = maxWidth / state.gridSize

                // Pozadinska mreža
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until state.gridSize) {
                        Row(modifier = Modifier.fillMaxWidth().weight(1f)) {
                            for (c in 0 until state.gridSize) {
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .border(0.5.dp, colorScheme.onSurface.copy(alpha = 0.1f))
                                )
                            }
                        }
                    }
                }

                // Oznaka izlaza sa desne strane na exitRow
                Box(
                    modifier = Modifier
                        .offset(x = maxWidth - 6.dp, y = cellSizeDp * state.exitRow)
                        .width(6.dp)
                        .height(cellSizeDp)
                        .background(Color(0xFFE86A58), RoundedCornerShape(2.dp))
                )

                // Blokovi sa glatkim prevlačenjem
                state.blocks.forEach { block ->
                    key(block.id, state.levelIndex) {
                        var dragOffsetPx by remember { mutableFloatStateOf(0f) }
                        val allowedRange = remember(state.blocks, block) {
                            BlockEscapeEngine.getAllowedRange(block, state.blocks, state.gridSize)
                        }

                        val blockWidthDp = if (block.orientation == BlockOrientation.HORIZONTAL) {
                            cellSizeDp * block.length
                        } else cellSizeDp

                        val blockHeightDp = if (block.orientation == BlockOrientation.VERTICAL) {
                            cellSizeDp * block.length
                        } else cellSizeDp

                        val baseX = block.col * cellSizePx
                        val baseY = block.row * cellSizePx

                        val currentX = if (block.orientation == BlockOrientation.HORIZONTAL) {
                            baseX + dragOffsetPx
                        } else baseX

                        val currentY = if (block.orientation == BlockOrientation.VERTICAL) {
                            baseY + dragOffsetPx
                        } else baseY

                        val blockColor = if (block.isTarget) {
                            Color(0xFFE86A58) // Koralni/crveni glavni blok
                        } else {
                            colorScheme.primary.copy(alpha = 0.85f)
                        }

                        Box(
                            modifier = Modifier
                                .offset { IntOffset(currentX.roundToInt(), currentY.roundToInt()) }
                                .size(width = blockWidthDp, height = blockHeightDp)
                                .padding(3.dp)
                                .shadow(3.dp, RoundedCornerShape(10.dp))
                                .background(blockColor, RoundedCornerShape(10.dp))
                                .pointerInput(block, state.blocks) {
                                    detectDragGestures(
                                        onDrag = { change, dragAmount ->
                                            change.consume()
                                            val delta = if (block.orientation == BlockOrientation.HORIZONTAL) {
                                                dragAmount.x
                                            } else dragAmount.y

                                            val minPx = if (block.orientation == BlockOrientation.HORIZONTAL) {
                                                (allowedRange.first - block.col) * cellSizePx
                                            } else {
                                                (allowedRange.first - block.row) * cellSizePx
                                            }
                                            val maxPx = if (block.orientation == BlockOrientation.HORIZONTAL) {
                                                (allowedRange.last - block.col) * cellSizePx
                                            } else {
                                                (allowedRange.last - block.row) * cellSizePx
                                            }

                                            dragOffsetPx = (dragOffsetPx + delta).coerceIn(minPx, maxPx)
                                        },
                                        onDragEnd = {
                                            val stepDelta = (dragOffsetPx / cellSizePx).roundToInt()
                                            val newRow = if (block.orientation == BlockOrientation.VERTICAL) {
                                                block.row + stepDelta
                                            } else block.row
                                            val newCol = if (block.orientation == BlockOrientation.HORIZONTAL) {
                                                block.col + stepDelta
                                            } else block.col

                                            dragOffsetPx = 0f

                                            if (newRow != block.row || newCol != block.col) {
                                                undoStack.add(BlockEscapeUndoEntry(state.blocks, state.moves))
                                                val next = BlockEscapeEngine.moveBlock(state, block.id, newRow, newCol)
                                                gameState = next
                                                scope.launch {
                                                    if (next.isWon) gameStorage.clearGameState(gameType)
                                                    else gameStorage.saveGameState(gameType, next.toJson())
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            dragOffsetPx = 0f
                                        }
                                    )
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            if (block.isTarget) {
                                Text(
                                    text = "→",
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            // Dugmad za Reset i Sledeći nivo
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = { loadLevel(state.levelIndex) },
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Resetuj nivo")
                }
                Button(
                    onClick = {
                        val nextIdx = if (hasNextLevel) state.levelIndex + 1 else 0
                        loadLevel(nextIdx)
                    },
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (hasNextLevel) "Sledeći nivo" else "Od početka")
                }
            }
        }

        if (state.isWon) {
            VictoryDialog(
                gameTitle = gameType.title,
                message = "Nivo ${currentLevel.number} rešen u ${state.moves} poteza!",
                onNewGame = {
                    val nextIdx = if (hasNextLevel) state.levelIndex + 1 else 0
                    loadLevel(nextIdx)
                },
                onBackToHub = onBack
            )
        }
    }
}