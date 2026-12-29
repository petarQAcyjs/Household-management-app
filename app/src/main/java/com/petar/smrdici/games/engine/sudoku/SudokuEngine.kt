package com.petar.smrdici.games.engine.sudoku

import kotlin.random.Random

object SudokuEngine {

    fun generateGame(
        config: SudokuConfig,
        difficulty: SudokuDifficulty = SudokuDifficulty.MEDIUM
    ): SudokuGameState {
        val solution = generateFullBoard(config)

        if (config.isKiller) {
            val cages = generateKillerCages(solution, config.size)
            val cluesToReveal = when (difficulty) {
                SudokuDifficulty.EASY -> 12
                SudokuDifficulty.MEDIUM -> 4
                SudokuDifficulty.HARD -> 0
            }
            val fixedCoords = allCoords(config.size).shuffled().take(cluesToReveal).toSet()
            val cells = List(config.size) { r ->
                List(config.size) { c ->
                    val isFixed = (r to c) in fixedCoords
                    SudokuCell(
                        row = r,
                        col = c,
                        value = if (isFixed) solution[r][c] else 0,
                        isFixed = isFixed
                    )
                }
            }
            return SudokuGameState(config, difficulty, solution, cells, cages, false)
        }

        val removeCount = cellsToRemove(config.size, difficulty)
        val puzzle = solution.map { it.toMutableList() }
        val coords = allCoords(config.size).shuffled()

        for (i in 0 until removeCount.coerceAtMost(coords.size)) {
            val (r, c) = coords[i]
            puzzle[r][c] = 0
        }

        val cells = List(config.size) { r ->
            List(config.size) { c ->
                val v = puzzle[r][c]
                SudokuCell(
                    row = r,
                    col = c,
                    value = v,
                    isFixed = v != 0
                )
            }
        }
        return SudokuGameState(config, difficulty, solution, cells, emptyList(), false)
    }

    private fun cellsToRemove(size: Int, difficulty: SudokuDifficulty): Int = when (size) {
        4 -> when (difficulty) {
            SudokuDifficulty.EASY -> 6
            SudokuDifficulty.MEDIUM -> 8
            SudokuDifficulty.HARD -> 10
        }
        6 -> when (difficulty) {
            SudokuDifficulty.EASY -> 14
            SudokuDifficulty.MEDIUM -> 18
            SudokuDifficulty.HARD -> 22
        }
        else -> when (difficulty) {
            SudokuDifficulty.EASY -> 36
            SudokuDifficulty.MEDIUM -> 46
            SudokuDifficulty.HARD -> 54
        }
    }

    private fun generateFullBoard(config: SudokuConfig): List<List<Int>> {
        val board = Array(config.size) { IntArray(config.size) }
        fillBoard(board, 0, 0, config)
        return board.map { it.toList() }
    }

    private fun fillBoard(
        board: Array<IntArray>,
        row: Int,
        col: Int,
        config: SudokuConfig
    ): Boolean {
        if (row == config.size) return true
        val nextRow = if (col == config.size - 1) row + 1 else row
        val nextCol = if (col == config.size - 1) 0 else col + 1

        val numbers = (1..config.size).shuffled()
        for (num in numbers) {
            if (isValidPlacement(board, row, col, num, config)) {
                board[row][col] = num
                if (fillBoard(board, nextRow, nextCol, config)) return true
                board[row][col] = 0
            }
        }
        return false
    }

    private fun isValidPlacement(
        board: Array<IntArray>,
        row: Int,
        col: Int,
        num: Int,
        config: SudokuConfig
    ): Boolean {
        for (i in 0 until config.size) {
            if (board[row][i] == num || board[i][col] == num) return false
        }
        val startRow = (row / config.blockRows) * config.blockRows
        val startCol = (col / config.blockCols) * config.blockCols
        for (r in startRow until startRow + config.blockRows) {
            for (c in startCol until startCol + config.blockCols) {
                if (board[r][c] == num) return false
            }
        }
        return true
    }

    private fun generateKillerCages(solution: List<List<Int>>, size: Int): List<KillerCage> {
        val visited = Array(size) { BooleanArray(size) }
        val cages = mutableListOf<KillerCage>()
        var nextId = 1

        val dirs = listOf(-1 to 0, 1 to 0, 0 to -1, 0 to 1)
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (visited[r][c]) continue
                val targetSize = Random.nextInt(2, 5) // kavezi od 2 do 4 ćelije
                val cageCells = mutableListOf<Pair<Int, Int>>()
                val queue = ArrayDeque<Pair<Int, Int>>()
                queue.add(r to c)
                visited[r][c] = true

                while (queue.isNotEmpty() && cageCells.size < targetSize) {
                    val (cr, cc) = queue.removeFirst()
                    cageCells.add(cr to cc)
                    val neighbors = dirs.map { (dr, dc) -> (cr + dr) to (cc + dc) }.shuffled()
                    for ((nr, nc) in neighbors) {
                        if (nr in 0 until size && nc in 0 until size && !visited[nr][nc]) {
                            val usedValues = cageCells.map { (x, y) -> solution[x][y] }
                            if (solution[nr][nc] !in usedValues) {
                                visited[nr][nc] = true
                                queue.add(nr to nc)
                                if (cageCells.size + queue.size >= targetSize) break
                            }
                        }
                    }
                }
                val sum = cageCells.sumOf { (x, y) -> solution[x][y] }
                cages.add(KillerCage(id = nextId++, sum = sum, cells = cageCells))
            }
        }
        return cages
    }

    fun validateAndCheckWin(state: SudokuGameState): SudokuGameState {
        val size = state.config.size
        val updatedCells = state.cells.map { row ->
            row.map { cell ->
                if (cell.value == 0 || cell.isFixed) {
                    cell.copy(isError = false)
                } else {
                    val wrong = cell.value != state.solution[cell.row][cell.col]
                    cell.copy(isError = wrong)
                }
            }
        }
        val allFilled = updatedCells.all { row -> row.all { it.value != 0 } }
        val noErrors = updatedCells.all { row -> row.all { !it.isError } }
        return state.copy(cells = updatedCells, isWon = allFilled && noErrors)
    }

    private fun allCoords(size: Int): List<Pair<Int, Int>> =
        (0 until size).flatMap { r -> (0 until size).map { c -> r to c } }
}