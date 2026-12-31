package com.petar.smrdici.games.ui.quiz

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petar.smrdici.games.engine.quiz.QuizMatcher
import com.petar.smrdici.games.engine.quiz.QuizPlayerAnswer
import com.petar.smrdici.games.engine.quiz.QuizQuestionsBank
import com.petar.smrdici.games.engine.quiz.QuizUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizReviewScreen(
    uiState: QuizUiState,
    onBack: () -> Unit,
    onJudgeAccept: (questionId: String, decisionKey: String) -> Unit,
    onNextStep: () -> Unit
) {
    val session = uiState.session ?: return
    val currentUid = uiState.currentUid.orEmpty()
    val partnerUid = uiState.partnerUid.orEmpty()

    val qIndex = session.reviewQuestionIndex.coerceIn(0, (session.questionIds.size - 1).coerceAtLeast(0))
    val questionId = session.questionIds.getOrNull(qIndex).orEmpty()
    val question = QuizQuestionsBank.findById(questionId)

    val step = session.reviewStep
    // Korak 0: moj pogodak o partneru vs partnerov odgovor o sebi
    // Korak 1: partnerov pogodak o meni vs moj odgovor o sebi
    val (guesserUid, subjectUid, guessText, truthText, decisionKey) = if (step == 0) {
        val guess = session.answers[currentUid]?.get(questionId)?.aboutPartner.orEmpty()
        val truth = session.answers[partnerUid]?.get(questionId)?.aboutSelf.orEmpty()
        ReviewPair(currentUid, partnerUid, guess, truth, "guess_${currentUid}_for_${partnerUid}")
    } else {
        val guess = session.answers[partnerUid]?.get(questionId)?.aboutPartner.orEmpty()
        val truth = session.answers[currentUid]?.get(questionId)?.aboutSelf.orEmpty()
        ReviewPair(partnerUid, currentUid, guess, truth, "guess_${partnerUid}_for_${currentUid}")
    }

    val autoMatched = QuizMatcher.areAnswersAutoMatched(
        answerA = QuizPlayerAnswer(rawText = guessText),
        answerB = QuizPlayerAnswer(rawText = truthText)
    )
    val acceptedByJudge = session.reviewDecisions[questionId]?.get(decisionKey) == true
    val isMatch = autoMatched || acceptedByJudge

    val judgeUid = session.firstJudgePerQuestion[questionId]
    val canJudge = judgeUid == null || judgeUid == currentUid
    val isSubject = currentUid == subjectUid

    val sadOffsetY by animateDpAsState(
        targetValue = if (!isMatch) 56.dp else 0.dp,
        animationSpec = tween(durationMillis = 550),
        label = "sad_drop"
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Преглед ${qIndex + 1}/${session.questionIds.size}") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Назад"
                        )
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = question?.textCyrillic.orEmpty(),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "Предвиђање (${uiState.playerNamesByUid[guesserUid] ?: "Играч"}): $guessText",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Text(
                        text = "Стварни одговор (${uiState.playerNamesByUid[subjectUid] ?: "Особа"}): $truthText",
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(120.dp),
                contentAlignment = Alignment.Center
            ) {
                if (isMatch) {
                    Text("❤️  💖  ❤️", fontSize = 36.sp)
                } else {
                    Text(
                        text = if (sadOffsetY >= 40.dp) "🥺?" else "😢",
                        fontSize = 40.sp,
                        modifier = Modifier.offset(y = sadOffsetY)
                    )
                }
            }

            if (!isMatch && isSubject) {
                OutlinedButton(
                    onClick = { onJudgeAccept(questionId, decisionKey) },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Признај!")
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onNextStep,
                    enabled = canJudge,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(if (canJudge) "Даље" else "Чека се судија...")
                }
            }
        }
    }
}

private data class ReviewPair(
    val guesserUid: String,
    val subjectUid: String,
    val guessText: String,
    val truthText: String,
    val decisionKey: String
)