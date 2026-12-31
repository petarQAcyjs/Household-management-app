package com.petar.smrdici.games.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.petar.smrdici.games.engine.quiz.QuizMatcher
import com.petar.smrdici.games.engine.quiz.QuizPlayerAnswer
import com.petar.smrdici.games.engine.quiz.QuizQuestionsBank
import com.petar.smrdici.games.engine.quiz.QuizUiState

@Composable
fun QuizResultScreen(
    uiState: QuizUiState,
    onPlayAgain: () -> Unit,
    onBackToHub: () -> Unit
) {
    val session = uiState.session
    val currentUid = uiState.currentUid.orEmpty()
    val partnerUid = uiState.partnerUid.orEmpty()
    val questionIds = session?.questionIds.orEmpty()

    val myName = uiState.playerNamesByUid[currentUid] ?: "Ти"
    val partnerName = uiState.playerNamesByUid[partnerUid] ?: "Партнер"

    var myScore = 0
    var partnerScore = 0
    val totalChecks = (questionIds.size * 2).coerceAtLeast(1)

    val recapItems = questionIds.map { qId ->
        val myGuess = session?.answers?.get(currentUid)?.get(qId)?.aboutPartner.orEmpty()
        val partnerTruth = session?.answers?.get(partnerUid)?.get(qId)?.aboutSelf.orEmpty()
        val myKey = "guess_${currentUid}_for_${partnerUid}"
        val myHit = QuizMatcher.areAnswersAutoMatched(
            QuizPlayerAnswer(myGuess),
            QuizPlayerAnswer(partnerTruth)
        ) || session?.reviewDecisions?.get(qId)?.get(myKey) == true

        val partnerGuess = session?.answers?.get(partnerUid)?.get(qId)?.aboutPartner.orEmpty()
        val myTruth = session?.answers?.get(currentUid)?.get(qId)?.aboutSelf.orEmpty()
        val partnerKey = "guess_${partnerUid}_for_${currentUid}"
        val partnerHit = QuizMatcher.areAnswersAutoMatched(
            QuizPlayerAnswer(partnerGuess),
            QuizPlayerAnswer(myTruth)
        ) || session?.reviewDecisions?.get(qId)?.get(partnerKey) == true

        if (myHit) myScore++
        if (partnerHit) partnerScore++

        val qText = QuizQuestionsBank.findById(qId)?.textCyrillic ?: qId
        Triple(qText, myHit, partnerHit)
    }

    val matchPercent = ((myScore + partnerScore).toFloat() / totalChecks.toFloat()).coerceIn(0f, 1f)

    Scaffold { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = "Резултати",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(
                    modifier = Modifier.padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("$myName: $myScore / ${questionIds.size}", fontWeight = FontWeight.Bold)
                    Text("$partnerName: $partnerScore / ${questionIds.size}", fontWeight = FontWeight.Bold)
                    Text("Слагање: ${(matchPercent * 100).toInt()}%")
                    LinearProgressIndicator(
                        progress = { matchPercent },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            LazyColumn(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(recapItems) { idx, (qText, myHit, partnerHit) ->
                    Card(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.padding(12.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("${idx + 1}. $qText", fontWeight = FontWeight.SemiBold)
                            Text(
                                "$myName погодио: ${if (myHit) "Да ❤️" else "Не"}  •  " +
                                        "$partnerName погодио: ${if (partnerHit) "Да ❤️" else "Не"}"
                            )
                        }
                    }
                }
            }

            Button(
                onClick = onPlayAgain,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Играј поново")
            }
            Button(
                onClick = onBackToHub,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Назад на игре")
            }
        }
    }
}