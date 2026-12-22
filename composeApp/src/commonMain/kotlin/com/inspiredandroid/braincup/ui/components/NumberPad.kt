package com.inspiredandroid.braincup.ui.components

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import braincup.composeapp.generated.resources.Res
import braincup.composeapp.generated.resources.baseline_backspace_24
import braincup.composeapp.generated.resources.number_pad_backspace
import com.inspiredandroid.braincup.ui.theme.numberFontFamily
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import kotlin.collections.plusAssign

/** Layout order for [NumberPad]. When true the keypad shows 1-2-3 on the top row (phone style);
 *  when false it shows 7-8-9 on top (calculator style). Provided from the app's settings. */
val LocalNumberPadAscending = staticCompositionLocalOf { false }

@Composable
fun ColumnScope.NumberPad(
    onInputChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    showOperators: Boolean = false,
    /**
     * Deletes the last thing typed, on a key in the bottom row's spare cell. Null leaves that cell
     * empty, which is what a caller that shows its own backspace - or has nothing to delete yet -
     * passes. The row already reserves the space either way, so the key costs no height.
     */
    onBackspace: (() -> Unit)? = null,
) {
    // Number rows from top to bottom in the default (calculator) layout. Each row pairs its
    // digits with the operator anchored to that row position (top to bottom: / * -).
    val numberRows = listOf(
        Triple("7", "8", "9") to "/",
        Triple("4", "5", "6") to "*",
        Triple("1", "2", "3") to "-",
    )
    // Phone style flips the digits while the operators stay anchored to their row position.
    val orderedRows = if (LocalNumberPadAscending.current) {
        numberRows.map { it.first }.reversed().zip(numberRows.map { it.second })
    } else {
        numberRows.map { it.first to it.second }
    }

    Column(
        modifier = modifier
            .align(Alignment.CenterHorizontally)
            .width(IntrinsicSize.Min),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        orderedRows.forEach { (digits, operator) ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                NumberPadButtonCell(digits.first) {
                    onInputChange(it)
                }
                NumberPadButtonCell(digits.second) {
                    onInputChange(it)
                }
                NumberPadButtonCell(digits.third) {
                    onInputChange(it)
                }
                if (showOperators) {
                    NumberPadButtonCell(operator) {
                        onInputChange(it)
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            if (showOperators) {
                NumberPadButtonCell("(") {
                    onInputChange(it)
                }
                NumberPadButtonCell("0") {
                    onInputChange(it)
                }
                NumberPadButtonCell(")") {
                    onInputChange(it)
                }
                NumberPadButtonCell("+") {
                    onInputChange(it)
                }
            } else {
                EmptyCell()
                NumberPadButtonCell("0") {
                    onInputChange(it)
                }
                if (onBackspace != null) BackspaceCell(onBackspace) else EmptyCell()
            }
        }
    }
}

@Composable
fun NumberPadWithInput(
    onInputChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    showOperators: Boolean = false,
) {
    var input by remember { mutableStateOf("") }

    Column(modifier = modifier) {
        Row(
            horizontalArrangement = Arrangement.End,
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 8.dp)
                // Tall enough to hold the backspace tile and no taller. The row reserves its
                // height whether or not anything has been typed, so every dp of it is height the
                // pad underneath does not get on a short screen.
                .defaultMinSize(minHeight = 48.dp)
                .align(Alignment.CenterHorizontally),
        ) {
            Text(
                input,
                style = MaterialTheme.typography.headlineLarge.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                ),
                fontFamily = numberFontFamily(),
                modifier = Modifier.align(Alignment.CenterVertically),
            )
            if (input.isNotEmpty()) {
                Spacer(Modifier.width(8.dp))
                PrismTile(
                    face = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .size(48.dp)
                        .align(Alignment.CenterVertically)
                        .hoverHand(),
                    onClick = {
                        input = input.take(input.lastIndex)
                    },
                ) {
                    Icon(
                        painterResource(Res.drawable.baseline_backspace_24),
                        // The only way to correct a typed answer, and it was unreachable by name.
                        contentDescription = stringResource(Res.string.number_pad_backspace),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }

        NumberPad(
            showOperators = showOperators,
            onInputChange = {
                input += it
                onInputChange(input)
            },
        )
    }
}

/** Keys are typed on in a hurry, so they take the room a tall screen has to spare. */
private val numberKeySize: Dp
    @Composable
    @ReadOnlyComposable
    get() = if (LocalIsRoomyHeight.current) 72.dp else 56.dp

@Composable
private fun RowScope.NumberPadButtonCell(
    value: String,
    onClick: (String) -> Unit,
) {
    Box(
        modifier = Modifier.weight(1f, fill = true),
        contentAlignment = Alignment.Center,
    ) {
        CircleButton(
            onClick = { onClick(value) },
            value = value,
            size = numberKeySize,
        )
    }
}

/**
 * The backspace, keyed like a digit but in the quiet face: it corrects the answer rather than
 * being part of it.
 */
@Composable
private fun RowScope.BackspaceCell(onClick: () -> Unit) {
    Box(
        modifier = Modifier.weight(1f, fill = true),
        contentAlignment = Alignment.Center,
    ) {
        PrismTile(
            face = MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier
                .sizeIn(numberKeySize, numberKeySize)
                .hoverHand(),
            onClick = onClick,
        ) {
            Icon(
                painterResource(Res.drawable.baseline_backspace_24),
                contentDescription = stringResource(Res.string.number_pad_backspace),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(24.dp),
            )
        }
    }
}

@Composable
private fun RowScope.EmptyCell() {
    Box(modifier = Modifier.weight(1f, fill = true))
}
