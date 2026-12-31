package com.petar.smrdici.games.engine.quiz

data class QuizQuestionItem(
    val id: String,
    val mode: QuizMode,
    val textCyrillic: String
)

object QuizQuestionsBank {

    private val allQuestions: List<QuizQuestionItem> = listOf(
        // МUVANJE (5 pitanja po partiji)
        QuizQuestionItem("m_1", QuizMode.MUVANJE, "Које је омиљено домаће јело особе о којој се ради?"),
        QuizQuestionItem("m_2", QuizMode.MUVANJE, "Који је први филм или серија коју сте заједно гледали?"),
        QuizQuestionItem("m_3", QuizMode.MUVANJE, "Која је омиљена кафа или пиће у кафићу?"),
        QuizQuestionItem("m_4", QuizMode.MUVANJE, "Шта највише нервира ову особу ујутру?"),
        QuizQuestionItem("m_5", QuizMode.MUVANJE, "Који је њен/његов омиљени слаткиш?"),
        QuizQuestionItem("m_6", QuizMode.MUVANJE, "Који је савршен спонтани излазак за вас двоје?"),
        QuizQuestionItem("m_7", QuizMode.MUVANJE, "Која песма вас одмах подсети једно на друго?"),

        // ЉУБАВНИ ТЕСТ (10 pitanja po partiji)
        QuizQuestionItem("l_1", QuizMode.LJUBAVNI_TEST, "Који је био први заједнички поклон?"),
        QuizQuestionItem("l_2", QuizMode.LJUBAVNI_TEST, "Ко више касни кад се спремате за излазак?"),
        QuizQuestionItem("l_3", QuizMode.LJUBAVNI_TEST, "Који је омиљени празник или годишње доба?"),
        QuizQuestionItem("l_4", QuizMode.LJUBAVNI_TEST, "Шта ова особа увек заборави да понесе на пут?"),
        QuizQuestionItem("l_5", QuizMode.LJUBAVNI_TEST, "Који је њен/његов омиљени део стана или куће?"),
        QuizQuestionItem("l_6", QuizMode.LJUBAVNI_TEST, "Који је најсмешнији заједнички промашај у кухињи?"),
        QuizQuestionItem("l_7", QuizMode.LJUBAVNI_TEST, "Која је омиљена боја гардеробе на партнеру?"),
        QuizQuestionItem("l_8", QuizMode.LJUBAVNI_TEST, "Шта најбрже поправи расположење после тешког дана?"),
        QuizQuestionItem("l_9", QuizMode.LJUBAVNI_TEST, "Који је омиљени заједнички ритуал пред спавање?"),
        QuizQuestionItem("l_10", QuizMode.LJUBAVNI_TEST, "Који град бисте први посетили поново?"),
        QuizQuestionItem("l_11", QuizMode.LJUBAVNI_TEST, "Ко је бољи возач или навигатор на путу?"),
        QuizQuestionItem("l_12", QuizMode.LJUBAVNI_TEST, "Који је најчешћи интерни шаљиви надимак?"),

        // ДРАГИ ДНЕВНИЧЕ (20 pitanja po partiji)
        QuizQuestionItem("d_1", QuizMode.DRAGI_DNEVNICE, "Који је био најлепши заједнички тренутак ове године?"),
        QuizQuestionItem("d_2", QuizMode.DRAGI_DNEVNICE, "Шта највише цениш код партнера кад је тешко?"),
        QuizQuestionItem("d_3", QuizMode.DRAGI_DNEVNICE, "Које је омиљено место за шетњу?"),
        QuizQuestionItem("d_4", QuizMode.DRAGI_DNEVNICE, "Који је највећи страх ове особе?"),
        QuizQuestionItem("d_5", QuizMode.DRAGI_DNEVNICE, "Шта бисте променили у свакодневној рутини?"),
        QuizQuestionItem("d_6", QuizMode.DRAGI_DNEVNICE, "Који је омиљени музички извођач?"),
        QuizQuestionItem("d_7", QuizMode.DRAGI_DNEVNICE, "Како изгледа идеална недеља код куће?"),
        QuizQuestionItem("d_8", QuizMode.DRAGI_DNEVNICE, "Који је најбољи савет који сте добили једно од другог?"),
        QuizQuestionItem("d_9", QuizMode.DRAGI_DNEVNICE, "Шта вас је највише насмејало у последњих месец дана?"),
        QuizQuestionItem("d_10", QuizMode.DRAGI_DNEVNICE, "Који је омиљени доручак викендом?"),
        QuizQuestionItem("d_11", QuizMode.DRAGI_DNEVNICE, "Која је најлуђа идеја за путовање?"),
        QuizQuestionItem("d_12", QuizMode.DRAGI_DNEVNICE, "Шта особа увек наручује кад нема идеју шта да једе?"),
        QuizQuestionItem("d_13", QuizMode.DRAGI_DNEVNICE, "Која је омиљена сезона за одмор?"),
        QuizQuestionItem("d_14", QuizMode.DRAGI_DNEVNICE, "Који је најдражи детаљ из заједничког живота?"),
        QuizQuestionItem("d_15", QuizMode.DRAGI_DNEVNICE, "Како партнер реагује када је гладан?"),
        QuizQuestionItem("d_16", QuizMode.DRAGI_DNEVNICE, "Који је омиљени филмски жанр?"),
        QuizQuestionItem("d_17", QuizMode.DRAGI_DNEVNICE, "Шта би био заједнички хоби за наредну годину?"),
        QuizQuestionItem("d_18", QuizMode.DRAGI_DNEVNICE, "Која је најчешћа реченица коју изговарате?"),
        QuizQuestionItem("d_19", QuizMode.DRAGI_DNEVNICE, "Који је омиљени мирис (парфем, храна, природа)?"),
        QuizQuestionItem("d_20", QuizMode.DRAGI_DNEVNICE, "Шта вас највише зближи после свађе?"),
        QuizQuestionItem("d_21", QuizMode.DRAGI_DNEVNICE, "Који је омиљени десерт из ресторана?"),
        QuizQuestionItem("d_22", QuizMode.DRAGI_DNEVNICE, "Који је први утисак био кад сте се упознали?")
    )

    fun questionsForMode(mode: QuizMode): List<QuizQuestionItem> =
        allQuestions.filter { it.mode == mode }

    fun findById(id: String): QuizQuestionItem? =
        allQuestions.firstOrNull { it.id == id }

    fun pickRandomQuestions(mode: QuizMode, count: Int = mode.questionCount): List<QuizQuestionItem> {
        val pool = questionsForMode(mode)
        if (pool.size <= count) return pool.shuffled()
        return pool.shuffled().take(count)
    }
}