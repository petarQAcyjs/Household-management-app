package com.petar.smrdici.games.engine.wordsearch

object WordSearchEngine {

    private val directions = listOf(
        0 to 1,   // desno
        0 to -1,  // levo
        1 to 0,   // dole
        -1 to 0,  // gore
        1 to 1,   // dole-desno
        1 to -1,  // dole-levo
        -1 to 1,  // gore-desno
        -1 to -1  // gore-levo
    )

    private val alphabet = ('A'..'Z').toList()

    fun generateGame(
        category: WordCategory = WordBank.categories.random(),
        size: Int = 9
    ): WordSearchGameState {
        val board = Array(size) { CharArray(size) { ' ' } }
        val placedWords = mutableListOf<PlacedWord>()
        val usedCoords = mutableSetOf<Pair<Int, Int>>()

        // Biramo reči koje mogu da stanu u mrežu, najduže idu prve
        val wordsToPlace = category.words
            .map { it.uppercase() }
            .filter { it.length <= size }
            .shuffled()
            .take(6)
            .sortedByDescending { it.length }

        for (word in wordsToPlace) {
            val placed = tryPlaceWord(board, word, size)
            if (placed != null) {
                placedWords.add(placed)
                usedCoords.addAll(placed.cells)
            }
        }

        // Popunjavamo prazna polja nasumičnim slovima i skupljamo prvih nekoliko za bonus reč
        val leftoverLetters = mutableListOf<Char>()
        for (r in 0 until size) {
            for (c in 0 until size) {
                if (board[r][c] == ' ') {
                    val ch = alphabet.random()
                    board[r][c] = ch
                    leftoverLetters.add(ch)
                }
            }
        }

        val bonusWord = leftoverLetters.take(6).joinToString("")
        val grid = board.map { it.toList() }

        return WordSearchGameState(
            size = size,
            categoryName = category.name,
            grid = grid,
            placedWords = placedWords,
            bonusWord = bonusWord
        )
    }

    private fun tryPlaceWord(board: Array<CharArray>, word: String, size: Int): PlacedWord? {
        repeat(100) {
            val (dr, dc) = directions.random()
            val rStart = (0 until size).random()
            val cStart = (0 until size).random()

            val rEnd = rStart + dr * (word.length - 1)
            val cEnd = cStart + dc * (word.length - 1)

            if (rEnd !in 0 until size || cEnd !in 0 until size) return@repeat

            val coords = mutableListOf<Pair<Int, Int>>()
            var canPlace = true
            for (i in word.indices) {
                val r = rStart + dr * i
                val c = cStart + dc * i
                val existing = board[r][c]
                if (existing != ' ' && existing != word[i]) {
                    canPlace = false
                    break
                }
                coords.add(r to c)
            }

            if (canPlace) {
                for (i in word.indices) {
                    val (r, c) = coords[i]
                    board[r][c] = word[i]
                }
                return PlacedWord(word = word, cells = coords, isFound = false)
            }
        }
        return null
    }

    // Računa pravu liniju ćelija između početne i trenutne tačke (horizontalno, vertikalno ili dijagonalno)
    fun getLineCells(start: Pair<Int, Int>, end: Pair<Int, Int>): List<Pair<Int, Int>> {
        val dr = end.first - start.first
        val dc = end.second - start.second

        val isHorizontal = dr == 0
        val isVertical = dc == 0
        val isDiagonal = kotlin.math.abs(dr) == kotlin.math.abs(dc)

        if (!isHorizontal && !isVertical && !isDiagonal) return listOf(start)

        val steps = maxOf(kotlin.math.abs(dr), kotlin.math.abs(dc))
        val stepR = if (steps == 0) 0 else dr / steps
        val stepC = if (steps == 0) 0 else dc / steps

        return (0..steps).map { i ->
            (start.first + stepR * i) to (start.second + stepC * i)
        }
    }
}