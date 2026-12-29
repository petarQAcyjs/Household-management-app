package com.petar.smrdici.games.engine.blockescape

object BlockEscapeLevels {

    val levels = listOf(
        BlockEscapeLevel(
            number = 1,
            name = "Zagrevanje",
            blocks = listOf(
                EscapeBlock("target", row = 2, col = 1, length = 2, orientation = BlockOrientation.HORIZONTAL, isTarget = true),
                EscapeBlock("b1", row = 0, col = 0, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b2", row = 1, col = 4, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b3", row = 4, col = 0, length = 2, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b4", row = 4, col = 2, length = 3, orientation = BlockOrientation.HORIZONTAL)
            )
        ),
        BlockEscapeLevel(
            number = 2,
            name = "Raskrsnica",
            blocks = listOf(
                EscapeBlock("target", row = 2, col = 0, length = 2, orientation = BlockOrientation.HORIZONTAL, isTarget = true),
                EscapeBlock("b1", row = 0, col = 2, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b2", row = 1, col = 3, length = 2, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b3", row = 3, col = 0, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b4", row = 4, col = 2, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b5", row = 2, col = 5, length = 3, orientation = BlockOrientation.VERTICAL)
            )
        ),
        BlockEscapeLevel(
            number = 3,
            name = "Uski prolaz",
            blocks = listOf(
                EscapeBlock("target", row = 2, col = 1, length = 2, orientation = BlockOrientation.HORIZONTAL, isTarget = true),
                EscapeBlock("b1", row = 0, col = 0, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b2", row = 0, col = 3, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b3", row = 1, col = 3, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b4", row = 4, col = 1, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b5", row = 4, col = 4, length = 2, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b6", row = 1, col = 5, length = 3, orientation = BlockOrientation.VERTICAL)
            )
        ),
        BlockEscapeLevel(
            number = 4,
            name = "Labirint",
            blocks = listOf(
                EscapeBlock("target", row = 2, col = 0, length = 2, orientation = BlockOrientation.HORIZONTAL, isTarget = true),
                EscapeBlock("b1", row = 0, col = 0, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b2", row = 0, col = 2, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b3", row = 0, col = 3, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b4", row = 1, col = 4, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b5", row = 3, col = 0, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b6", row = 3, col = 1, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b7", row = 5, col = 2, length = 3, orientation = BlockOrientation.HORIZONTAL)
            )
        ),
        BlockEscapeLevel(
            number = 5,
            name = "Veliko bekstvo",
            blocks = listOf(
                EscapeBlock("target", row = 2, col = 0, length = 2, orientation = BlockOrientation.HORIZONTAL, isTarget = true),
                EscapeBlock("b1", row = 0, col = 2, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b2", row = 0, col = 3, length = 2, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b3", row = 1, col = 4, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b4", row = 2, col = 5, length = 3, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b5", row = 3, col = 0, length = 2, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b6", row = 4, col = 0, length = 2, orientation = BlockOrientation.VERTICAL),
                EscapeBlock("b7", row = 4, col = 2, length = 3, orientation = BlockOrientation.HORIZONTAL),
                EscapeBlock("b8", row = 5, col = 2, length = 2, orientation = BlockOrientation.HORIZONTAL)
            )
        )
    )

    fun createState(levelIndex: Int): BlockEscapeGameState {
        val safeIndex = levelIndex.coerceIn(0, levels.lastIndex)
        val level = levels[safeIndex]
        return BlockEscapeGameState(
            levelIndex = safeIndex,
            gridSize = level.gridSize,
            exitRow = level.exitRow,
            blocks = level.blocks,
            moves = 0,
            isWon = false
        )
    }
}