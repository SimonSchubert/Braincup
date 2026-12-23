package com.inspiredandroid.braincup.ui.screens.games

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import braincup.composeapp.generated.resources.Res
import braincup.composeapp.generated.resources.simon_says_demo_repeat
import com.inspiredandroid.braincup.app.*
import com.inspiredandroid.braincup.games.SimonSaysGame
import com.inspiredandroid.braincup.games.tools.composeColor
import com.inspiredandroid.braincup.ui.components.*
import com.inspiredandroid.braincup.ui.components.LocalIsRoomyHeight
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun ColumnScope.SimonSaysContent(
    uiState: SimonSaysUiState,
    onAnswer: (String) -> Unit,
) {
    val cellMax = when {
        LocalIsCompactHeight.current -> 96.dp
        LocalIsRoomyHeight.current -> 150.dp
        else -> 140.dp
    }
    val isClickable = uiState.phase == SimonSaysGame.Phase.ANSWERING
    // Bumps on every accepted tap so a second press of the same color can re-pulse the pad
    // (pad type alone stays TAPPED and would not restart the color animation).
    val tapFlashKey = uiState.tappedCount

    if (!LocalIsCompactHeight.current) {
        SequencePrompt(
            isShowing = uiState.phase == SimonSaysGame.Phase.SHOWING,
            isAnswering = isClickable,
            repeatPrompt = stringResource(Res.string.simon_says_demo_repeat),
        )
        // The disc's rim is drawn outside its own bounds.
        Spacer(Modifier.height(12.dp))
    }

    SimonDisc(
        modifier = Modifier
            .padding(horizontal = 32.dp)
            .widthIn(max = cellMax * 2)
            .align(Alignment.CenterHorizontally),
    ) { index, quadrant, padModifier ->
        val pad = uiState.pads[index]
        SimonPad(
            pad = pad,
            quadrant = quadrant,
            isClickable = isClickable,
            tapFlashKey = if (pad.type == SequenceCellType.TAPPED) tapFlashKey else 0,
            onClick = { onAnswer(pad.color.name) },
            modifier = padModifier,
        )
    }
}

@Composable
private fun SimonPad(
    pad: SimonSaysUiState.PadState,
    quadrant: SimonQuadrant,
    isClickable: Boolean,
    tapFlashKey: Int,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val baseColor = pad.color.composeColor()
    // The board *is* four colors, so game-over feedback can't be another color the way it is in
    // Ghost Grid (whose tiles are neutral) -- a red "wrong" tint next to the red pad, or a green
    // "missed" tint next to the green pad, is unreadable. Lit/dim carries the state and a ✓/✗
    // mark carries the verdict, both independent of hue.
    val baseLit = when (pad.type) {
        SequenceCellType.ACTIVE,
        SequenceCellType.TAPPED,
        SequenceCellType.MISSED,
        -> true

        SequenceCellType.WRONG,
        SequenceCellType.INACTIVE,
        -> false
    }
    // Brief dark blip so a repeated same-color tap still reads as a new press.
    var forceDark by remember { mutableStateOf(false) }
    LaunchedEffect(tapFlashKey) {
        if (tapFlashKey <= 0) {
            forceDark = false
            return@LaunchedEffect
        }
        forceDark = true
        delay(45)
        forceDark = false
    }
    val isLit = baseLit && !forceDark
    val animatedColor by animateColorAsState(
        targetValue = simonPadColor(baseColor, isLit),
        animationSpec = SimonPadColorSpec,
        label = "simonPadColor",
    )

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    // Ignore a stuck PressInteraction when the pad is disabled mid-press (e.g. game over).
    val sink by animateFloatAsState(
        targetValue = if (isClickable && isPressed) 1f else 0f,
        animationSpec = tween(durationMillis = 120),
        label = "simonPadSink",
    )

    val shape = remember(quadrant) { simonQuadrantShape(quadrant) }

    Box(modifier = modifier.simonPadSurface(quadrant, animatedColor, sink)) {
        // The clip only shapes the hit area; the pad itself is painted unclipped so its extrusion
        // can show in the gap beside it.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(shape)
                .clickable(
                    interactionSource = interactionSource,
                    indication = null,
                    enabled = isClickable,
                    onClick = onClick,
                )
                .hoverHand(isClickable),
        )
        val mark = when (pad.type) {
            SequenceCellType.WRONG -> FeedbackMarkKind.WRONG
            SequenceCellType.MISSED -> FeedbackMarkKind.CORRECT
            else -> null
        }
        if (mark != null) {
            FeedbackMark(
                kind = mark,
                modifier = Modifier
                    .align(simonWedgeAlignment(quadrant))
                    .fillMaxWidth(SimonWedgeMarkFraction)
                    .aspectRatio(1f),
            )
        }
    }
}

@DevicePreviews
@Composable
private fun SimonSaysContentPreview() {
    GamePreviewHost {
        SimonSaysContent(
            uiState = SimonSaysUiState(
                round = 1,
                phase = SimonSaysGame.Phase.ANSWERING,
                pads = SimonSaysGame.PADS.mapIndexed { index, color ->
                    SimonSaysUiState.PadState(
                        color = color,
                        type = if (index == 0) SequenceCellType.TAPPED else SequenceCellType.INACTIVE,
                    )
                }.toImmutableList(),
                sequenceLength = 3,
                tappedCount = 1,
            ),
            onAnswer = {},
        )
    }
}
