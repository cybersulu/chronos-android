package com.example.ui.layout

import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Container-driven adaptive layout metrics for phones (portrait & landscape),
 * unfolded foldable inner screens, multi-window mode, and tablets.
 */
@Immutable
data class AdaptiveLayoutInfo(
    val maxWidth: Dp,
    val maxHeight: Dp
) {
    /** True on phones in landscape orientation where vertical space is tight. */
    val isCompactHeight: Boolean
        get() = maxHeight < 480.dp

    /** True on typical landscape phone viewports (wide and short). */
    val isLandscapeShort: Boolean
        get() = maxHeight < 480.dp && maxWidth > maxHeight

    /** True on landscape phones, unfolded foldable inner screens, and tablets. */
    val isMediumOrExpandedWidth: Boolean
        get() = maxWidth >= 600.dp

    /** True on wide landscape phones, unfolded foldables in landscape, and tablets. */
    val isExpandedWidth: Boolean
        get() = maxWidth >= 840.dp

    /** True on unfolded foldable inner screens and tablets with ample height and width. */
    val isUnfoldedFoldableOrTablet: Boolean
        get() = maxWidth >= 600.dp && maxHeight >= 480.dp

    /**
     * Number of event columns:
     * - 1 column on portrait phones / folded cover screens (< 600.dp)
     * - 2 columns side-by-side on landscape phones & unfolded foldable inner screens (600.dp..1039.dp)
     *   (naturally aligns columns on either side of a foldable's vertical center crease)
     * - 3 columns on wide tablets (>= 1040.dp)
     */
    val gridColumnCount: Int
        get() = when {
            maxWidth >= 1040.dp -> 3
            maxWidth >= 600.dp -> 2
            else -> 1
        }

    /** True when Detail and Add/Edit screens should present balanced two-pane / two-column layouts. */
    val useTwoPaneLayout: Boolean
        get() = maxWidth >= 600.dp

    /** Horizontal outer padding scaled for folded vs unfolded/tablet viewports. */
    val contentHorizontalPadding: Dp
        get() = when {
            maxWidth >= 720.dp && maxHeight >= 480.dp -> 24.dp
            else -> 16.dp
        }

    /** Gutter between two side-by-side panes (keeps content clear of a foldable's vertical fold). */
    val paneGutter: Dp
        get() = if (isUnfoldedFoldableOrTablet) 24.dp else 16.dp

    /** Horizontal spacing between grid columns. */
    val gridHorizontalSpacing: Dp
        get() = when {
            isUnfoldedFoldableOrTablet -> 18.dp
            isCompactHeight -> 12.dp
            else -> 16.dp
        }

    /** Vertical spacing between grid rows. */
    val gridVerticalSpacing: Dp
        get() = if (isCompactHeight) 12.dp else 16.dp
}

/**
 * Combines system bars (status/navigation) and display cutouts (camera notches in landscape)
 * without duplicating IME padding when screens manage imePadding() independently.
 */
@Composable
fun safeAreaWindowInsets(): WindowInsets =
    WindowInsets.systemBars.union(WindowInsets.displayCutout)
