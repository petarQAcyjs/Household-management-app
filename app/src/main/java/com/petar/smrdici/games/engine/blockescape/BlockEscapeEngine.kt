package com.petar.smrdici.games.engine.blockescape

object BlockEscapeEngine {

    // Računa minimalnu i maksimalnu kolonu (za HORIZONTAL) ili red (za VERTICAL) do koje blok sme da ide
    fun getAllowedRange(block: EscapeBlock, allBlocks: List<EscapeBlock>, gridSize: Int): IntRange {
        val occupied = mutableSetOf<Pair<Int, Int>>()
        allBlocks.forEach { other ->
            if (other.id == block.id) return@forEach
            for (i in 0 until other.length) {
                if (other.orientation == BlockOrientation.HORIZONTAL) {
                    occupied.add(other.row to (other.col + i))
                } else {
                    occupied.add((other.row + i) to other.col)
                }
            }
        }

        return if (block.orientation == BlockOrientation.HORIZONTAL) {
            var minCol = block.col
            while (minCol - 1 >= 0 && (block.row to (minCol - 1)) !in occupied) {
                minCol--
            }
            var maxCol = block.col
            while (maxCol + block.length < gridSize && (block.row to (maxCol + block.length)) !in occupied) {
                maxCol++
            }
            minCol..maxCol
        } else {
            var minRow = block.row
            while (minRow - 1 >= 0 && ((minRow - 1) to block.col) !in occupied) {
                minRow--
            }
            var maxRow = block.row
            while (maxRow + block.length < gridSize && ((maxRow + block.length) to block.col) !in occupied) {
                maxRow++
            }
            minRow..maxRow
        }
    }

    fun moveBlock(
        state: BlockEscapeGameState,
        blockId: String,
        newRow: Int,
        newCol: Int
    ): BlockEscapeGameState {
        val targetBlock = state.blocks.find { it.id == blockId } ?: return state
        val allowed = getAllowedRange(targetBlock, state.blocks, state.gridSize)

        val clampedRow = if (targetBlock.orientation == BlockOrientation.VERTICAL) {
            newRow.coerceIn(allowed)
        } else targetBlock.row

        val clampedCol = if (targetBlock.orientation == BlockOrientation.HORIZONTAL) {
            newCol.coerceIn(allowed)
        } else targetBlock.col

        if (clampedRow == targetBlock.row && clampedCol == targetBlock.col) return state

        val updatedBlocks = state.blocks.map { b ->
            if (b.id == blockId) b.copy(row = clampedRow, col = clampedCol) else b
        }

        val won = updatedBlocks.any { b ->
            b.isTarget && b.col + b.length >= state.gridSize
        }

        return state.copy(
            blocks = updatedBlocks,
            moves = state.moves + 1,
            isWon = won
        )
    }
}