package com.inspiredandroid.braincup.ui.screens.games

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import braincup.composeapp.generated.resources.*
import com.inspiredandroid.braincup.app.*
import com.inspiredandroid.braincup.games.DigitMemoryGame
import com.inspiredandroid.braincup.games.RevealResult
import com.inspiredandroid.braincup.ui.components.*
import com.inspiredandroid.braincup.ui.theme.PrismSlot
import com.inspiredandroid.braincup.ui.theme.SuccessGreen
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ColumnScope.DigitMemoryContent(
    uiState: DigitMemoryUiState,
    onAnswer: (String) -> Unit,
) {
    Spacer(Modifier.weight(1f))
    when (uiState.phase) {
        DigitMemoryGame.Phase.SHOWING -> {
            // SHOWING and RECALL share the slot-box visual; only the math step looks different.
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                PhaseLabel(
                    text = stringResource(Res.string.digit_memory_memorize),
                    accent = MaterialTheme.colorScheme.primary,
                )
                Spacer(Modifier.height(20.dp))
                DigitMemorySlots(
                    length = uiState.sequenceLength,
                    value = uiState.sequence,
                    accent = MaterialTheme.colorScheme.primary,
                    revealColor = null,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp),
                )
            }
        }

        DigitMemoryGame.Phase.SOLVING -> DigitMemorySolvingContent(uiState, onAnswer)

        DigitMemoryGame.Phase.RECALL -> {
            val result = uiState.recallResult
            val revealColor = when (result) {
                RevealResult.CORRECT -> SuccessGreen
                RevealResult.WRONG -> MaterialTheme.colorScheme.error
                null -> null
            }
            DigitMemoryInputArea(
                label = stringResource(Res.string.digit_memory_recall),
                accent = MaterialTheme.colorScheme.primary,
                expectedLength = uiState.sequenceLength,
                revealed = result != null,
                onAnswer = onAnswer,
                display = { typed, onRemoveAt ->
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        DigitMemorySlots(
                            length = uiState.sequenceLength,
                            value = if (result != null) uiState.sequence else typed,
                            accent = MaterialTheme.colorScheme.primary,
                            revealColor = revealColor,
                            onRemoveAt = if (result == null) onRemoveAt else null,
                            modifier = if (LocalIsCompactHeight.current) {
                                Modifier.widthIn(max = 320.dp)
                            } else {
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp)
                            },
                        )
                        if (result != null) {
                            Spacer(Modifier.height(16.dp))
                            FeedbackMark(
                                kind = if (result == RevealResult.CORRECT) FeedbackMarkKind.CORRECT else FeedbackMarkKind.WRONG,
                                modifier = Modifier.size(40.dp),
                            )
                        }
                    }
                },
            )
        }
    }
    Spacer(Modifier.weight(1f))
}

@Composable
private fun DigitMemorySolvingContent(
    uiState: DigitMemoryUiState,
    onAnswer: (String) -> Unit,
) {
    val reveal = uiState.revealedMathAnswer
    val onInputChange: (String) -> Unit = { typed ->
        if (reveal == null && typed.length == uiState.answerLength) onAnswer(typed)
    }
    if (LocalIsCompactHeight.current) {
        CompactGameRow {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PhaseLabel(
                    text = stringResource(Res.string.digit_memory_solve),
                    accent = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.height(12.dp))
                EquationCard(problem = uiState.problem, answer = reveal)
            }
            if (reveal == null) {
                Column { NumberPadWithInput(onInputChange = onInputChange) }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PhaseLabel(
                text = stringResource(Res.string.digit_memory_solve),
                accent = MaterialTheme.colorScheme.tertiary,
            )
            Spacer(Modifier.height(20.dp))
            EquationCard(problem = uiState.problem, answer = reveal)
            if (reveal == null) {
                Spacer(Modifier.height(16.dp))
                NumberPadWithInput(onInputChange = onInputChange)
            }
        }
    }
}

@Composable
private fun EquationCard(problem: String, answer: String?) {
    val isError = answer != null
    Surface(
        shape = PrismSlot,
        color = if (isError) {
            MaterialTheme.colorScheme.errorContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        },
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isError) {
                FeedbackMark(
                    kind = FeedbackMarkKind.WRONG,
                    modifier = Modifier.padding(start = 20.dp).size(32.dp),
                )
            }
            MathText(
                text = "$problem = ${answer ?: "?"}",
                style = MaterialTheme.typography.displaySmall,
                textAlign = TextAlign.Center,
                color = if (isError) {
                    MaterialTheme.colorScheme.onErrorContainer
                } else {
                    MaterialTheme.colorScheme.onTertiaryContainer
                },
                modifier = Modifier.padding(horizontal = 28.dp, vertical = 18.dp),
            )
        }
    }
}

@Composable
private fun DigitMemoryInputArea(
    label: String,
    accent: Color,
    expectedLength: Int,
    revealed: Boolean,
    onAnswer: (String) -> Unit,
    display: @Composable (typed: String, onRemoveAt: (Int) -> Unit) -> Unit,
) {
    var typed by remember { mutableStateOf("") }
    val onDigit: (String) -> Unit = { digit ->
        if (!revealed) {
            val next = typed + digit
            typed = next
            if (next.length == expectedLength) onAnswer(next)
        }
    }
    val onRemoveAt: (Int) -> Unit = { index ->
        if (!revealed && index < typed.length) {
            typed = typed.removeRange(index, index + 1)
        }
    }
    if (LocalIsCompactHeight.current) {
        CompactGameRow {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                PhaseLabel(label, accent)
                Spacer(Modifier.height(12.dp))
                display(typed, onRemoveAt)
            }
            if (!revealed) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    NumberPad(onInputChange = onDigit)
                }
            }
        }
    } else {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            PhaseLabel(label, accent)
            Spacer(Modifier.height(20.dp))
            display(typed, onRemoveAt)
            if (!revealed) {
                Spacer(Modifier.height(24.dp))
                NumberPad(onInputChange = onDigit)
            }
        }
    }
}

@DevicePreviews
@Composable
private fun DigitMemoryContentPreview() {
    GamePreviewHost {
        DigitMemoryContent(
            uiState = DigitMemoryUiState(
                phase = DigitMemoryGame.Phase.SHOWING,
                sequence = "4829",
                sequenceLength = 4,
                problem = "3 + 4",
                answerLength = 1,
                revealedMathAnswer = null,
                recallResult = null,
            ),
            onAnswer = {},
        )
    }
}
