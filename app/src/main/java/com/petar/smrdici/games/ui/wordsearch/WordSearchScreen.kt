package com.petar.smrdici.games.ui.wordsearch

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petar.smrdici.games.core.GameStorage
import com.petar.smrdici.games.core.GameType
import com.petar.smrdici.games.engine.wordsearch.WordBank
import com.petar.smrdici.games.engine.wordsearch.WordSearchEngine
import com.petar.smrdici.games.engine.wordsearch.WordSearchGameState
import com.petar.smrdici.games.ui.components.GameTopBar
import com.petar.smrdici.games.ui.components.VictoryDialog
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WordSearchScreen(
    gameStorage: GameStorage,
    onBack: () -> Unit
) {
    val gameType = GameType.WORD_SEARCH
    val scope = rememberCoroutineScope()
    var gameState by remember { mutableStateOf<WordSearchGameState?>(null) }

    var boardSizePx by remember { mutableStateOf(IntSize.Zero) }
    var dragStartCell by remember { mutableStateOf<Pair<Int, Int>?>(null) }
    var activeSelection by remember { mutableStateOf<List<Pair<Int, Int>>>(emptyList()) }

    LaunchedEffect(Unit) {
        val savedJson = gameStorage.getGameState(gameType).first()
        val restored = savedJson?.let { WordSearchGameState.fromJson(it) }
        gameState = if (restored != null && !restored.isWon) {
            restored
        } else {
            WordSearchEngine.generateGame().also { fresh ->
                gameStorage.saveGameState(gameType, fresh.toJson())
            }
        }
    }

    fun startNewGame() {
        val fresh = WordSearchEngine.generateGame(WordBank.categories.random())
        dragStartCell = null
        activeSelection = emptyList()
        gameState = fresh
        scope.launch { gameStorage.saveGameState(gameType, fresh.toJson()) }
    }

    fun offsetToCell(offset: Offset, size: Int): Pair<Int, Int>? {
        if (boardSizePx.width == 0 || boardSizePx.height == 0) return null
        val cellW = boardSizePx.width.toFloat() / size
        val cellH = boardSizePx.height.toFloat() / size
        val col = (offset.x / cellW).toInt()
        val row = (offset.y / cellH).toInt()
        return if (row in 0 until size && col in 0 until size) row to col else null
    }

    fun checkSelection(selection: List<Pair<Int, Int>>) {
        val state = gameState ?: return
        if (selection.isEmpty()) return

        val selectedWord = selection.map { (r, c) -> state.grid[r][c] }.joinToString("")
        val reversedWord = selectedWord.reversed()

        val updatedWords = state.placedWords.map { pw ->
            if (!pw.isFound && (pw.word == selectedWord || pw.word == reversedWord)) {
                pw.copy(isFound = true)
            } else pw
        }

        val allFound = updatedWords.all { it.isFound }
        val nextState = state.copy(
            placedWords = updatedWords,
            isWon = allFound && state.isBonusSolved
        )
        gameState = nextState
        scope.launch {
            if (nextState.isWon) gameStorage.clearGameState(gameType)
            else gameStorage.saveGameState(gameType, nextState.toJson())
        }
    }

    Scaffold(
        topBar = {
            GameTopBar(
                title = gameType.title,
                canUndo = false,
                onBack = onBack,
                onUndo = {},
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

        val colorScheme = MaterialTheme.colorScheme
        val foundCells = remember(state.placedWords) {
            state.placedWords.filter { it.isFound }.flatMap { it.cells }.toSet()
        }
        val allWordsFound = state.placedWords.all { it.isFound }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.SpaceBetween,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Kategorija: ${state.categoryName}",
                style = MaterialTheme.typography.titleSmall,
                color = colorScheme.onSurfaceVariant
            )

            // Mreža slova sa pointerInput drag selekcijom
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .border(2.dp, colorScheme.onSurface.copy(alpha = 0.7f))
                    .onSizeChanged { boardSizePx = it }
                    .pointerInput(state.size, state.grid) {
                        detectDragGestures(
                            onDragStart = { offset ->
                                val start = offsetToCell(offset, state.size)
                                dragStartCell = start
                                activeSelection = start?.let { listOf(it) } ?: emptyList()
                            },
                            onDrag = { change, _ ->
                                change.consume()
                                val start = dragStartCell ?: return@detectDragGestures
                                val current = offsetToCell(change.position, state.size) ?: return@detectDragGestures
                                activeSelection = WordSearchEngine.getLineCells(start, current)
                            },
                            onDragEnd = {
                                checkSelection(activeSelection)
                                dragStartCell = null
                                activeSelection = emptyList()
                            },
                            onDragCancel = {
                                dragStartCell = null
                                activeSelection = emptyList()
                            }
                        )
                    }
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    for (r in 0 until state.size) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .weight(1f)
                        ) {
                            for (c in 0 until state.size) {
                                val coord = r to c
                                val isActive = coord in activeSelection
                                val isFound = coord in foundCells

                                val bgColor = when {
                                    isActive -> colorScheme.primaryContainer
                                    isFound -> colorScheme.secondaryContainer
                                    else -> colorScheme.surface
                                }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .background(bgColor)
                                        .border(0.5.dp, colorScheme.onSurface.copy(alpha = 0.15f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = state.grid[r][c].toString(),
                                        fontSize = 18.sp,
                                        fontWeight = if (isActive || isFound) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isActive) colorScheme.onPrimaryContainer else colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Lista reči ispod mreže + bonus reč kad se sve nađu
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    state.placedWords.forEach { pw ->
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (pw.isFound) colorScheme.secondaryContainer else colorScheme.surfaceVariant
                        ) {
                            Text(
                                text = pw.word,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                textDecoration = if (pw.isFound) TextDecoration.LineThrough else TextDecoration.None,
                                color = if (pw.isFound) colorScheme.onSecondaryContainer.copy(alpha = 0.6f)
                                else colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }

                if (allWordsFound && !state.isWon) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = state.bonusInput,
                            onValueChange = { input ->
                                val clean = input.uppercase().take(state.bonusWord.length)
                                val solved = clean == state.bonusWord
                                val next = state.copy(
                                    bonusInput = clean,
                                    isBonusSolved = solved,
                                    isWon = solved
                                )
                                gameState = next
                                scope.launch {
                                    if (next.isWon) gameStorage.clearGameState(gameType)
                                    else gameStorage.saveGameState(gameType, next.toJson())
                                }
                            },
                            label = { Text("Bonus reč (${state.bonusWord.length} slova)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(
                            onClick = {
                                val next = state.copy(isBonusSolved = true, isWon = true)
                                gameState = next
                                scope.launch { gameStorage.clearGameState(gameType) }
                            }
                        ) {
                            Text("Preskoči")
                        }
                    }
                }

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