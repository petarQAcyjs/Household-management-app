package com.petar.smrdici.games.engine.wordsearch

data class WordCategory(
    val id: String,
    val name: String,
    val words: List<String>
)

object WordBank {
    val categories = listOf(
        WordCategory(
            id = "dom",
            name = "Dom",
            words = listOf("KUCA", "PROZOR", "STOLICA", "LAMPA", "VRATA", "KREVET", "SOBA", "KUHINJA")
        ),
        WordCategory(
            id = "priroda",
            name = "Priroda",
            words = listOf("PLANINA", "REKA", "SUMA", "SUNCE", "OBLAK", "MORE", "LIVADA", "JEZERO")
        ),
        WordCategory(
            id = "grad",
            name = "Grad",
            words = listOf("ULICA", "MOST", "PARK", "TRG", "MUZEJ", "ZGRADA", "KINO", "PIJACA")
        ),
        WordCategory(
            id = "tech_en",
            name = "Tech (EN)",
            words = listOf("KOTLIN", "ANDROID", "SCREEN", "BUTTON", "LAYOUT", "STATE", "LOGIC", "CACHE")
        )
    )
}