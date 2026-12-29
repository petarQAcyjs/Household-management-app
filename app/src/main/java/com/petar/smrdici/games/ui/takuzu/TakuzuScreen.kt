package com.petar.smrdici.games.ui.takuzu

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petar.smrdici.games.core.GameStorage
import com.petar.smrdici.games.core.GameType
import com.petar.smrdici.games.engine.takuzu.TakuzuEngine
import com.petar.smrdici.games.engine.takuzu.TakuzuGameState
import com.petar.smrdici.games.engine.takuzu.TakuzuUndoEntry
import com.petar.smrdici.games.ui.components.GameTopBar
import com.petar.smrdici.games.ui.components.NumberPad
import com.petar.smrdici.games.ui.components.VictoryDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun TakuzuScreen(
    gameStorage: GameStorage,
    onBack: () -> Unit
) {
    val gameType = GameType.TAKUZU
    val scope = rememberCoroutineScope()
    var gameState by remember { mutableStateOf<TakuzuGameState?>(null) }
    var selectedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    val undoStack = remember { mutableStateListOf<TakuzuUndoEntry>() }

    LaunchedEffect(Unit) {
        val savedJson = gameStorage.getGameState(gameType).first()
        val restored = savedJson?.let { TakuzuGameState.fromJson(it) }
        gameState = if (restored != null && !restored.isWon) {
            restored
        } else {
            TakuzuEngine.generateGame(size = 6).also { fresh ->
                gameStorage.saveGameState(gameType, fresh.toJson())
            }
        }
    }

    fun startNewGame(size: Int = gameState?.size ?: 6) {
        val fresh = TakuzuEngine.generateGame(size)
        undoStack.clear()
        selectedCell = null
        gameState = fresh
        scope.launch { gameStorage.saveGameState(gameType, fresh.toJson()) }
    }

    fun setCellValue(r: Int, c: Int, newValue: Int) {
        val state = gameState ?: return
        val current = state.cells[r][c]
        if (current.isFixed || state.isWon || current.value == newValue) return

        undoStack.add(TakuzuUndoEntry(r, c, current.value))
        val updatedCells = state.cells.map { row ->
            row.map { cell ->
                if (cell.row == r && cell.col == c) cell.copy(value = newValue) else cell
            }
        }
        val nextState = TakuzuEngine.validateAndCheckWin(state.copy(cells = updatedCells))
        gameState = nextState
        scope.launch {
            if (nextState.isWon) gameStorage.clearGameState(gameType)
            else gameStorage.saveGameState(gameType, nextState.toJson())
        }
    }

    fun cycleCell(r: Int, c: Int) {
        val state = gameState ?: return
        selectedCell = r to c
        val current = state.cells[r][c]
        if (current.isFixed || state.isWon) return
        val nextValue = when (current.value) {
            -1 -> 0
            0 -> 1
            else -> -1
        }
        setCellValue(r, c, nextValue)
    }

    fun undo() {
        val state = gameState ?: return
        if (undoStack.isEmpty()) return
        val last = undoStack.removeAt(undoStack.lastIndex)
        val updatedCells = state.cells.map { row ->
            row.map { cell ->
                if (cell.row == last.row && cell.col == last.col) {
                    cell.copy(value = last.previousValue)
                } else cell
            }
        }
        val nextState = TakuzuEngine.validateAndCheckWin(state.copy(cells = updatedCells))
        gameState = nextState
        scope.launch { gameStorage.saveGameState(gameType, nextState.toJson()) }
    }

    Scaffold(
        topBar = {
            GameTopBar(
                title = gameType.title,
                canUndo = undoStack.isNotEmpty(),
                onBack = onBack,
                onUndo = { undo() },
                onNewGame = { startNewGame() }
            )
        }
    ) { padding ->
        val state = gameState
        if (state == null) {
            Box(
                Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        val colorScheme = MaterialTheme.colorScheme
        val gridLineColor = colorScheme.onSurface.copy(alpha = 0.25f)
        val boldLineColor = colorScheme.onSurface.copy(alpha = 0.85f)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Izbor veličine table (6x6 / 8x8)
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(6, 8).forEach { sz ->
                    FilterChip(
                        selected = state.size == sz,
                        onClick = { if (state.size != sz) startNewGame(sz) },
                        label = { Text("${sz}×${sz}") }
                    )
                }
            }

            // Mreža
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(2.dp, boldLineColor)
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until state.size) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            for (c in 0 until state.size) {
                                val cell = state.cells[r][c]
                                val isSelected = selectedCell == (r to c)

                                val bgColor = when {
                                    isSelected -> colorScheme.primaryContainer
                                    cell.isFixed -> colorScheme.surfaceVariant.copy(alpha = 0.6f)
                                    else -> colorScheme.surface
                                }

                                val textColor = when {
                                    cell.isError -> colorScheme.error
                                    cell.isFixed -> colorScheme.onSurface
                                    else -> colorScheme.primary
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(bgColor)
                                        .border(0.5.dp, gridLineColor)
                                        .clickable { cycleCell(r, c) },
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cell.value != -1) {
                                        Text(
                                            text = cell.value.toString(),
                                            fontSize = if (state.size == 6) 24.sp else 18.sp,
                                            fontWeight = if (cell.isFixed) FontWeight.Bold else FontWeight.Medium,
                                            color = textColor
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Dugmad ispod mreže (0, 1, ✕)
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                NumberPad(
                    numbers = listOf(0, 1),
                    onNumberClick = { num ->
                        selectedCell?.let { (r, c) -> setCellValue(r, c, num) }
                    },
                    onEraseClick = {
                        selectedCell?.let { (r, c) -> setCellValue(r, c, -1) }
                    }
                )
                Spacer(modifier = Modifier.height(8.dp))
            }
        }

        if (state.isWon) {
            VictoryDialog(
                gameTitle = gameType.title,
                onNewGame = { startNewGame() },
                onBackToHub = onBack
            )
        }
    }
}