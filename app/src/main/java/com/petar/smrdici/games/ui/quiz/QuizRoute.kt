package com.petar.smrdici.games.ui.quiz

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.petar.smrdici.games.engine.quiz.QuizRepository
import com.petar.smrdici.games.engine.quiz.QuizViewModel
import kotlinx.coroutines.launch

@Composable
fun QuizRoute(
    onBackToHub: () -> Unit,
    viewModel: QuizViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val session = uiState.session
    val repository = remember { QuizRepository() }
    val scope = rememberCoroutineScope()

    val currentUid = uiState.currentUid.orEmpty()
    val partnerUid = uiState.partnerUid.orEmpty()

    LaunchedEffect(session?.sessionId, session?.status, currentUid, partnerUid) {
        if (
            session != null &&
            session.status == "WAITING_FOR_PARTNER" &&
            currentUid.isNotBlank() &&
            currentUid !in session.joinedUids
        ) {
            repository.markPlayerJoined(
                sessionId = session.sessionId,
                uid = currentUid,
                partnerUid = partnerUid
            )
        }
    }

    when {
        session == null -> {
            QuizSetupScreen(
                uiState = uiState,
                onBack = onBackToHub,
                onSelectMode = viewModel::onModeSelected,
                onResumeExisting = viewModel::resumeExistingSession,
                onConfirmStartNew = viewModel::confirmStartNewSession,
                onDismissResumePrompt = viewModel::dismissResumePrompt
            )
        }

        session.status == "WAITING_FOR_PARTNER" -> {
            QuizWaitingScreen(
                uiState = uiState,
                onBack = onBackToHub,
                onCancelSession = {
                    scope.launch {
                        repository.deleteAllSessions()
                        onBackToHub()
                    }
                }
            )
        }

        session.status == "ANSWERING" -> {
            QuizPlayScreen(
                uiState = uiState,
                onBack = onBackToHub,
                onAboutSelfChanged = viewModel::onAboutSelfChanged,
                onAboutPartnerChanged = viewModel::onAboutPartnerChanged,
                onSubmitAnswer = { viewModel.submitCurrentAnswer(timedOut = false) }
            )
        }

        session.status == "REVIEWING" -> {
            QuizReviewScreen(
                uiState = uiState,
                onBack = onBackToHub,
                onJudgeAccept = { questionId, decisionKey ->
                    viewModel.onJudgeDecision(questionId, decisionKey, accepted = true)
                },
                onNextStep = viewModel::advanceReviewStep
            )
        }

        else -> {
            QuizResultScreen(
                uiState = uiState,
                onPlayAgain = { viewModel.startNewSession(uiState.selectedMode) },
                onBackToHub = onBackToHub
            )
        }
    }
}