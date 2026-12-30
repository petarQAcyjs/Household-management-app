package com.petar.smrdici.games.ui.sudoku

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.petar.smrdici.games.engine.sudoku.KillerCage
import com.petar.smrdici.games.engine.sudoku.SudokuGameState

@Composable
fun SudokuBoard(
    state: SudokuGameState,
    selectedCell: Pair<Int, Int>?,
    onCellClick: (Int, Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val size = state.config.size
    val blockRows = state.config.blockRows
    val blockCols = state.config.blockCols
    val selectedValue = selectedCell?.let { (r, c) -> state.cells[r][c].value } ?: 0

    val cellToCage = remember(state.cages) {
        val map = mutableMapOf<Pair<Int, Int>, KillerCage>()
        state.cages.forEach { cage ->
            cage.cells.forEach { map[it] = cage }
        }
        map
    }
    val cageLabelCells = remember(state.cages) {
        state.cages.associate { cage ->
            val topLeft = cage.cells.minWith(compareBy({ it.first }, { it.second }))
            topLeft to cage.sum
        }
    }

    val colorScheme = MaterialTheme.colorScheme
    val gridLineColor = colorScheme.onSurface.copy(alpha = 0.25f)
    val boldLineColor = colorScheme.onSurface.copy(alpha = 0.85f)
    val cageLineColor = colorScheme.primary.copy(alpha = 0.75f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .border(2.dp, boldLineColor)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            for (r in 0 until size) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                ) {
                    for (c in 0 until size) {
                        val cell = state.cells[r][c]
                        val isSelected = selectedCell == (r to c)
                        val isSameRowOrCol = selectedCell != null &&
                                (selectedCell.first == r || selectedCell.second == c)
                        val isSameValue = selectedValue != 0 && cell.value == selectedValue

                        val bgColor = when {
                            isSelected -> colorScheme.primaryContainer
                            isSameValue -> colorScheme.secondaryContainer.copy(alpha = 0.85f)
                            isSameRowOrCol -> colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            else -> colorScheme.surface
                        }

                        val textColor = when {
                            cell.isError -> colorScheme.error
                            cell.isFixed -> colorScheme.onSurface
                            else -> colorScheme.primary
                        }

                        val cage = cellToCage[r to c]
                        val topSame = cage != null && cellToCage[(r - 1) to c]?.id == cage.id
                        val bottomSame = cage != null && cellToCage[(r + 1) to c]?.id == cage.id
                        val leftSame = cage != null && cellToCage[r to (c - 1)]?.id == cage.id
                        val rightSame = cage != null && cellToCage[r to (c + 1)]?.id == cage.id

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .background(bgColor)
                                .clickable { onCellClick(r, c) }
                        ) {
                            // Linije mreže + Killer kavez
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                val w = this.size.width
                                val h = this.size.height

                                // Desna i donja linija ćelije / bloka
                                if (c < size - 1) {
                                    val isBlockEdge = (c + 1) % blockCols == 0
                                    drawLine(
                                        color = if (isBlockEdge) boldLineColor else gridLineColor,
                                        start = Offset(w, 0f),
                                        end = Offset(w, h),
                                        strokeWidth = if (isBlockEdge) 3f else 1f
                                    )
                                }
                                if (r < size - 1) {
                                    val isBlockEdge = (r + 1) % blockRows == 0
                                    drawLine(
                                        color = if (isBlockEdge) boldLineColor else gridLineColor,
                                        start = Offset(0f, h),
                                        end = Offset(w, h),
                                        strokeWidth = if (isBlockEdge) 3f else 1f
                                    )
                                }

                                // Killer Sudoku isprekidane granice kaveza
                                if (state.config.isKiller && cage != null) {
                                    val inset = 4f
                                    val dash = PathEffect.dashPathEffect(floatArrayOf(6f, 5f), 0f)
                                    if (!topSame) {
                                        drawLine(cageLineColor, Offset(inset, inset), Offset(w - inset, inset), 2f, pathEffect = dash)
                                    }
                                    if (!bottomSame) {
                                        drawLine(cageLineColor, Offset(inset, h - inset), Offset(w - inset, h - inset), 2f, pathEffect = dash)
                                    }
                                    if (!leftSame) {
                                        drawLine(cageLineColor, Offset(inset, inset), Offset(inset, h - inset), 2f, pathEffect = dash)
                                    }
                                    if (!rightSame) {
                                        drawLine(cageLineColor, Offset(w - inset, inset), Offset(w - inset, h - inset), 2f, pathEffect = dash)
                                    }
                                }
                            }

                            // Mali broj (zbir kaveza) u gornjem levom uglu
                            val cageSum = cageLabelCells[r to c]
                            if (state.config.isKiller && cageSum != null) {
                                Text(
                                    text = cageSum.toString(),
                                    fontSize = 11.5.sp,
                                    lineHeight = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = colorScheme.primary,
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(start = 3.dp, top = 2.dp)
                                )
                            }

                            // Glavni broj ili pencil marks (beleške)
                            if (cell.value != 0) {
                                Text(
                                    text = cell.value.toString(),
                                    fontSize = when (size) {
                                        4 -> 28.sp
                                        6 -> 22.sp
                                        else -> 18.sp
                                    },
                                    fontWeight = if (cell.isFixed) FontWeight.Bold else FontWeight.Medium,
                                    color = textColor,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            } else if (cell.notes.isNotEmpty()) {
                                Text(
                                    text = cell.notes.sorted().joinToString(" "),
                                    fontSize = 8.sp,
                                    lineHeight = 9.sp,
                                    color = colorScheme.onSurfaceVariant,
                                    modifier = Modifier
                                        .align(Alignment.BottomCenter)
                                        .padding(bottom = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}