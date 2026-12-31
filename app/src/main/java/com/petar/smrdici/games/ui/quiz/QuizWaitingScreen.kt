package com.petar.smrdici.games.ui.quiz

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.petar.smrdici.games.engine.quiz.QuizUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QuizWaitingScreen(
    uiState: QuizUiState,
    onBack: () -> Unit,
    onCancelSession: () -> Unit
) {
    val session = uiState.session
    val currentUid = uiState.currentUid.orEmpty()
    val partnerUid = uiState.partnerUid.orEmpty()

    val myName = uiState.playerNamesByUid[currentUid] ?: "Ти"
    val partnerName = uiState.playerNamesByUid[partnerUid] ?: "Партнер"

    val joinedUids = session?.joinedUids.orEmpty()
    val iAmIn = currentUid in joinedUids
    val partnerIsIn = partnerUid.isNotBlank() && partnerUid in joinedUids

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Чекање партнера") },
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
                .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(48.dp))

            Text(
                text = "Квиз почиње чим обоје уђете",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                textAlign = TextAlign.Center
            )

            Text(
                text = "Тајмер од 30 секунди се не покреће док се не повежете у истој партији.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )

            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceVariant
                )
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("$myName: ${if (iAmIn) "У соби ✓" else "Повезује се..."}")
                    Text("$partnerName: ${if (partnerIsIn) "У соби ✓" else "Још није ушао/ла ⏳"}")
                }
            }

            OutlinedButton(
                onClick = onCancelSession,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Откажи и врати се")
            }

            Button(
                onClick = onBack,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Назад на игре")
            }
        }
    }
}