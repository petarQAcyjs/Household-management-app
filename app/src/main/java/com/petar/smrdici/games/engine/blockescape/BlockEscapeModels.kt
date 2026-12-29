package com.petar.smrdici.games.engine.blockescape

import org.json.JSONArray
import org.json.JSONObject

enum class BlockOrientation {
    HORIZONTAL,
    VERTICAL
}

data class EscapeBlock(
    val id: String,
    val row: Int,
    val col: Int,
    val length: Int,
    val orientation: BlockOrientation,
    val isTarget: Boolean = false
)

data class BlockEscapeLevel(
    val number: Int,
    val name: String,
    val gridSize: Int = 6,
    val exitRow: Int = 2,
    val blocks: List<EscapeBlock>
)

data class BlockEscapeUndoEntry(
    val blocks: List<EscapeBlock>,
    val moves: Int
)

data class BlockEscapeGameState(
    val levelIndex: Int,
    val gridSize: Int = 6,
    val exitRow: Int = 2,
    val blocks: List<EscapeBlock>,
    val moves: Int = 0,
    val isWon: Boolean = false
) {
    fun toJson(): String {
        val root = JSONObject()
        root.put("levelIndex", levelIndex)
        root.put("gridSize", gridSize)
        root.put("exitRow", exitRow)
        root.put("moves", moves)
        root.put("isWon", isWon)

        val blocksArr = JSONArray()
        blocks.forEach { b ->
            val obj = JSONObject()
            obj.put("id", b.id)
            obj.put("r", b.row)
            obj.put("c", b.col)
            obj.put("l", b.length)
            obj.put("o", b.orientation.name)
            obj.put("t", b.isTarget)
            blocksArr.put(obj)
        }
        root.put("blocks", blocksArr)

        return root.toString()
    }

    companion object {
        fun fromJson(json: String): BlockEscapeGameState? = runCatching {
            val root = JSONObject(json)
            val levelIndex = root.getInt("levelIndex")
            val gridSize = root.optInt("gridSize", 6)
            val exitRow = root.optInt("exitRow", 2)
            val moves = root.optInt("moves", 0)
            val isWon = root.optBoolean("isWon", false)

            val blocksArr = root.getJSONArray("blocks")
            val blocks = List(blocksArr.length()) { i ->
                val obj = blocksArr.getJSONObject(i)
                EscapeBlock(
                    id = obj.getString("id"),
                    row = obj.getInt("r"),
                    col = obj.getInt("c"),
                    length = obj.getInt("l"),
                    orientation = BlockOrientation.valueOf(obj.getString("o")),
                    isTarget = obj.optBoolean("t", false)
                )
            }

            BlockEscapeGameState(levelIndex, gridSize, exitRow, blocks, moves, isWon)
        }.getOrNull()
    }
}