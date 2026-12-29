package com.petar.smrdici.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import com.petar.smrdici.BuildConfig
import com.petar.smrdici.update.UpdateUiState
import java.io.File
import kotlin.math.roundToInt

@Composable
fun AppUpdateDialog(
    state: UpdateUiState,
    onStartDownload: () -> Unit,
    onRequestInstallPermission: () -> Unit,
    onInstallApk: (File) -> Unit,
    onDismiss: () -> Unit
) {
    if (state is UpdateUiState.Idle) return

    val info = when (state) {
        is UpdateUiState.Available -> state.info
        is UpdateUiState.Downloading -> state.info
        is UpdateUiState.NeedsInstallPermission -> state.info
        is UpdateUiState.ReadyToInstall -> state.info
        is UpdateUiState.Error -> state.info
        UpdateUiState.Idle -> return
    }

    val canDismiss = !info.forceUpdate

    AlertDialog(
        onDismissRequest = {
            if (canDismiss) onDismiss()
        },
        properties = DialogProperties(
            dismissOnBackPress = canDismiss,
            dismissOnClickOutside = canDismiss
        ),
        title = {
            Text(
                text = "Доступна је нова верзија (${info.latestVersionName})",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = "Тренутна верзија: ${BuildConfig.VERSION_NAME} → Нова: ${info.latestVersionName}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (info.releaseNotes.isNotBlank()) {
                    Text(
                        text = info.releaseNotes,
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                when (state) {
                    is UpdateUiState.Downloading -> {
                        if (state.progress >= 0f) {
                            LinearProgressIndicator(
                                progress = { state.progress },
                                modifier = Modifier.fillMaxWidth()
                            )
                            Text(
                                text = "Преузимање: ${(state.progress * 100).roundToInt()}%",
                                style = MaterialTheme.typography.labelMedium
                            )
                        } else {
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            Text(
                                text = "Преузимање нове верзије...",
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                    }

                    is UpdateUiState.NeedsInstallPermission -> {
                        Text(
                            text = "Да би се инсталација покренула, у следећем кораку укључите „Дозволи из овог извора“ и вратите се назад.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    is UpdateUiState.ReadyToInstall -> {
                        Text(
                            text = "Ажурирање је преузето и спремно за инсталацију.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }

                    is UpdateUiState.Error -> {
                        Text(
                            text = state.message,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }

                    else -> Unit
                }
            }
        },
        confirmButton = {
            when (state) {
                is UpdateUiState.Available -> {
                    Button(onClick = onStartDownload) {
                        Text("Ажурирај")
                    }
                }

                is UpdateUiState.Downloading -> Unit

                is UpdateUiState.NeedsInstallPermission -> {
                    Button(onClick = onRequestInstallPermission) {
                        Text("Одобри инсталацију")
                    }
                }

                is UpdateUiState.ReadyToInstall -> {
                    Button(onClick = { onInstallApk(state.apkFile) }) {
                        Text("Инсталирај")
                    }
                }

                is UpdateUiState.Error -> {
                    Button(onClick = onStartDownload) {
                        Text("Покушај поново")
                    }
                }

                UpdateUiState.Idle -> Unit
            }
        },
        dismissButton = {
            if (canDismiss) {
                TextButton(onClick = onDismiss) {
                    Text(if (state is UpdateUiState.Downloading) "Откажи" else "Касније")
                }
            }
        }
    )
}
