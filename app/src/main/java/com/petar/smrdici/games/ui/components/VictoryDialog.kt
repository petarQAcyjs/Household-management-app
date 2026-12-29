package com.petar.smrdici.games.ui.components

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable

@Composable
fun VictoryDialog(
    gameTitle: String,
    message: String = "Uspešno si završio partiju!",
    onNewGame: () -> Unit,
    onBackToHub: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onBackToHub,
        title = { Text("Pobeda — $gameTitle") },
        text = { Text(message) },
        confirmButton = {
            Button(onClick = onNewGame) {
                Text("Nova partija")
            }
        },
        dismissButton = {
            TextButton(onClick = onBackToHub) {
                Text("Nazad na listu")
            }
        }
    )
}