package com.petar.smrdici.games.ui.sudoku

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.petar.smrdici.games.core.GameStorage
import com.petar.smrdici.games.core.GameType
import com.petar.smrdici.games.engine.sudoku.*
import com.petar.smrdici.games.ui.components.GameTopBar
import com.petar.smrdici.games.ui.components.NumberPad
import com.petar.smrdici.games.ui.components.VictoryDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@Composable
fun SudokuGameScreen(
    gameType: GameType,
    config: SudokuConfig,
    gameStorage: GameStorage,
    onBack: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var gameState by remember { mutableStateOf<SudokuGameState?>(null) }
    var selectedCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var isNoteMode by remember { mutableStateOf(false) }
    val undoStack = remember { mutableStateListOf<SudokuUndoEntry>() }

    // Учитавање сачуване партије или генерисање нове
    LaunchedEffect(gameType) {
        val savedJson = gameStorage.getGameState(gameType).first()
        val restored = savedJson?.let { SudokuGameState.fromJson(it) }
        gameState = if (restored != null && !restored.isWon) {
            restored
        } else {
            SudokuEngine.generateGame(config).also { fresh ->
                gameStorage.saveGameState(gameType, fresh.toJson())
            }
        }
    }

    fun startNewGame() {
        val fresh = SudokuEngine.generateGame(config)
        undoStack.clear()
        selectedCell = null
        gameState = fresh
        scope.launch { gameStorage.saveGameState(gameType, fresh.toJson()) }
    }

    fun applyInput(number: Int?) {
        val state = gameState ?: return
        val (r, c) = selectedCell ?: return
        val current = state.cells[r][c]
        if (current.isFixed || state.isWon) return

        undoStack.add(
            SudokuUndoEntry(
                row = r,
                col = c,
                previousValue = current.value,
                previousNotes = current.notes
            )
        )

        val updatedCells = state.cells.map { row ->
            row.map { cell ->
                if (cell.row != r || cell.col != c) cell
                else when {
                    number == null -> cell.copy(value = 0, notes = emptySet())
                    isNoteMode -> {
                        val nextNotes = if (number in cell.notes) cell.notes - number else cell.notes + number
                        cell.copy(value = 0, notes = nextNotes)
                    }
                    else -> cell.copy(value = number, notes = emptySet())
                }
            }
        }

        val nextState = SudokuEngine.validateAndCheckWin(state.copy(cells = updatedCells))
        gameState = nextState
        scope.launch {
            if (nextState.isWon) gameStorage.clearGameState(gameType)
            else gameStorage.saveGameState(gameType, nextState.toJson())
        }
    }

    fun undo() {
        val state = gameState ?: return
        if (undoStack.isEmpty()) return
        val last = undoStack.removeAt(undoStack.lastIndex)
        val updatedCells = state.cells.map { row ->
            row.map { cell ->
                if (cell.row == last.row && cell.col == last.col) {
                    cell.copy(value = last.previousValue, notes = last.previousNotes)
                } else cell
            }
        }
        val nextState = SudokuEngine.validateAndCheckWin(state.copy(cells = updatedCells))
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
            Box(Modifier.fillMaxSize().padding(padding), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return@Scaffold
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Центрирана табла у слободном простору између врха и numpad-а
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                contentAlignment = Alignment.Center
            ) {
                SudokuBoard(
                    state = state,
                    selectedCell = selectedCell,
                    onCellClick = { r, c -> selectedCell = r to c }
                )
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    FilterChip(
                        selected = isNoteMode,
                        onClick = { isNoteMode = !isNoteMode },
                        label = { Text(if (isNoteMode) "Белешке: УКЉУЧЕНО" else "Белешке: Искључено") }
                    )
                }

                NumberPad(
                    numbers = (1..state.config.size).toList(),
                    onNumberClick = { num -> applyInput(num) },
                    onEraseClick = { applyInput(null) }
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