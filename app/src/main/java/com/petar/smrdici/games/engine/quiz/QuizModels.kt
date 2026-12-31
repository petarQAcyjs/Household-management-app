package com.petar.smrdici.games.engine.quiz

enum class QuizMode(
    val id: String,
    val titleCyrillic: String,
    val questionCount: Int
) {
    MUVANJE(
        id = "muvanje",
        titleCyrillic = "Мување",
        questionCount = 5
    ),
    LJUBAVNI_TEST(
        id = "ljubavni_test",
        titleCyrillic = "Љубавни тест",
        questionCount = 10
    ),
    DRAGI_DNEVNICE(
        id = "dragi_dnevnice",
        titleCyrillic = "Драги дневниче",
        questionCount = 20
    );

    companion object {
        fun fromId(id: String?): QuizMode? =
            entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

enum class QuizPhase {
    WAITING_FOR_PARTNER,
    ANSWERING,
    REVIEWING,
    FINISHED
}

data class QuizPlayerAnswer(
    val rawText: String = "",
    val normalizedText: String = "",
    val isSkippedByTimeout: Boolean = false,
    val submittedAtMillis: Long? = null
)

data class QuizQuestionRecord(
    val index: Int,
    val questionId: String,
    val questionText: String,
    val subjectUid: String,
    val judgeUid: String,
    val answersByUid: Map<String, QuizPlayerAnswer> = emptyMap(),
    val autoMatched: Boolean? = null,
    val confirmedByJudge: Boolean? = null,
    val pointsAwardedByUid: Map<String, Int> = emptyMap(),
    val reviewed: Boolean = false
)

data class QuizSession(
    val sessionId: String = "",
    val mode: QuizMode = QuizMode.MUVANJE,
    val phase: QuizPhase = QuizPhase.WAITING_FOR_PARTNER,
    val currentIndex: Int = 0,
    val questionIds: List<String> = emptyList(),
    val records: List<QuizQuestionRecord> = emptyList(),
    val scoresByUid: Map<String, Int> = emptyMap(),
    val playerUids: List<String> = emptyList(),
    val joinedUids: List<String> = emptyList(),
    val playerNamesByUid: Map<String, String> = emptyMap(),
    val createdAtMillis: Long = 0L,
    val updatedAtMillis: Long = 0L,
    val expiresAtMillis: Long = 0L,
    val questionDeadlineMillis: Long = 0L
) {
    val currentRecord: QuizQuestionRecord?
        get() = records.getOrNull(currentIndex)
}

data class QuizResumePrompt(
    val existingSessionId: String,
    val mode: QuizMode,
    val currentQuestionNumber: Int,
    val totalQuestions: Int,
    val updatedAtMillis: Long
)

object QuizPlayerFallback {
    const val PETAR_EMAIL = "femicpetar@gmail.com"
    const val NATASA_EMAIL = "femicnatasa1401@gmail.com"

    const val PETAR_NAME_CYRILLIC = "Петар"
    const val NATASA_NAME_CYRILLIC = "Наташа"

    const val ANSWER_TIMEOUT_SECONDS = 30
    const val SKIPPED_ANSWER_TEXT = "НЕ ЗНА"
    const val SESSION_TTL_MILLIS = 7L * 24L * 60L * 60L * 1000L

    fun displayNameFor(email: String?, fallbackName: String? = null): String {
        if (!fallbackName.isNullOrBlank()) return fallbackName.trim()
        return when (email?.trim()?.lowercase()) {
            PETAR_EMAIL -> PETAR_NAME_CYRILLIC
            NATASA_EMAIL -> NATASA_NAME_CYRILLIC
            else -> email?.substringBefore("@")?.takeIf { it.isNotBlank() } ?: "Играч"
        }
    }
}