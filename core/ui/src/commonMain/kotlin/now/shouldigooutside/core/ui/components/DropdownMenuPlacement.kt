package now.shouldigooutside.core.ui.components

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max
import kotlin.math.min

/** The distance kept between a [DropdownMenu] and the top and bottom edges of the window. */
internal val MenuVerticalMargin = 48.dp

/** Space in the window that the menu must not cover, such as system bars. */
@Immutable
internal data class MenuInsets(
    val left: Int = 0,
    val top: Int = 0,
    val right: Int = 0,
    val bottom: Int = 0,
)

/**
 * Where a [DropdownMenu] sits relative to its anchor, as the offsets handed to the placement of
 * the menu (below the anchor, aligned to its start) and the point the menu scales from.
 */
@Immutable
internal data class MenuPlacement(
    val sideOffset: Int,
    val alignmentOffset: Int,
    val transformOrigin: TransformOrigin,
)

/**
 * Picks the position of a menu of [menuSize], in window coordinates.
 *
 * Horizontally it tries, in order: the menu's start at the anchor's start, the menu's end at the
 * anchor's end, then the window edge nearest to the anchor. Vertically it tries: the menu's top
 * at the anchor's bottom, the menu's bottom at the anchor's top, the menu centered on the anchor's
 * top, then the window edge nearest to the anchor. A candidate is taken when the menu fits inside
 * the window, and vertically inside [verticalMargin] from the top and bottom edges. A system bar
 * wider than the margin pushes the edge further in. [offset] is applied like the offset of the
 * original menu: x follows the layout direction, y is added to every vertical candidate.
 */
internal fun calculateMenuPosition(
    anchorBounds: IntRect,
    windowSize: IntSize,
    menuSize: IntSize,
    layoutDirection: LayoutDirection,
    offset: IntOffset,
    verticalMargin: Int,
    insets: MenuInsets = MenuInsets(),
): IntOffset {
    val isLtr = layoutDirection == LayoutDirection.Ltr
    val minX = insets.left
    val maxX = windowSize.width - insets.right
    val minY = max(verticalMargin, insets.top)
    val maxY = windowSize.height - max(verticalMargin, insets.bottom)
    val dx = if (isLtr) offset.x else -offset.x

    val startToAnchorStart = (if (isLtr) anchorBounds.left else anchorBounds.right - menuSize.width) + dx
    val endToAnchorEnd = (if (isLtr) anchorBounds.right - menuSize.width else anchorBounds.left) + dx
    val x = when {
        startToAnchorStart.fitsX(menuSize.width, minX, maxX) -> {
            startToAnchorStart
        }
        endToAnchorEnd.fitsX(menuSize.width, minX, maxX) -> {
            endToAnchorEnd
        }
        else -> {
            val towardLeft = anchorBounds.center.x < windowSize.width / 2
            if (menuSize.width >= maxX - minX) {
                minX + (maxX - minX - menuSize.width) / 2
            } else if (towardLeft) {
                minX
            } else {
                maxX - menuSize.width
            }
        }
    }

    val below = anchorBounds.bottom + offset.y
    val above = anchorBounds.top - menuSize.height + offset.y
    val centered = anchorBounds.top - menuSize.height / 2 + offset.y
    val y = when {
        below.fitsY(menuSize.height, minY, maxY) -> below
        above.fitsY(menuSize.height, minY, maxY) -> above
        centered.fitsY(menuSize.height, minY, maxY) -> centered
        menuSize.height >= maxY - minY -> minY + (maxY - minY - menuSize.height) / 2
        anchorBounds.center.y < windowSize.height / 2 -> minY
        else -> maxY - menuSize.height
    }
    return IntOffset(x, y)
}

/**
 * Converts [position] into the side and alignment offsets of a menu placed below its anchor,
 * aligned to the anchor's start, and works out the point the menu scales from.
 */
internal fun calculateMenuPlacement(
    position: IntOffset,
    anchorBounds: IntRect,
    menuSize: IntSize,
    layoutDirection: LayoutDirection,
): MenuPlacement {
    val isLtr = layoutDirection == LayoutDirection.Ltr
    val baseX = if (isLtr) anchorBounds.left else anchorBounds.right - menuSize.width
    return MenuPlacement(
        sideOffset = position.y - anchorBounds.bottom,
        alignmentOffset = (position.x - baseX) * if (isLtr) 1 else -1,
        transformOrigin = calculateTransformOrigin(anchorBounds, IntRect(position, menuSize)),
    )
}

private fun Int.fitsX(
    size: Int,
    min: Int,
    max: Int,
) = this >= min && this + size <= max

private fun Int.fitsY(
    size: Int,
    min: Int,
    max: Int,
) = this >= min && this + size <= max

internal fun calculateTransformOrigin(
    anchorBounds: IntRect,
    menuBounds: IntRect,
): TransformOrigin {
    val pivotX =
        when {
            menuBounds.left >= anchorBounds.right -> {
                0f
            }
            menuBounds.right <= anchorBounds.left -> {
                1f
            }
            menuBounds.width == 0 -> {
                0f
            }
            else -> {
                val intersectionCenter =
                    (max(anchorBounds.left, menuBounds.left) + min(anchorBounds.right, menuBounds.right)) / 2
                (intersectionCenter - menuBounds.left).toFloat() / menuBounds.width
            }
        }
    val pivotY =
        when {
            menuBounds.top >= anchorBounds.bottom -> {
                0f
            }
            menuBounds.bottom <= anchorBounds.top -> {
                1f
            }
            menuBounds.height == 0 -> {
                0f
            }
            else -> {
                val intersectionCenter =
                    (max(anchorBounds.top, menuBounds.top) + min(anchorBounds.bottom, menuBounds.bottom)) / 2
                (intersectionCenter - menuBounds.top).toFloat() / menuBounds.height
            }
        }
    return TransformOrigin(pivotX, pivotY)
}
