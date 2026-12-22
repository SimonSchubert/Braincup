package com.inspiredandroid.braincup.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.inspiredandroid.braincup.ui.screens.flagResource
import com.inspiredandroid.braincup.ui.theme.PrismFacet
import org.jetbrains.compose.resources.painterResource

/** What [FlagCard] adds around the flag on each axis: its mat on both sides, plus the bevel. */
internal val FlagCardFrame: Dp = 12.dp * 2 + PrismFacet.Board

/** Every flag drawable is a 44 x 33 field centred in a 48 x 48 viewport. */
private const val FlagFieldRatio = 44f / 33f
private const val FlagViewportScale = 48f / 44f

/**
 * A flag mounted on a raised card, inside a hairline.
 *
 * Bare on the page, a flag with a white field had no edge: Japan was a red dot and nothing else.
 * The drawables carry transparent padding, so the flag is drawn oversized and cropped to its field;
 * [width] is the width of the field itself.
 */
@Composable
fun FlagCard(slug: String, width: Dp, modifier: Modifier = Modifier) {
    PrismCard(
        face = MaterialTheme.colorScheme.surfaceContainer,
        facet = PrismFacet.Board,
        modifier = modifier,
    ) {
        Box(
            modifier = Modifier
                .padding(12.dp)
                .width(width)
                .aspectRatio(FlagFieldRatio)
                .clipToBounds(),
            contentAlignment = Alignment.Center,
        ) {
            Image(
                painter = painterResource(flagResource(slug)),
                contentDescription = null,
                modifier = Modifier.requiredSize(width * FlagViewportScale),
            )
            Box(
                Modifier
                    .matchParentSize()
                    .border(1.dp, MaterialTheme.colorScheme.onSurface.copy(alpha = 0.15f)),
            )
        }
    }
}
