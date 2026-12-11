package com.sereneflow.timer.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp

/**
 * Widest a column of forms or text gets. Wider windows (iPad, an unfolded iPhone Duo, Android
 * tablets) centre it instead of stretching rows across the screen.
 */
val ReadableContentWidth = 680.dp

/**
 * Lays out a scrolling list in a Scaffold drawn edge to edge: hands [content] the contentPadding
 * that keeps it at most [ReadableContentWidth] wide and centred, at least [minPadding] clear of
 * [insets] (the Scaffold's padding: bars, display cutout, keyboard) at the sides, and [top] and
 * [bottom] clear of them, so the list scrolls behind the bars while its ends rest clear of them.
 * Padding rather than a narrower list, so the whole window still scrolls. Sized from the space the
 * screen has, never the device or orientation: folding an iPhone Duo or resizing a window changes
 * it mid-session.
 *
 * The keyboard is the exception: the list stops above it rather than scrolling behind it, so a
 * focused field brought into view isn't left under the keyboard.
 */
@Composable
fun ReadableWidth(
    insets: PaddingValues,
    modifier: Modifier = Modifier,
    top: Dp = 0.dp,
    bottom: Dp = 0.dp,
    minPadding: Dp = 20.dp,
    content: @Composable (contentPadding: PaddingValues) -> Unit
) {
    val ime = WindowInsets.ime.only(WindowInsetsSides.Bottom)
    val density = LocalDensity.current
    BoxWithConstraints(modifier.windowInsetsPadding(ime).consumeWindowInsets(insets)) {
        // Centred in the whole window where it is wide enough, so a cutout on one side doesn't
        // shift the column.
        val centred = (maxWidth - ReadableContentWidth) / 2
        content(ReadableListPadding(insets, ime, density, centred, top, bottom, minPadding))
    }
}

/** See [ReadableWidth]: the bottom leaves out the keyboard, which the box already stops above. */
private class ReadableListPadding(
    private val insets: PaddingValues,
    private val ime: WindowInsets,
    private val density: Density,
    private val centred: Dp,
    private val top: Dp,
    private val bottom: Dp,
    private val minPadding: Dp
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection) =
        maxOf(insets.calculateLeftPadding(layoutDirection) + minPadding, centred)
    override fun calculateTopPadding() = insets.calculateTopPadding() + top
    override fun calculateRightPadding(layoutDirection: LayoutDirection) =
        maxOf(insets.calculateRightPadding(layoutDirection) + minPadding, centred)
    override fun calculateBottomPadding(): Dp {
        val keyboard = with(density) { ime.getBottom(this).toDp() }
        return (insets.calculateBottomPadding() - keyboard).coerceAtLeast(0.dp) + bottom
    }
}
