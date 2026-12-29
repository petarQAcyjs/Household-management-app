package com.petar.smrdici.games.engine.wordsearch

import org.json.JSONArray
import org.json.JSONObject

data class PlacedWord(
    val word: String,
    val cells: List<Pair<Int, Int>>, // (row, col)
    val isFound: Boolean = false
)

data class WordSearchGameState(
    val size: Int,
    val categoryName: String,
    val grid: List<List<Char>>,
    val placedWords: List<PlacedWord>,
    val bonusWord: String,
    val bonusInput: String = "",
    val isBonusSolved: Boolean = false,
    val isWon: Boolean = false
) {
    fun toJson(): String {
        val root = JSONObject()
        root.put("size", size)
        root.put("categoryName", categoryName)
        root.put("bonusWord", bonusWord)
        root.put("bonusInput", bonusInput)
        root.put("isBonusSolved", isBonusSolved)
        root.put("isWon", isWon)

        val gridArr = JSONArray()
        grid.forEach { row ->
            gridArr.put(row.joinToString(""))
        }
        root.put("grid", gridArr)

        val wordsArr = JSONArray()
        placedWords.forEach { pw ->
            val obj = JSONObject()
            obj.put("word", pw.word)
            obj.put("found", pw.isFound)
            val cArr = JSONArray()
            pw.cells.forEach { (r, c) ->
                cArr.put(JSONArray(listOf(r, c)))
            }
            obj.put("cells", cArr)
            wordsArr.put(obj)
        }
        root.put("placedWords", wordsArr)

        return root.toString()
    }

    companion object {
        fun fromJson(json: String): WordSearchGameState? = runCatching {
            val root = JSONObject(json)
            val size = root.getInt("size")
            val categoryName = root.getString("categoryName")
            val bonusWord = root.getString("bonusWord")
            val bonusInput = root.optString("bonusInput", "")
            val isBonusSolved = root.optBoolean("isBonusSolved", false)
            val isWon = root.optBoolean("isWon", false)

            val gridArr = root.getJSONArray("grid")
            val grid = List(gridArr.length()) { r ->
                gridArr.getString(r).toList()
            }

            val wordsArr = root.getJSONArray("placedWords")
            val placedWords = List(wordsArr.length()) { i ->
                val obj = wordsArr.getJSONObject(i)
                val cArr = obj.getJSONArray("cells")
                val cells = List(cArr.length()) { idx ->
                    val pair = cArr.getJSONArray(idx)
                    pair.getInt(0) to pair.getInt(1)
                }
                PlacedWord(
                    word = obj.getString("word"),
                    cells = cells,
                    isFound = obj.getBoolean("found")
                )
            }

            WordSearchGameState(
                size = size,
                categoryName = categoryName,
                grid = grid,
                placedWords = placedWords,
                bonusWord = bonusWord,
                bonusInput = bonusInput,
                isBonusSolved = isBonusSolved,
                isWon = isWon
            )
        }.getOrNull()
    }
}