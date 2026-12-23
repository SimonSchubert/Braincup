package com.inspiredandroid.braincup.ui.screens.games

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import braincup.composeapp.generated.resources.*
import com.inspiredandroid.braincup.app.*
import com.inspiredandroid.braincup.ui.components.*
import com.inspiredandroid.braincup.ui.components.LocalIsCompactHeight
import kotlinx.collections.immutable.persistentListOf
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ColumnScope.ValueComparisonContent(
    uiState: ValueComparisonUiState,
    onAnswer: (String) -> Unit,
) {
    Text(
        text = stringResource(Res.string.game_highest_value),
        style = MaterialTheme.typography.bodyLarge,
        textAlign = TextAlign.Center,
        modifier = Modifier.align(Alignment.CenterHorizontally).padding(horizontal = 24.dp),
    )
    Spacer(Modifier.height(16.dp))

    uiState.answers.forEachIndexed { index, button ->
        val colors = answerTileColors(button.state)
        val contentColor = colors.content
        PrismTile(
            face = colors.face,
            isClickable = colors.isInteractive,
            onClick = { onAnswer((index + 1).toString()) },
            modifier = Modifier
                .padding(horizontal = 24.dp, vertical = 4.dp)
                .widthIn(max = 320.dp)
                .fillMaxWidth()
                .defaultMinSize(minHeight = if (LocalIsCompactHeight.current) 48.dp else 64.dp)
                .answerTileState(button.state),
        ) {
            Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                if (button.value.contains("/")) {
                    val parts = button.value.split("/")
                    FractionText(
                        numerator = parts[0],
                        denominator = parts[1],
                        style = MaterialTheme.typography.titleLarge,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                } else {
                    MathText(
                        button.value,
                        style = MaterialTheme.typography.titleLarge,
                        color = contentColor,
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
                    )
                }
                FeedbackCornerMark(button.state, size = 18.dp, alignment = Alignment.CenterEnd)
            }
        }
    }
}

@DevicePreviews
@Composable
private fun ValueComparisonContentPreview() {
    GamePreviewHost {
        ValueComparisonContent(
            uiState = ValueComparisonUiState(
                answers = persistentListOf(AnswerButton("3 + 4"), AnswerButton("2 × 5")),
            ),
            onAnswer = {},
        )
    }
}
