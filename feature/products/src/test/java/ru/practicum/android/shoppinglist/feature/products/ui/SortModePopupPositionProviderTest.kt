package ru.practicum.android.shoppinglist.feature.products.ui

import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import org.junit.Assert.assertEquals
import org.junit.Test

class SortModePopupPositionProviderTest {

    private fun provider(
        visibleFrame: IntRect = IntRect(left = 0, top = 0, right = 1080, bottom = 2400),
    ) = SortModePopupPositionProvider { visibleFrame }

    @Test
    fun ltrAlignsPopupTopToRowTopAndRightToRowRight() {
        val position = provider().calculatePosition(
            anchorBounds = IntRect(left = 200, top = 1500, right = 1080, bottom = 1650),
            windowSize = IntSize(width = 1080, height = 2400),
            layoutDirection = LayoutDirection.Ltr,
            popupContentSize = IntSize(width = 800, height = 400),
        )

        assertEquals(IntOffset(x = 280, y = 1500), position)
    }

    @Test
    fun rtlAlignsPopupTopToRowTopAndLeftToRowLeft() {
        val position = provider().calculatePosition(
            anchorBounds = IntRect(left = 120, top = 1500, right = 900, bottom = 1650),
            windowSize = IntSize(width = 1080, height = 2400),
            layoutDirection = LayoutDirection.Rtl,
            popupContentSize = IntSize(width = 800, height = 400),
        )

        assertEquals(IntOffset(x = 120, y = 1500), position)
    }

    @Test
    fun clampsPopupToWindowLeftWhenItDoesNotFit() {
        val position = provider().calculatePosition(
            anchorBounds = IntRect(left = 100, top = 1500, right = 600, bottom = 1650),
            windowSize = IntSize(width = 1000, height = 2400),
            layoutDirection = LayoutDirection.Ltr,
            popupContentSize = IntSize(width = 800, height = 400),
        )

        assertEquals(IntOffset(x = 0, y = 1500), position)
    }

    @Test
    fun movesPopupUpWhenItDoesNotFitAboveVisibleBottom() {
        val position = provider(
            visibleFrame = IntRect(left = 0, top = 0, right = 1000, bottom = 700),
        ).calculatePosition(
            anchorBounds = IntRect(left = 100, top = 500, right = 1000, bottom = 650),
            windowSize = IntSize(width = 1000, height = 700),
            layoutDirection = LayoutDirection.Ltr,
            popupContentSize = IntSize(width = 800, height = 400),
        )

        assertEquals(IntOffset(x = 200, y = 300), position)
    }

    @Test
    fun usesWindowSizeWhenVisibleFrameIsNotMeasuredYet() {
        val position = provider(
            visibleFrame = IntRect(left = 0, top = 0, right = 0, bottom = 0),
        ).calculatePosition(
            anchorBounds = IntRect(left = 200, top = 1500, right = 1080, bottom = 1650),
            windowSize = IntSize(width = 1080, height = 2400),
            layoutDirection = LayoutDirection.Ltr,
            popupContentSize = IntSize(width = 800, height = 400),
        )

        assertEquals(IntOffset(x = 280, y = 1500), position)
    }

    @Test
    fun ignoresPopupWindowHeightWhenVisibleAreaAllowsPopup() {
        val position = provider(
            visibleFrame = IntRect(left = 0, top = 0, right = 1000, bottom = 2400),
        ).calculatePosition(
            anchorBounds = IntRect(left = 100, top = 500, right = 1000, bottom = 650),
            windowSize = IntSize(width = 1000, height = 600),
            layoutDirection = LayoutDirection.Ltr,
            popupContentSize = IntSize(width = 800, height = 400),
        )

        assertEquals(IntOffset(x = 200, y = 500), position)
    }
}
