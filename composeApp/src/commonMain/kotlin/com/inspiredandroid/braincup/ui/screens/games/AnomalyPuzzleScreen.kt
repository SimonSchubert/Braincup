package com.inspiredandroid.braincup.ui.screens.games

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import braincup.composeapp.generated.resources.*
import braincup.composeapp.generated.resources.Res
import braincup.composeapp.generated.resources.anomaly_demo_title
import com.inspiredandroid.braincup.app.*
import com.inspiredandroid.braincup.games.tools.Figure
import com.inspiredandroid.braincup.games.tools.GameColor
import com.inspiredandroid.braincup.games.tools.Shape
import com.inspiredandroid.braincup.ui.components.*
import com.inspiredandroid.braincup.ui.components.LocalIsCompactHeight
import com.inspiredandroid.braincup.ui.components.LocalIsRoomyHeight
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun AnomalyPuzzleContent(
    uiState: AnomalyPuzzleUiState,
    onAnswer: (String) -> Unit,
) {
    val cellMax = if (LocalIsRoomyHeight.current) 100.dp else 80.dp
    if (!LocalIsCompactHeight.current) {
        Text(
            text = stringResource(Res.string.anomaly_demo_title),
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 24.dp),
        )
        Spacer(Modifier.height(16.dp))
    }
    Column(
        modifier = Modifier
            .padding(horizontal = 24.dp)
            .widthIn(max = cellMax * uiState.columnsPerRow),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        uiState.rows.forEachIndexed { y, cells ->
            Row {
                cells.forEachIndexed { x, cell ->
                    val index = y * uiState.columnsPerRow + x
                    FigureCellContent(
                        cell = cell,
                        onClick = { onAnswer("${index + 1}") },
                        modifier = Modifier.weight(1f).aspectRatio(1f).padding(6.dp),
                    )
                }
            }
        }
    }
}

@DevicePreviews
@Composable
private fun AnomalyPuzzleContentPreview() {
    val fig = Figure(Shape.SQUARE, GameColor.BLUE)
    GamePreviewHost {
        AnomalyPuzzleContent(
            uiState = AnomalyPuzzleUiState(
                rows = persistentListOf(
                    persistentListOf(FigureCell(fig), FigureCell(fig), FigureCell(fig)),
                    persistentListOf(FigureCell(fig), FigureCell(Figure(Shape.CIRCLE, GameColor.RED)), FigureCell(fig)),
                    persistentListOf(FigureCell(fig), FigureCell(fig), FigureCell(fig)),
                ),
                columnsPerRow = 3,
            ),
            onAnswer = {},
        )
    }
}
