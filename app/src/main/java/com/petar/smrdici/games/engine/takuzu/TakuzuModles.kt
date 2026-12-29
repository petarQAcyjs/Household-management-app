package com.petar.smrdici.games.engine.takuzu

import org.json.JSONArray
import org.json.JSONObject

data class TakuzuCell(
    val row: Int,
    val col: Int,
    val value: Int = -1,       // -1 = prazno, 0 ili 1
    val isFixed: Boolean = false,
    val isError: Boolean = false
)

data class TakuzuUndoEntry(
    val row: Int,
    val col: Int,
    val previousValue: Int
)

data class TakuzuGameState(
    val size: Int,             // 6 ili 8
    val solution: List<List<Int>>,
    val cells: List<List<TakuzuCell>>,
    val isWon: Boolean = false
) {
    fun toJson(): String {
        val root = JSONObject()
        root.put("size", size)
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
            obj.put("e", cell.isError)
            cellsArr.put(obj)
        }
        root.put("cells", cellsArr)

        return root.toString()
    }

    companion object {
        fun fromJson(json: String): TakuzuGameState? = runCatching {
            val root = JSONObject(json)
            val size = root.getInt("size")
            val isWon = root.optBoolean("isWon", false)

            val solArr = root.getJSONArray("solution")
            val solution = List(size) { r ->
                val rowArr = solArr.getJSONArray(r)
                List(size) { c -> rowArr.getInt(c) }
            }

            val cellMap = mutableMapOf<Pair<Int, Int>, TakuzuCell>()
            val cellsArr = root.getJSONArray("cells")
            for (i in 0 until cellsArr.length()) {
                val obj = cellsArr.getJSONObject(i)
                val r = obj.getInt("r")
                val c = obj.getInt("c")
                cellMap[r to c] = TakuzuCell(
                    row = r,
                    col = c,
                    value = obj.getInt("v"),
                    isFixed = obj.getBoolean("f"),
                    isError = obj.optBoolean("e", false)
                )
            }
            val cells = List(size) { r ->
                List(size) { c -> cellMap[r to c] ?: TakuzuCell(r, c) }
            }

            TakuzuGameState(size, solution, cells, isWon)
        }.getOrNull()
    }
}