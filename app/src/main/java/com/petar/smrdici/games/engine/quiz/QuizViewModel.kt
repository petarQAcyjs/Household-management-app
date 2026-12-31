package com.petar.smrdici.games.engine.quiz

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.milliseconds

data class QuizUiState(
    val isLoading: Boolean = false,
    val errorMessage: String? = null,
    val currentUid: String? = null,
    val partnerUid: String? = null,
    val playerNamesByUid: Map<String, String> = emptyMap(),
    val selectedMode: QuizMode = QuizMode.MUVANJE,
    val session: QuizSessionDocument? = null,
    val resumePrompt: QuizResumePrompt? = null,
    val pendingModeForNewSession: QuizMode? = null,
    val currentQuestionIndex: Int = 0,
    val aboutSelfInput: String = "",
    val aboutPartnerInput: String = "",
    val remainingSeconds: Int = QuizPlayerFallback.ANSWER_TIMEOUT_SECONDS,
    val isTimedOut: Boolean = false,
    val showHeartsAnimation: Boolean = false,
    val showSadToPleadAnimation: Boolean = false,
    val showHourglassShake: Boolean = false,
    val hapticTriggerCount: Int = 0
)

class QuizViewModel(
    private val repository: QuizRepository = QuizRepository(),
    private val identityResolver: PartnerIdentityResolver = PartnerIdentityResolver()
) : ViewModel() {

    private val _uiState = MutableStateFlow(QuizUiState())
    val uiState: StateFlow<QuizUiState> = _uiState.asStateFlow()

    private var timerJob: Job? = null
    private var lastSubmittedQuestionId: String? = null

    init {
        observeIdentityAndSession()
    }

    private fun observeIdentityAndSession() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            identityResolver.resolveParticipants()
                .onSuccess { participants ->
                    val names = buildMap {
                        put(participants.currentUser.uid, participants.currentUser.displayName)
                        participants.partner?.let { put(it.uid, it.displayName) }
                    }
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            currentUid = participants.currentUser.uid,
                            partnerUid = participants.partner?.uid,
                            playerNamesByUid = names
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(
                            isLoading = false,
                            errorMessage = e.message ?: "Грешка при учитавању корисника."
                        )
                    }
                }

            repository.observeActiveSession().collectLatest { doc ->
                handleSessionUpdate(doc)
            }
        }
    }

    private fun handleSessionUpdate(doc: QuizSessionDocument?) {
        val currentState = _uiState.value
        val currentUid = currentState.currentUid

        if (doc == null) {
            timerJob?.cancel()
            _uiState.update {
                it.copy(
                    session = null,
                    resumePrompt = null,
                    currentQuestionIndex = 0,
                    aboutSelfInput = "",
                    aboutPartnerInput = "",
                    isTimedOut = false
                )
            }
            return
        }

        val mode = QuizMode.fromId(doc.modeId) ?: QuizMode.MUVANJE
        val myAnswers = currentUid?.let { doc.answers[it] }.orEmpty()
        val firstUnansweredIndex = doc.questionIds.indexOfFirst { qId ->
            val ans = myAnswers[qId]
            ans == null || (ans.aboutSelf.isBlank() && ans.aboutPartner.isBlank())
        }.let { if (it == -1) (doc.questionIds.size - 1).coerceAtLeast(0) else it }

        val questionChanged = currentState.session?.sessionId != doc.sessionId ||
                doc.questionIds.getOrNull(firstUnansweredIndex) != lastSubmittedQuestionId

        _uiState.update {
            it.copy(
                session = doc,
                selectedMode = mode,
                currentQuestionIndex = if (doc.status == "REVIEWING") doc.reviewQuestionIndex else firstUnansweredIndex
            )
        }

        if (doc.status == "ANSWERING" && questionChanged) {
            val qId = doc.questionIds.getOrNull(firstUnansweredIndex)
            val existing = qId?.let { myAnswers[it] }
            _uiState.update {
                it.copy(
                    aboutSelfInput = existing?.aboutSelf.orEmpty(),
                    aboutPartnerInput = existing?.aboutPartner.orEmpty(),
                    isTimedOut = existing?.timedOutSelf == true || existing?.timedOutPartner == true
                )
            }
            startTimerForCurrentQuestion()
        } else if (doc.status != "ANSWERING") {
            timerJob?.cancel()
        }
    }

    fun onModeSelected(mode: QuizMode) {
        viewModelScope.launch {
            _uiState.update { it.copy(selectedMode = mode, errorMessage = null) }
            val existing = repository.getActiveSession().getOrNull()
            val hasUnfinishedProgress = existing != null && existing.status != "COMPLETED"

            if (hasUnfinishedProgress) {
                val parsedMode = QuizMode.fromId(existing.modeId) ?: mode
                val currentUid = _uiState.value.currentUid
                val answeredCount = currentUid?.let { existing.answers[it]?.size } ?: 0
                val questionNumber = (answeredCount + 1).coerceAtMost(existing.questionIds.size.coerceAtLeast(1))

                _uiState.update {
                    it.copy(
                        pendingModeForNewSession = mode,
                        resumePrompt = QuizResumePrompt(
                            existingSessionId = existing.sessionId,
                            mode = parsedMode,
                            currentQuestionNumber = questionNumber,
                            totalQuestions = existing.questionIds.size,
                            updatedAtMillis = existing.createdAt?.toDate()?.time ?: 0L
                        )
                    )
                }
            } else {
                startNewSession(mode)
            }
        }
    }

    fun resumeExistingSession() {
        _uiState.update { it.copy(resumePrompt = null, pendingModeForNewSession = null) }
    }

    fun confirmStartNewSession() {
        val mode = _uiState.value.pendingModeForNewSession ?: _uiState.value.selectedMode
        _uiState.update { it.copy(resumePrompt = null, pendingModeForNewSession = null) }
        startNewSession(mode)
    }

    fun dismissResumePrompt() {
        _uiState.update { it.copy(resumePrompt = null, pendingModeForNewSession = null) }
    }

    fun startNewSession(mode: QuizMode) {
        val currentUid = _uiState.value.currentUid ?: return
        val partnerUid = _uiState.value.partnerUid.orEmpty()
        val questions = QuizQuestionsBank.pickRandomQuestions(mode)

        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true, errorMessage = null) }
            lastSubmittedQuestionId = null
            repository.createFreshSession(
                modeId = mode.id,
                createdByUid = currentUid,
                partnerUid = partnerUid,
                questionIds = questions.map { it.id },
                deleteExistingFirst = true
            ).onSuccess { created ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        session = created,
                        currentQuestionIndex = 0,
                        aboutSelfInput = "",
                        aboutPartnerInput = "",
                        isTimedOut = false,
                        showHeartsAnimation = false,
                        showSadToPleadAnimation = false,
                        showHourglassShake = false
                    )
                }
                startTimerForCurrentQuestion()
            }.onFailure { e ->
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        errorMessage = e.message ?: "Није успело покретање нове партије."
                    )
                }
            }
        }
    }

    fun onAboutSelfChanged(value: String) {
        if (_uiState.value.isTimedOut) return
        _uiState.update { it.copy(aboutSelfInput = value) }
    }

    fun onAboutPartnerChanged(value: String) {
        if (_uiState.value.isTimedOut) return
        _uiState.update { it.copy(aboutPartnerInput = value) }
    }

    fun submitCurrentAnswer(timedOut: Boolean = false) {
        val state = _uiState.value
        val session = state.session ?: return
        val uid = state.currentUid ?: return
        val questionId = session.questionIds.getOrNull(state.currentQuestionIndex) ?: return

        timerJob?.cancel()
        lastSubmittedQuestionId = questionId

        val selfText = if (timedOut && state.aboutSelfInput.isBlank()) {
            QuizPlayerFallback.SKIPPED_ANSWER_TEXT
        } else {
            state.aboutSelfInput.trim().ifEmpty {
                if (timedOut) QuizPlayerFallback.SKIPPED_ANSWER_TEXT else ""
            }
        }

        val partnerText = if (timedOut && state.aboutPartnerInput.isBlank()) {
            QuizPlayerFallback.SKIPPED_ANSWER_TEXT
        } else {
            state.aboutPartnerInput.trim().ifEmpty {
                if (timedOut) QuizPlayerFallback.SKIPPED_ANSWER_TEXT else ""
            }
        }

        val payload = QuizAnswerPayload(
            aboutSelf = selfText,
            aboutPartner = partnerText,
            timedOutSelf = timedOut && state.aboutSelfInput.isBlank(),
            timedOutPartner = timedOut && state.aboutPartnerInput.isBlank()
        )

        viewModelScope.launch {
            repository.saveAnswer(session.sessionId, uid, questionId, payload)
                .onSuccess {
                    val updatedAnswers = session.answers.toMutableMap().apply {
                        val userMap = (this[uid] ?: emptyMap()).toMutableMap()
                        userMap[questionId] = payload
                        this[uid] = userMap
                    }
                    val bothFinishedAll = session.questionIds.isNotEmpty() &&
                            session.playerUidsOrFallback(uid, state.partnerUid).all { playerId ->
                                val map = updatedAnswers[playerId].orEmpty()
                                session.questionIds.all { id -> map[id] != null }
                            }

                    if (bothFinishedAll && session.status == "ANSWERING") {
                        repository.moveSessionToReviewing(session.sessionId)
                    }

                    _uiState.update {
                        it.copy(
                            aboutSelfInput = "",
                            aboutPartnerInput = "",
                            isTimedOut = false,
                            showHourglassShake = timedOut,
                            hapticTriggerCount = if (timedOut) it.hapticTriggerCount + 1 else it.hapticTriggerCount
                        )
                    }
                }
                .onFailure { e ->
                    _uiState.update {
                        it.copy(errorMessage = e.message ?: "Грешка при чувању одговора.")
                    }
                }
        }
    }

    fun onJudgeDecision(questionId: String, decisionKey: String, accepted: Boolean) {
        val state = _uiState.value
        val session = state.session ?: return
        val currentUid = state.currentUid ?: return
        val judgeUid = session.firstJudgePerQuestion[questionId]
        if (judgeUid != null && judgeUid != currentUid) return

        viewModelScope.launch {
            repository.saveReviewDecision(session.sessionId, questionId, decisionKey, accepted)
                .onSuccess {
                    _uiState.update {
                        it.copy(
                            showHeartsAnimation = accepted,
                            showSadToPleadAnimation = !accepted,
                            hapticTriggerCount = it.hapticTriggerCount + 1
                        )
                    }
                }
        }
    }

    fun advanceReviewStep() {
        val state = _uiState.value
        val session = state.session ?: return
        val currentUid = state.currentUid ?: return
        val questionId = session.questionIds.getOrNull(session.reviewQuestionIndex) ?: return
        val judgeUid = session.firstJudgePerQuestion[questionId]
        if (judgeUid != null && judgeUid != currentUid) return

        val nextStep = session.reviewStep + 1
        val (nextQIndex, finalStep, nextStatus) = if (nextStep < 2) {
            Triple(session.reviewQuestionIndex, nextStep, "REVIEWING")
        } else if (session.reviewQuestionIndex + 1 < session.questionIds.size) {
            Triple(session.reviewQuestionIndex + 1, 0, "REVIEWING")
        } else {
            Triple(session.reviewQuestionIndex, 1, "COMPLETED")
        }

        viewModelScope.launch {
            _uiState.update {
                it.copy(
                    showHeartsAnimation = false,
                    showSadToPleadAnimation = false
                )
            }
            repository.updateReviewProgress(
                sessionId = session.sessionId,
                reviewQuestionIndex = nextQIndex,
                reviewStep = finalStep,
                status = nextStatus
            )
        }
    }

    fun clearAnimations() {
        _uiState.update {
            it.copy(
                showHeartsAnimation = false,
                showSadToPleadAnimation = false,
                showHourglassShake = false
            )
        }
    }

    private fun startTimerForCurrentQuestion() {
        timerJob?.cancel()
        _uiState.update {
            it.copy(
                remainingSeconds = QuizPlayerFallback.ANSWER_TIMEOUT_SECONDS,
                isTimedOut = false,
                showHourglassShake = false
            )
        }
        timerJob = viewModelScope.launch {
            for (sec in QuizPlayerFallback.ANSWER_TIMEOUT_SECONDS downTo 1) {
                _uiState.update { it.copy(remainingSeconds = sec) }
                delay(1000L.milliseconds)
            }
            _uiState.update {
                it.copy(
                    remainingSeconds = 0,
                    isTimedOut = true,
                    showHourglassShake = true,
                    hapticTriggerCount = it.hapticTriggerCount + 1
                )
            }
            submitCurrentAnswer(timedOut = true)
        }
    }

    private fun QuizSessionDocument.playerUidsOrFallback(
        currentUid: String,
        partnerUid: String?
    ): List<String> {
        val fromAnswers = answers.keys.toList()
        if (fromAnswers.size >= 2) return fromAnswers
        return listOfNotNull(currentUid, partnerUid).distinct()
    }
}