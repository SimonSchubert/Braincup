package com.inspiredandroid.braincup.ui.screens.games

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.inspiredandroid.braincup.app.*
import com.inspiredandroid.braincup.games.tools.Operator
import com.inspiredandroid.braincup.ui.components.*
import com.inspiredandroid.braincup.ui.theme.PrismSlot
import com.inspiredandroid.braincup.ui.theme.SuccessGreen
import kotlinx.collections.immutable.ImmutableList
import kotlinx.collections.immutable.toImmutableList

@Composable
internal fun ColumnScope.MissingOperatorsContent(
    uiState: MissingOperatorsUiState,
    onAnswer: (String) -> Unit,
    onGiveUp: () -> Unit,
) {
    val isFeedback = uiState.correctOperators != null
    var enteredOperators by remember(uiState.numbers, uiState.targetResult, uiState.operatorsCount) {
        mutableStateOf(List<Operator?>(uiState.operatorsCount) { null }.toImmutableList())
    }
    var selectedSlotIndex by remember(uiState.numbers, uiState.targetResult, uiState.operatorsCount) {
        mutableIntStateOf(0)
    }

    // Five numbers and four slots is wider than a phone, so the row is scaled down to fit rather
    // than being cut off at the right edge.
    @Composable
    fun EquationRow() {
        ScaleToFit(modifier = Modifier.padding(horizontal = 16.dp)) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                uiState.numbers.forEachIndexed { index, number ->
                    MathText(
                        text = number.toString(),
                        style = MaterialTheme.typography.displaySmall,
                    )
                    if (index < uiState.operatorsCount) {
                        OperatorSlot(
                            index = index,
                            uiState = uiState,
                            enteredOperators = enteredOperators,
                            selectedSlotIndex = selectedSlotIndex,
                            isFeedback = isFeedback,
                            onSelect = {
                                if (!isFeedback) {
                                    selectedSlotIndex = index
                                }
                            },
                        )
                    }
                }
            }
        }
    }

    @Composable
    fun KeysRow() {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val ops = listOf("+", "-", "*", "/")
            ops.forEach { op ->
                CircleButton(
                    onClick = {
                        if (isFeedback) return@CircleButton
                        val selectedOp = Operator.entries.first { it.char.toString() == op }
                        enteredOperators = enteredOperators
                            .mapIndexed { i, current -> if (i == selectedSlotIndex) selectedOp else current }
                            .toImmutableList()

                        if (enteredOperators.all { it != null }) {
                            val answerStr = enteredOperators.map { it?.char }.joinToString("")
                            onAnswer(answerStr)
                        } else {
                            val nextEmptyIndex = enteredOperators.indexOfFirst { it == null }
                            if (nextEmptyIndex != -1) {
                                selectedSlotIndex = nextEmptyIndex
                            } else {
                                selectedSlotIndex =
                                    (selectedSlotIndex + 1).coerceAtMost(uiState.operatorsCount - 1)
                            }
                        }
                    },
                    value = op,
                )
            }
        }
    }

    if (LocalIsCompactHeight.current) {
        CompactGameRow {
            // The weight bounds the equation to the width the keys leave it, which is what
            // ScaleToFit measures against.
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.weight(1f, fill = false),
            ) {
                GoalHeader(value = uiState.targetResult)
                Spacer(Modifier.height(8.dp))
                EquationRow()
                Spacer(Modifier.height(16.dp))
                if (!isFeedback) {
                    GiveUpButton(onGiveUp = onGiveUp)
                }
            }
            Column {
                KeysRow()
            }
        }
    } else {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.fillMaxWidth(),
        ) {
            GoalHeader(value = uiState.targetResult)
            Spacer(Modifier.height(16.dp))
            EquationRow()
            Spacer(Modifier.height(32.dp))
            KeysRow()
            Spacer(Modifier.height(32.dp))
            if (!isFeedback) {
                GiveUpButton(
                    onGiveUp = onGiveUp,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                )
            }
        }
    }
}

@Composable
private fun OperatorSlot(
    index: Int,
    uiState: MissingOperatorsUiState,
    enteredOperators: ImmutableList<Operator?>,
    selectedSlotIndex: Int,
    isFeedback: Boolean,
    onSelect: () -> Unit,
) {
    val submitted = uiState.submittedOperators?.getOrNull(index)
    val correct = uiState.correctOperators?.getOrNull(index)
    val entered = enteredOperators.getOrNull(index)

    val wasAlreadyCorrect = submitted != null && correct != null && submitted == correct
    val isRevealedCorrect = isFeedback &&
        (index in uiState.feedbackRevealedSlots || wasAlreadyCorrect)
    val isWrongPending = isFeedback &&
        submitted != null &&
        correct != null &&
        submitted != correct &&
        index !in uiState.feedbackRevealedSlots

    val displayOp: Operator? = when {
        isRevealedCorrect -> correct
        isFeedback && submitted != null -> submitted
        isFeedback -> null
        else -> entered
    }

    val backgroundColor = when {
        isWrongPending -> MaterialTheme.colorScheme.errorContainer

        isRevealedCorrect -> SuccessGreen.copy(alpha = 0.2f)

        selectedSlotIndex == index && !isFeedback ->
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)

        else -> MaterialTheme.colorScheme.surfaceVariant
    }

    val borderStroke = when {
        isWrongPending -> BorderStroke(2.5.dp, MaterialTheme.colorScheme.error)

        isRevealedCorrect -> BorderStroke(2.5.dp, SuccessGreen)

        selectedSlotIndex == index && !isFeedback ->
            BorderStroke(2.5.dp, MaterialTheme.colorScheme.primary)

        else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }

    val textColor = when {
        isWrongPending -> MaterialTheme.colorScheme.onErrorContainer
        isRevealedCorrect -> SuccessGreen
        else -> LocalContentColor.current
    }

    Box(
        modifier = Modifier
            .size(56.dp)
            .background(
                color = backgroundColor,
                shape = PrismSlot,
            )
            .border(
                border = borderStroke,
                shape = PrismSlot,
            )
            .then(
                if (!isFeedback) {
                    Modifier
                        .hoverHand()
                        .clickable(onClick = onSelect)
                } else {
                    Modifier
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (displayOp != null) {
            MathText(
                text = displayOp.char.toString(),
                style = MaterialTheme.typography.headlineLarge,
                color = textColor,
            )
        } else {
            Text(text = " ", style = MaterialTheme.typography.headlineLarge)
        }
        val mark = when {
            isWrongPending -> FeedbackMarkKind.WRONG
            isRevealedCorrect -> FeedbackMarkKind.CORRECT
            else -> null
        }
        FeedbackCornerMark(mark, size = 16.dp)
    }
}
