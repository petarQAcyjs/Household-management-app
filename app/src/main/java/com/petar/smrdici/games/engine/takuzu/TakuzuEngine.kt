package com.petar.smrdici.games.engine.takuzu

object TakuzuEngine {

    fun generateGame(size: Int = 6): TakuzuGameState {
        require(size % 2 == 0) { "Veličina table mora biti paran broj (npr. 6 ili 8)" }
        val solution = generateFullBoard(size)

        // Broj ćelija koje ostavljamo otkrivene (~40% table)
        val cluesToKeep = (size * size * 0.42).toInt()
        val allCoords = (0 until size).flatMap { r -> (0 until size).map { c -> r to c } }.shuffled()
        val fixedCoords = allCoords.take(cluesToKeep).toSet()

        val cells = List(size) { r ->
            List(size) { c ->
                val isFixed = (r to c) in fixedCoords
                TakuzuCell(
                    row = r,
                    col = c,
                    value = if (isFixed) solution[r][c] else -1,
                    isFixed = isFixed
                )
            }
        }
        return TakuzuGameState(size = size, solution = solution, cells = cells, isWon = false)
    }

    private fun generateFullBoard(size: Int): List<List<Int>> {
        val board = Array(size) { IntArray(size) { -1 } }
        fillBoard(board, 0, 0, size)
        return board.map { it.toList() }
    }

    private fun fillBoard(board: Array<IntArray>, row: Int, col: Int, size: Int): Boolean {
        if (row == size) return true
        val nextRow = if (col == size - 1) row + 1 else row
        val nextCol = if (col == size - 1) 0 else col + 1

        val values = listOf(0, 1).shuffled()
        for (v in values) {
            board[row][col] = v
            if (isPartialValid(board, row, col, size)) {
                if (fillBoard(board, nextRow, nextCol, size)) return true
            }
            board[row][col] = -1
        }
        return false
    }

    private fun isPartialValid(board: Array<IntArray>, row: Int, col: Int, size: Int): Boolean {
        val half = size / 2
        val v = board[row][col]

        // 1. Provera broja 0 i 1 u redu i koloni
        var rowCount = 0
        var colCount = 0
        for (i in 0 until size) {
            if (board[row][i] == v) rowCount++
            if (board[i][col] == v) colCount++
        }
        if (rowCount > half || colCount > half) return false

        // 2. Provera tri iste zaredom u redu
        for (c in 0..size - 3) {
            if (board[row][c] != -1 &&
                board[row][c] == board[row][c + 1] &&
                board[row][c] == board[row][c + 2]
            ) return false
        }

        // Provera tri iste zaredom u koloni
        for (r in 0..size - 3) {
            if (board[r][col] != -1 &&
                board[r][col] == board[r + 1][col] &&
                board[r][col] == board[r + 2][col]
            ) return false
        }

        // 3. Ako je red popunjen, proveri da li je jedinstven
        if (col == size - 1) {
            for (r in 0 until row) {
                if ((0 until size).all { c -> board[r][c] == board[row][c] }) return false
            }
        }

        // Ako je kolona popunjena, proveri da li je jedinstvena
        if (row == size - 1) {
            for (c in 0 until col) {
                if ((0 until size).all { r -> board[r][c] == board[r][col] }) return false
            }
        }

        return true
    }

    fun validateAndCheckWin(state: TakuzuGameState): TakuzuGameState {
        val size = state.size
        val errorCoords = mutableSetOf<Pair<Int, Int>>()
        val half = size / 2

        // Pravilo 1 i 2 za redove
        for (r in 0 until size) {
            val rowVals = (0 until size).map { c -> state.cells[r][c].value }
            val zeros = rowVals.count { it == 0 }
            val ones = rowVals.count { it == 1 }

            if (zeros > half || ones > half) {
                val badVal = if (zeros > half) 0 else 1
                for (c in 0 until size) if (rowVals[c] == badVal) errorCoords.add(r to c)
            }
            for (c in 0..size - 3) {
                if (rowVals[c] != -1 && rowVals[c] == rowVals[c + 1] && rowVals[c] == rowVals[c + 2]) {
                    errorCoords.add(r to c)
                    errorCoords.add(r to (c + 1))
                    errorCoords.add(r to (c + 2))
                }
            }
        }

        // Pravilo 1 i 2 za kolone
        for (c in 0 until size) {
            val colVals = (0 until size).map { r -> state.cells[r][c].value }
            val zeros = colVals.count { it == 0 }
            val ones = colVals.count { it == 1 }

            if (zeros > half || ones > half) {
                val badVal = if (zeros > half) 0 else 1
                for (r in 0 until size) if (colVals[r] == badVal) errorCoords.add(r to c)
            }
            for (r in 0..size - 3) {
                if (colVals[r] != -1 && colVals[r] == colVals[r + 1] && colVals[r] == colVals[r + 2]) {
                    errorCoords.add(r to c)
                    errorCoords.add((r + 1) to c)
                    errorCoords.add((r + 2) to c)
                }
            }
        }

        // Pravilo 3: identični popunjeni redovi
        for (r1 in 0 until size) {
            val row1 = (0 until size).map { c -> state.cells[r1][c].value }
            if (-1 in row1) continue
            for (r2 in r1 + 1 until size) {
                val row2 = (0 until size).map { c -> state.cells[r2][c].value }
                if (row1 == row2) {
                    for (c in 0 until size) {
                        errorCoords.add(r1 to c)
                        errorCoords.add(r2 to c)
                    }
                }
            }
        }

        // Pravilo 3: identične popunjene kolone
        for (c1 in 0 until size) {
            val col1 = (0 until size).map { r -> state.cells[r][c1].value }
            if (-1 in col1) continue
            for (c2 in c1 + 1 until size) {
                val col2 = (0 until size).map { r -> state.cells[r][c2].value }
                if (col1 == col2) {
                    for (r in 0 until size) {
                        errorCoords.add(r to c1)
                        errorCoords.add(r to c2)
                    }
                }
            }
        }

        val updatedCells = state.cells.map { row ->
            row.map { cell ->
                cell.copy(isError = (cell.row to cell.col) in errorCoords && !cell.isFixed)
            }
        }

        val allFilled = updatedCells.all { row -> row.all { it.value != -1 } }
        val noErrors = errorCoords.isEmpty()

        return state.copy(cells = updatedCells, isWon = allFilled && noErrors)
    }
}