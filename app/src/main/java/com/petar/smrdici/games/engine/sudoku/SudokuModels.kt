package com.petar.smrdici.games.engine.sudoku

import org.json.JSONArray
import org.json.JSONObject

enum class SudokuDifficulty(val label: String) {
    EASY("Lako"),
    MEDIUM("Srednje"),
    HARD("Teško")
}

data class SudokuConfig(
    val size: Int,          // 4, 6 ili 9
    val blockRows: Int,     // 2, 2 ili 3
    val blockCols: Int,     // 2, 3 ili 3
    val isKiller: Boolean = false
) {
    companion object {
        val CLASSIC_9X9 = SudokuConfig(size = 9, blockRows = 3, blockCols = 3, isKiller = false)
        val KILLER_9X9 = SudokuConfig(size = 9, blockRows = 3, blockCols = 3, isKiller = true)
        val MINI_6X6 = SudokuConfig(size = 6, blockRows = 2, blockCols = 3, isKiller = false)
        val MINI_4X4 = SudokuConfig(size = 4, blockRows = 2, blockCols = 2, isKiller = false)
    }
}

data class KillerCage(
    val id: Int,
    val sum: Int,
    val cells: List<Pair<Int, Int>> // (row, col)
)

data class SudokuCell(
    val row: Int,
    val col: Int,
    val value: Int = 0,         // 0 = prazno
    val isFixed: Boolean = false,
    val notes: Set<Int> = emptySet(),
    val isError: Boolean = false
)

data class SudokuUndoEntry(
    val row: Int,
    val col: Int,
    val previousValue: Int,
    val previousNotes: Set<Int>
)

data class SudokuGameState(
    val config: SudokuConfig,
    val difficulty: SudokuDifficulty,
    val solution: List<List<Int>>,
    val cells: List<List<SudokuCell>>,
    val cages: List<KillerCage> = emptyList(),
    val isWon: Boolean = false
) {
    fun toJson(): String {
        val root = JSONObject()
        root.put("size", config.size)
        root.put("blockRows", config.blockRows)
        root.put("blockCols", config.blockCols)
        root.put("isKiller", config.isKiller)
        root.put("difficulty", difficulty.name)
        root.put("isWon", isWon)

        val solArr = JSONArray()
        solution.forEach { row ->
            val r = JSONArray()
            row.forEach { r.put(it) }
            solArr.put(r)
        }
        root.put("solution", solArr)

        val cellsArr = JSONArray()
        cells.flatten().forEach { cell ->
            val obj = JSONObject()
            obj.put("r", cell.row)
            obj.put("c", cell.col)
            obj.put("v", cell.value)
            obj.put("f", cell.isFixed)
            obj.put("n", JSONArray(cell.notes.toList()))
            obj.put("e", cell.isError)
            cellsArr.put(obj)
        }
        root.put("cells", cellsArr)

        val cagesArr = JSONArray()
        cages.forEach { cage ->
            val obj = JSONObject()
            obj.put("id", cage.id)
            obj.put("sum", cage.sum)
            val cList = JSONArray()
            cage.cells.forEach { (r, c) ->
                cList.put(JSONArray(listOf(r, c)))
            }
            obj.put("cells", cList)
            cagesArr.put(obj)
        }
        root.put("cages", cagesArr)

        return root.toString()
    }

    companion object {
        fun fromJson(json: String): SudokuGameState? = runCatching {
            val root = JSONObject(json)
            val size = root.getInt("size")
            val config = SudokuConfig(
                size = size,
                blockRows = root.getInt("blockRows"),
                blockCols = root.getInt("blockCols"),
                isKiller = root.optBoolean("isKiller", false)
            )
            val difficulty = runCatching {
                SudokuDifficulty.valueOf(root.getString("difficulty"))
            }.getOrDefault(SudokuDifficulty.MEDIUM)
            val isWon = root.optBoolean("isWon", false)

            val solArr = root.getJSONArray("solution")
            val solution = List(size) { r ->
                val rowArr = solArr.getJSONArray(r)
                List(size) { c -> rowArr.getInt(c) }
            }

            val cellMap = mutableMapOf<Pair<Int, Int>, SudokuCell>()
            val cellsArr = root.getJSONArray("cells")
            for (i in 0 until cellsArr.length()) {
                val obj = cellsArr.getJSONObject(i)
                val r = obj.getInt("r")
                val c = obj.getInt("c")
                val notesArr = obj.getJSONArray("n")
                val notes = (0 until notesArr.length()).map { notesArr.getInt(it) }.toSet()
                cellMap[r to c] = SudokuCell(
                    row = r,
                    col = c,
                    value = obj.getInt("v"),
                    isFixed = obj.getBoolean("f"),
                    notes = notes,
                    isError = obj.optBoolean("e", false)
                )
            }
            val cells = List(size) { r ->
                List(size) { c -> cellMap[r to c] ?: SudokuCell(r, c) }
            }

            val cages = mutableListOf<KillerCage>()
            val cagesArr = root.optJSONArray("cages")
            if (cagesArr != null) {
                for (i in 0 until cagesArr.length()) {
                    val obj = cagesArr.getJSONObject(i)
                    val cArr = obj.getJSONArray("cells")
                    val cageCells = List(cArr.length()) { idx ->
                        val pair = cArr.getJSONArray(idx)
                        pair.getInt(0) to pair.getInt(1)
                    }
                    cages.add(
                        KillerCage(
                            id = obj.getInt("id"),
                            sum = obj.getInt("sum"),
                            cells = cageCells
                        )
                    )
                }
            }

            SudokuGameState(config, difficulty, solution, cells, cages, isWon)
        }.getOrNull()
    }
}