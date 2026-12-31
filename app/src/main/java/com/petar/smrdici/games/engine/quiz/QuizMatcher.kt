package com.petar.smrdici.games.engine.quiz

import java.text.Normalizer

object QuizMatcher {

    private val latinToCyrillicDigraphs = listOf(
        "dž" to "џ",
        "lj" to "љ",
        "nj" to "њ"
    )

    private val latinToCyrillicChars = mapOf(
        'a' to 'а', 'b' to 'б', 'c' to 'ц', 'č' to 'ч', 'ć' to 'ћ',
        'd' to 'д', 'đ' to 'ђ', 'e' to 'е', 'f' to 'ф', 'g' to 'г',
        'h' to 'х', 'i' to 'и', 'j' to 'ј', 'k' to 'к', 'l' to 'л',
        'm' to 'м', 'n' to 'н', 'o' to 'о', 'p' to 'п', 'r' to 'р',
        's' to 'с', 'š' to 'ш', 't' to 'т', 'u' to 'у', 'v' to 'в',
        'z' to 'з', 'ž' to 'ж'
    )

    fun isSkippedAnswer(text: String?): Boolean {
        val cleaned = text?.trim()?.uppercase().orEmpty()
        return cleaned == QuizPlayerFallback.SKIPPED_ANSWER_TEXT ||
                cleaned == "NE ZNA" ||
                cleaned == "НЕ ЗНА."
    }

    fun normalize(raw: String): String {
        var text = raw.lowercase().trim()
        if (text.isEmpty()) return ""

        // Uklanjanje dijakritika (npr. č/ć/š/ž -> c/s/z ako nije već mapirano)
        text = Normalizer.normalize(text, Normalizer.Form.NFD)
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")

        latinToCyrillicDigraphs.forEach { (lat, cyr) ->
            text = text.replace(lat, cyr)
        }

        val mapped = buildString(text.length) {
            for (ch in text) {
                append(latinToCyrillicChars[ch] ?: ch)
            }
        }

        return mapped
            .replace(Regex("[^\\p{L}\\p{N}\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun areAnswersAutoMatched(answerA: QuizPlayerAnswer?, answerB: QuizPlayerAnswer?): Boolean {
        if (answerA == null || answerB == null) return false
        if (answerA.isSkippedByTimeout || answerB.isSkippedByTimeout) return false
        if (isSkippedAnswer(answerA.rawText) || isSkippedAnswer(answerB.rawText)) return false

        val normA = answerA.normalizedText.ifBlank { normalize(answerA.rawText) }
        val normB = answerB.normalizedText.ifBlank { normalize(answerB.rawText) }
        if (normA.isBlank() || normB.isBlank()) return false

        if (normA == normB) return true

        val tokensA = normA.split(" ").filter { it.length >= 2 }
        val tokensB = normB.split(" ").filter { it.length >= 2 }
        if (tokensA.isEmpty() || tokensB.isEmpty()) return false

        // Npr. "пасуљ" i "домаћи пасуљ"
        val shorter = if (tokensA.size <= tokensB.size) tokensA else tokensB
        val longerSet = if (tokensA.size <= tokensB.size) tokensB.toSet() else tokensA.toSet()
        return shorter.all { it in longerSet }
    }
}