package com.petar.smrdici.games.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.petar.smrdici.games.engine.quiz.QuizMode
import com.petar.smrdici.games.engine.quiz.QuizResumePrompt
import com.petar.smrdici.games.engine.quiz.QuizUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizSetupScreen(
    uiState: QuizUiState,
    onBack: () -> Unit,
    onSelectMode: (QuizMode) -> Unit,
    onResumeExisting: () -> Unit,
    onConfirmStartNew: () -> Unit,
    onDismissResumePrompt: () -> Unit
) {
    val prompt: QuizResumePrompt? = uiState.resumePrompt

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Колико се знамо") },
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
                text = "Изаберите мод игре",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Сваки одговор има тајмер од 30 секунди. На крају следи преглед и „Признај!“.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(4.dp))

            QuizMode.entries.forEach { mode ->
                val isSelected = uiState.selectedMode == mode
                Card(
                    onClick = { onSelectMode(mode) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(
                        containerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                        }
                    )
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = mode.titleCyrillic,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = "${mode.questionCount} питања",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text(
                            text = "Покрени",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            uiState.errorMessage?.let { err ->
                Text(
                    text = err,
                    color = MaterialTheme.colorScheme.error,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        if (prompt != null) {
            AlertDialog(
                onDismissRequest = onDismissResumePrompt,
                title = { Text("Незавршена партија") },
                text = {
                    Text(
                        "Имате започет мод „${prompt.mode.titleCyrillic}“ " +
                                "(питање ${prompt.currentQuestionNumber}/${prompt.totalQuestions}). " +
                                "Да ли желите да наставите претходну сесију или да започнете нову?"
                    )
                },
                confirmButton = {
                    TextButton(onClick = onResumeExisting) {
                        Text("Настави")
                    }
                },
                dismissButton = {
                    TextButton(onClick = onConfirmStartNew) {
                        Text("Нова партија")
                    }
                }
            )
        }
    }
}