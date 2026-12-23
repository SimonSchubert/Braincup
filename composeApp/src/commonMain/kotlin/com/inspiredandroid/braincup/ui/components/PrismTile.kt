package com.inspiredandroid.braincup.ui.components

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.constrainHeight
import androidx.compose.ui.unit.constrainWidth
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.offset
import com.inspiredandroid.braincup.ui.theme.PrismFacet
import com.inspiredandroid.braincup.ui.theme.PrismPress
import com.inspiredandroid.braincup.ui.theme.PrismShade

fun Color.darken(darkenBy: Float = 0.3f): Color = copy(
    red = red * darkenBy,
    green = green * darkenBy,
    blue = blue * darkenBy,
    alpha = alpha,
)

@Composable
fun PrismTile(
    face: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    side: Color? = null,
    bottom: Color? = null,
    isClickable: Boolean = true,
    isSelected: Boolean = false,
    content: @Composable () -> Unit,
) {
    val resolvedSide = remember(face, side) { side ?: face.darken(PrismShade.Side) }
    val resolvedBottom = remember(face, bottom) { bottom ?: face.darken(PrismShade.Bottom) }

    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val sunken = isPressed || isSelected
    // Read only while laying out and drawing, never here: the 120 ms press would otherwise recompose
    // the tile, and re-lay out whatever preview it holds, on every frame.
    val shift = animateDpAsState(
        targetValue = if (sunken) PrismPress.TileShift else 0.dp,
        animationSpec = tween(durationMillis = 120),
    )
    val faceColor = if (sunken) resolvedSide else face

    // Keep the prism geometry oriented as LTR (chamfer + bottom-right shadow) regardless of
    // the system layout direction, while letting the inner content slot follow the parent's
    // direction so labels still flow correctly in RTL.
    val parentDirection = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier.then(
                if (isClickable) {
                    Modifier
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                        ) {
                            onClick()
                        }
                        .hoverHand()
                } else {
                    Modifier
                },
            ),
            contentAlignment = Alignment.Center,
        ) {
            PrismShape(
                face = faceColor,
                side = resolvedSide,
                bottom = resolvedBottom,
                shift = { shift.value },
                facet = PrismFacet.Tile,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier.pressShiftPadding { shift.value },
                contentAlignment = Alignment.Center,
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides parentDirection) {
                    content()
                }
            }
        }
    }
}

/**
 * Face of an empty, sunken tile. The usual pressed shade turns a pale face into a flat mid grey, which
 * reads as disabled; this stays a shade of the tile it belongs to.
 */
internal fun Color.pocket(): Color = darken(0.88f)

@Composable
fun PrismCard(
    face: Color,
    modifier: Modifier = Modifier,
    side: Color? = null,
    bottom: Color? = null,
    facet: Dp = PrismFacet.Card,
    content: @Composable () -> Unit = {},
) {
    val resolvedSide = remember(face, side) { side ?: face.darken(PrismShade.Side) }
    val resolvedBottom = remember(face, bottom) { bottom ?: face.darken(PrismShade.Bottom) }
    val parentDirection = LocalLayoutDirection.current
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Box(
            modifier = modifier,
            contentAlignment = Alignment.Center,
        ) {
            PrismShape(
                face = face,
                side = resolvedSide,
                bottom = resolvedBottom,
                shift = NoShift,
                facet = facet,
                modifier = Modifier.matchParentSize(),
            )
            Box(
                modifier = Modifier.padding(end = facet, bottom = facet),
            ) {
                CompositionLocalProvider(LocalLayoutDirection provides parentDirection) {
                    content()
                }
            }
        }
    }
}

/** A purely decorative colored prism cell with no inner content (used for grid cells, dots, accents). */
@Composable
fun ColorPrismCell(
    face: Color,
    modifier: Modifier = Modifier,
    facet: Dp = PrismFacet.Cell,
    side: Color? = null,
    bottom: Color? = null,
) {
    PrismCard(
        face = face,
        side = side,
        bottom = bottom,
        facet = facet,
        modifier = modifier,
    )
}

/**
 * Horizontal progress bar whose silhouette matches [PrismShape] — chamfered top-right
 * and bottom-left corners — so it sits visually next to other prism-styled surfaces.
 *
 * [progress] is a lambda rather than a value so a ticking bar costs a redraw and nothing else.
 * Taken by value it was read during composition, which both recomposed every caller on the way
 * down and handed [drawWithCache] a new lambda each tick - so the chamfer path this caches was
 * rebuilt on every frame, which is the opposite of what the cache is for. Read inside
 * [onDrawBehind] the read lands in the draw phase, so the path survives and composition and
 * layout are skipped entirely. Callers must therefore pass a lambda that reads state
 * (`{ someState.value }`), not one closing over an already-read value.
 */
@Composable
fun PrismProgressBar(
    progress: () -> Float,
    trackColor: Color,
    fillColor: Color,
    modifier: Modifier = Modifier,
    facet: Dp = PrismFacet.Card,
) {
    // Keep the chamfered prism silhouette and left-to-right fill aligned regardless of the
    // system layout direction, so the bar matches every other PrismCard's bevel orientation.
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        Spacer(
            modifier = modifier.drawWithCache {
                val w = size.width
                val h = size.height
                val f = facet.toPx().coerceAtMost(minOf(w, h) / 2f)
                val barPath = Path().apply {
                    moveTo(0f, 0f)
                    lineTo(w - f, 0f)
                    lineTo(w, f)
                    lineTo(w, h)
                    lineTo(f, h)
                    lineTo(0f, h - f)
                    close()
                }
                onDrawBehind {
                    clipPath(barPath) {
                        drawRect(color = trackColor, size = size)
                        val filledWidth = w * progress().coerceIn(0f, 1f)
                        if (filledWidth > 0f) {
                            drawRect(color = fillColor, size = Size(filledWidth, h))
                        }
                    }
                }
            },
        )
    }
}

/**
 * Prism tile/card geometry. Paths are cached via [drawWithCache] and only rebuilt when size,
 * facet, or press-shift change — critical because every [PrismTile] draws this.
 */
@Composable
private fun PrismShape(
    face: Color,
    side: Color,
    bottom: Color,
    shift: () -> Dp,
    facet: Dp,
    modifier: Modifier = Modifier,
) {
    Spacer(
        // Reading shift in the cache block rebuilds the paths when it animates, without recomposing.
        modifier = modifier.drawWithCache {
            val w = size.width
            val h = size.height
            val f = facet.toPx()
            val s = shift().toPx()
            val d = f - s

            val silhouettePath = Path().apply {
                moveTo(w - d, s)
                lineTo(w, s + d)
                lineTo(w, h)
                lineTo(s + d, h)
                lineTo(s, h - d)
                lineTo(s, s)
                close()
            }
            val faceAndSidePath = Path().apply {
                moveTo(w - d, s)
                lineTo(w, s + d)
                lineTo(w, h)
                lineTo(w - d, h - d)
                lineTo(s, h - d)
                lineTo(s, s)
                close()
            }
            val frontPath = Path().apply {
                moveTo(s, s)
                lineTo(w - d, s)
                lineTo(w - d, h - d)
                lineTo(s, h - d)
                close()
            }

            onDrawBehind {
                drawPath(silhouettePath, bottom)
                drawPath(faceAndSidePath, side)
                drawPath(frontPath, face)
            }
        },
    )
}

private val NoShift: () -> Dp = { 0.dp }

/**
 * `padding(start = shift, top = shift, end = Tile - shift, bottom = Tile - shift)`, rounded the same
 * way, but with [shift] read during layout. The content keeps its size, so it is only placed again.
 */
private fun Modifier.pressShiftPadding(shift: () -> Dp): Modifier = layout { measurable, constraints ->
    val current = shift()
    val start = current.roundToPx()
    val end = (PrismFacet.Tile - current).roundToPx()
    val horizontal = start + end
    val vertical = start + end
    val placeable = measurable.measure(constraints.offset(-horizontal, -vertical))
    val width = constraints.constrainWidth(placeable.width + horizontal)
    val height = constraints.constrainHeight(placeable.height + vertical)
    layout(width, height) { placeable.place(start, start) }
}
