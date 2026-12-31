package com.petar.smrdici.games.core

enum class GameType(
    val id: String,
    val title: String,
    val description: String
) {
    SUDOKU(
        id = "sudoku",
        title = "Sudoku",
        description = "Klasična logička mreža 9×9"
    ),
    KILLER_SUDOKU(
        id = "killer_sudoku",
        title = "Killer Sudoku",
        description = "Sudoku sa zbirovima u kavezima"
    ),
    MINI_SUDOKU(
        id = "mini_sudoku",
        title = "Mini Sudoku",
        description = "Brza partija na mreži 6×6"
    ),
    TAKUZU(
        id = "takuzu",
        title = "Takuzu",
        description = "Binarni izazov sa 0 i 1"
    ),
    WORD_SEARCH(
        id = "word_search",
        title = "Word Search",
        description = "Pronađi skrivene reči u mreži"
    ),
    BLOCK_ESCAPE(
        id = "block_escape",
        title = "Block Escape",
        description = "Oslobodi blok pomeranjem prepreka"
    ),
    COUPLE_QUIZ(
    id = "couple_quiz",
    title = "Љубавни квиз",
    description = "Квиз за вас двоје са 30s тајмером"
    );


    companion object {
        fun fromId(id: String): GameType? = entries.find { it.id == id }
    }
}