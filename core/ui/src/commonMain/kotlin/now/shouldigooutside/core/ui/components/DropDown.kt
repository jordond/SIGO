package now.shouldigooutside.core.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.platform.WindowInfo
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.round
import com.composeunstyled.DropdownMenuPanel
import com.composeunstyled.UnstyledDropdownMenu
import com.composeunstyled.UnstyledDropdownMenuItem
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.LocalContentColor
import now.shouldigooutside.core.ui.foundation.ProvideTextStyle
import now.shouldigooutside.core.ui.foundation.ripple
import kotlin.math.max
import kotlin.math.min

/**
 * A menu of choices shown on a temporary surface next to the [anchor], which opens it.
 *
 * The menu is shown in a window of its own and moves to stay on screen. The [anchor] is laid out
 * in place, and [modifier] is applied to its container. The menu opens below the anchor, aligned
 * to its start. When it does not fit there it tries the end alignment, then above the anchor, then
 * the window edge nearest to the anchor, always keeping [MenuVerticalMargin] (or the system bars,
 * when larger) between the menu and the top and bottom edges of the window. A menu taller than
 * that space scrolls.
 *
 * [onExpandedChange] is called with `false` when the menu should close, for example on a tap
 * outside the menu, when the back key is pressed, or when an item is clicked, and with `true` when
 * the focused anchor is activated from the keyboard (Enter, Space, Up or Down). Clicking the
 * anchor with a pointer is the anchor's own business.
 *
 * @param expanded whether the menu is expanded or not
 * @param onExpandedChange called when the user requests to open or close the menu
 * @param anchor the content the menu is positioned against, typically the button that opens it
 * @param modifier [Modifier] to be applied to the anchor's container
 * @param offset [DpOffset] from the original position of the menu. The x offset respects the layout
 *   direction, the y offset is the gap below the anchor.
 * @param scrollState a [ScrollState] to used by the menu's content for items vertical scrolling
 * @param shape the shape of the menu
 * @param containerColor the container color of the menu
 * @param elevation the elevation for the shadow below the menu
 * @param border the border to draw around the container of the menu. Pass `null` for no border.
 * @param content the content of this dropdown menu, typically a [DropdownMenuItem]
 */
@Composable
public fun DropdownMenu(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    anchor: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 12.dp),
    scrollState: ScrollState = rememberScrollState(),
    shape: Shape = MenuDefaults.shape,
    containerColor: Color = MenuDefaults.containerColor,
    elevation: Dp = MenuDefaults.Elevation,
    border: BorderStroke? = BrutalDefaults.Border,
    content: @Composable ColumnScope.() -> Unit,
) {
    val density = LocalDensity.current
    val windowInfo = LocalWindowInfo.current
    val insets = WindowInsets.safeDrawing
    val geometry = remember { MenuGeometry() }
    // Written from the menu's layout pass, so the menu is recomposed once when its placement is
    // known, not for every layout change.
    var placement by remember(offset, density) {
        mutableStateOf(
            with(density) {
                MenuPlacement(
                    sideOffset = offset.y.roundToPx(),
                    alignmentOffset = offset.x.roundToPx(),
                    transformOrigin = TransformOrigin(0f, 0f),
                )
            },
        )
    }

    UnstyledDropdownMenu(
        expanded = expanded,
        onExpandedChange = onExpandedChange,
        modifier = modifier,
        sideOffset = with(density) { placement.sideOffset.toDp() },
        alignmentOffset = with(density) { placement.alignmentOffset.toDp() },
        panel = {
            DropdownMenuPanel(
                modifier = Modifier
                    .menuPlacement(
                        geometry = geometry,
                        windowInfo = windowInfo,
                        insets = insets,
                        offset = offset,
                        onPlacement = { placement = it },
                    )
                    // The library closes the menu on any tap nothing consumed; taps on the menu
                    // itself, such as its border or dividers, must not.
                    .pointerInput(Unit) { detectTapGestures { } },
                enter = scaleIn(
                    animationSpec = tween(MenuAnimationMillis, easing = FastOutSlowInEasing),
                    initialScale = CLOSED_SCALE_TARGET,
                    transformOrigin = placement.transformOrigin,
                ),
                exit = scaleOut(
                    animationSpec = tween(MenuAnimationMillis, easing = FastOutSlowInEasing),
                    targetScale = CLOSED_SCALE_TARGET,
                    transformOrigin = placement.transformOrigin,
                ),
            ) {
                BrutalContainer(
                    shape = shape,
                    elevation = elevation,
                ) {
                    Surface(
                        shape = shape,
                        color = containerColor,
                        shadowElevation = elevation,
                        border = border,
                    ) {
                        Column(
                            modifier = Modifier
                                .padding(vertical = DropdownMenuVerticalPadding)
                                .width(IntrinsicSize.Max)
                                .verticalScroll(scrollState),
                            content = content,
                        )
                    }
                }
            }
        },
        anchor = {
            Box(
                Modifier.onGloballyPositioned {
                    val position = it.positionInWindow().round()
                    geometry.anchorBounds = IntRect(position, it.size)
                },
            ) {
                anchor()
            }
        },
    )
}

/** The bounds of the anchor, which are only read when the menu is laid out. */
private class MenuGeometry {
    var anchorBounds: IntRect = IntRect.Zero
}

/**
 * Bounds the menu's height to the window less the margins, then works out where it belongs from
 * its measured size and reports it through [onPlacement] when that changes.
 */
private fun Modifier.menuPlacement(
    geometry: MenuGeometry,
    windowInfo: WindowInfo,
    insets: WindowInsets,
    offset: DpOffset,
    onPlacement: (MenuPlacement) -> Unit,
): Modifier =
    layout { measurable, constraints ->
        val windowSize = windowInfo.containerSize
        val menuInsets = MenuInsets(
            left = insets.getLeft(this, layoutDirection),
            top = insets.getTop(this),
            right = insets.getRight(this, layoutDirection),
            bottom = insets.getBottom(this),
        )
        val margin = MenuVerticalMargin.roundToPx()
        val availableHeight =
            windowSize.height - max(margin, menuInsets.top) - max(margin, menuInsets.bottom)
        val placeable = measurable.measure(
            constraints.copy(
                maxHeight = min(constraints.maxHeight, availableHeight.coerceAtLeast(constraints.minHeight)),
            ),
        )
        val anchorBounds = geometry.anchorBounds
        val menuSize = IntSize(placeable.width, placeable.height)
        val position = calculateMenuPosition(
            anchorBounds = anchorBounds,
            windowSize = windowSize,
            menuSize = menuSize,
            layoutDirection = layoutDirection,
            offset = IntOffset(offset.x.roundToPx(), offset.y.roundToPx()),
            verticalMargin = margin,
            insets = menuInsets,
        )
        onPlacement(calculateMenuPlacement(position, anchorBounds, menuSize, layoutDirection))
        layout(placeable.width, placeable.height) { placeable.place(0, 0) }
    }

/**
 * An item of a [DropdownMenu]. Clicking it calls [onClick] and then closes the menu.
 *
 * @param text text of the menu item
 * @param onClick called when this menu item is clicked
 * @param modifier the [Modifier] to be applied to this menu item
 * @param leadingIcon optional leading icon to be displayed at the beginning of the item's text
 * @param trailingIcon optional trailing icon to be displayed at the end of the item's text. This
 *   trailing icon slot can also accept [Text] to indicate a keyboard shortcut.
 * @param enabled controls the enabled state of this menu item. When `false`, this component will
 *   not respond to user input, and it will appear visually disabled.
 * @param colors [MenuItemColors] that will be used to resolve the colors used for this menu item in
 *   different states. See [MenuDefaults.itemColors].
 * @param contentPadding the padding applied to the content of this menu item
 * @param interactionSource an optional hoisted [MutableInteractionSource] for observing and
 *   emitting [Interaction]s for this menu item.
 */
@Composable
public fun DropdownMenuItem(
    text: @Composable () -> Unit,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: @Composable (() -> Unit)? = null,
    trailingIcon: @Composable (() -> Unit)? = null,
    enabled: Boolean = true,
    colors: MenuItemColors = MenuDefaults.itemColors(),
    contentPadding: PaddingValues = MenuDefaults.DropdownMenuItemContentPadding,
    interactionSource: MutableInteractionSource? = null,
) {
    UnstyledDropdownMenuItem(
        onClick = onClick,
        modifier = modifier
            .fillMaxWidth()
            // Preferred min and max width used during the intrinsic measurement.
            .sizeIn(
                minWidth = DropdownMenuItemDefaultMinWidth,
                maxWidth = DropdownMenuItemDefaultMaxWidth,
            ),
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(bounded = true),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = MenuListItemContainerHeight)
                .padding(contentPadding),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ProvideTextStyle(AppTheme.typography.label1) {
                if (leadingIcon != null) {
                    CompositionLocalProvider(
                        LocalContentColor provides colors.leadingIconColor(enabled),
                    ) {
                        Box(Modifier.defaultMinSize(minWidth = MenuDefaults.LeadingIconSize)) {
                            leadingIcon()
                        }
                    }
                }
                CompositionLocalProvider(LocalContentColor provides colors.textColor(enabled)) {
                    Box(
                        Modifier
                            .weight(1f)
                            .padding(
                                start = if (leadingIcon != null) DropdownMenuItemHorizontalPadding else 0.dp,
                                end = if (trailingIcon != null) DropdownMenuItemHorizontalPadding else 0.dp,
                            ),
                    ) {
                        text()
                    }
                }
                if (trailingIcon != null) {
                    CompositionLocalProvider(
                        LocalContentColor provides colors.trailingIconColor(enabled),
                    ) {
                        Box(Modifier.defaultMinSize(minWidth = MenuDefaults.TrailingIconSize)) {
                            trailingIcon()
                        }
                    }
                }
            }
        }
    }
}

private const val MenuAnimationMillis = 300
private val MenuListItemContainerHeight = 48.dp
internal val DropdownMenuItemHorizontalPadding = 12.dp
private val DropdownMenuVerticalPadding = 0.dp
private val DropdownMenuItemDefaultMinWidth = 150.dp
private val DropdownMenuItemDefaultMaxWidth = 280.dp
private const val CLOSED_SCALE_TARGET = 0f
