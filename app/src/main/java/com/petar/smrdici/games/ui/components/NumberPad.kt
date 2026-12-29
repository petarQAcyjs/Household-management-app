package com.petar.smrdici.games.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

@Composable
fun NumberPad(
    numbers: List<Int>,
    onNumberClick: (Int) -> Unit,
    onEraseClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val haptic = LocalHapticFeedback.current
    val spacing = 8.dp
    val buttonHeight = 60.dp

    // Za 9 brojeva: prvi red 5 (1-5), drugi red 4 (6-9) + brisanje
    // Za 6 brojeva: prvi red 3, drugi red 3 + brisanje
    // Za 4 broja: sve u jednom redu + brisanje
    val firstRowCount = when (numbers.size) {
        9 -> 5
        6 -> 3
        else -> numbers.size
    }

    val firstRow = numbers.take(firstRowCount)
    val secondRow = numbers.drop(firstRowCount)

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(spacing)
    ) {
        // Prvi red
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(spacing)
        ) {
            firstRow.forEach { number ->
                NumberPadButton(
                    number = number,
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNumberClick(number)
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight)
                )
            }
            if (secondRow.isEmpty()) {
                ErasePadButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEraseClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight)
                )
            }
        }

        // Drugi red (za 6x6 i 9x9)
        if (secondRow.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(spacing)
            ) {
                secondRow.forEach { number ->
                    NumberPadButton(
                        number = number,
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onNumberClick(number)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .height(buttonHeight)
                    )
                }
                ErasePadButton(
                    onClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onEraseClick()
                    },
                    modifier = Modifier
                        .weight(1f)
                        .height(buttonHeight)
                )
            }
        }
    }
}

@Composable
private fun NumberPadButton(
    number: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Text(
                text = number.toString(),
                fontSize = 26.sp,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun ErasePadButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Obriši",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(26.dp)
            )
        }
    }
}