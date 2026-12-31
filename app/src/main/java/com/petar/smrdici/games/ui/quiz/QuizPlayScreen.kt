package com.petar.smrdici.games.ui.quiz

import android.view.HapticFeedbackConstants
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petar.smrdici.games.engine.quiz.QuizPlayerFallback
import com.petar.smrdici.games.engine.quiz.QuizQuestionsBank
import com.petar.smrdici.games.engine.quiz.QuizUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizPlayScreen(
    uiState: QuizUiState,
    onBack: () -> Unit,
    onAboutSelfChanged: (String) -> Unit,
    onAboutPartnerChanged: (String) -> Unit,
    onSubmitAnswer: () -> Unit
) {
    val view = LocalView.current
    val session = uiState.session
    val questionIds = session?.questionIds.orEmpty()
    val total = questionIds.size.coerceAtLeast(1)
    val currentIndex = uiState.currentQuestionIndex.coerceIn(0, (questionIds.size - 1).coerceAtLeast(0))
    val question = questionIds.getOrNull(currentIndex)?.let { QuizQuestionsBank.findById(it) }

    val partnerName = uiState.partnerUid?.let { uiState.playerNamesByUid[it] } ?: "Партнер"

    LaunchedEffect(uiState.hapticTriggerCount) {
        if (uiState.hapticTriggerCount > 0) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    val shakeTransition = rememberInfiniteTransition(label = "hourglass_shake")
    val hourglassRotation by shakeTransition.animateFloat(
        initialValue = -14f,
        targetValue = 14f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 140),
            repeatMode = RepeatMode.Reverse
        ),
        label = "hourglass_rotation"
    )

    val progress = (uiState.remainingSeconds.toFloat() / QuizPlayerFallback.ANSWER_TIMEOUT_SECONDS.toFloat())
        .coerceIn(0f, 1f)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Питање ${currentIndex + 1}/$total") },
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
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = "⏳",
                        fontSize = 24.sp,
                        modifier = Modifier.graphicsLayer {
                            rotationZ = if (uiState.showHourglassShake || uiState.remainingSeconds <= 5) {
                                hourglassRotation
                            } else {
                                0f
                            }
                        }
                    )
                    Text(
                        text = "${uiState.remainingSeconds}s",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = if (uiState.remainingSeconds <= 5) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        }
                    )
                }

                if (uiState.isTimedOut) {
                    Text(
                        text = "Време је истекло!",
                        color = MaterialTheme.colorScheme.error,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Text(
                    text = question?.textCyrillic ?: "Учитавање питања...",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(18.dp)
                )
            }

            OutlinedTextField(
                value = uiState.aboutSelfInput,
                onValueChange = onAboutSelfChanged,
                label = { Text("Мој одговор (за мене)") },
                enabled = !uiState.isTimedOut,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            OutlinedTextField(
                value = uiState.aboutPartnerInput,
                onValueChange = onAboutPartnerChanged,
                label = { Text("Предвиђање за $partnerName") },
                enabled = !uiState.isTimedOut,
                modifier = Modifier.fillMaxWidth(),
                singleLine = true
            )

            Button(
                onClick = onSubmitAnswer,
                enabled = !uiState.isTimedOut &&
                        (uiState.aboutSelfInput.isNotBlank() || uiState.aboutPartnerInput.isNotBlank()),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text("Сачувај одговор")
            }
        }
    }
}