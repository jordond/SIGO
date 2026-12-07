package now.shouldigooutside.core.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.interaction.Interaction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.takeOrElse
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.roundToIntRect
import com.composeunstyled.DropdownMenuPanel
import com.composeunstyled.UnstyledDropdownMenu
import com.composeunstyled.UnstyledDropdownMenuItem
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.LocalContentColor
import now.shouldigooutside.core.ui.brutal
import now.shouldigooutside.core.ui.foundation.ProvideTextStyle
import now.shouldigooutside.core.ui.foundation.ripple
import now.shouldigooutside.core.ui.icons.AppIcons
import now.shouldigooutside.core.ui.icons.lucide.Check
import now.shouldigooutside.core.ui.icons.lucide.Droplet
import now.shouldigooutside.core.ui.icons.lucide.Settings
import now.shouldigooutside.core.ui.icons.lucide.Share
import now.shouldigooutside.core.ui.icons.lucide.Wind
import now.shouldigooutside.core.ui.preview.AppPreview
import kotlin.math.max
import kotlin.math.min

/**
 * A menu of choices shown on a temporary surface below the [anchor], which opens it.
 *
 * The menu is shown in a window of its own and moves to stay on screen. The [anchor] is laid out
 * in place, and [modifier] is applied to its container.
 *
 * [onDismissRequest] is called when the menu should close, for example on a tap outside the menu,
 * when the back key is pressed, or when an item is clicked.
 *
 * @param expanded whether the menu is expanded or not
 * @param onDismissRequest called when the user requests to dismiss the menu
 * @param anchor the content the menu is positioned against, typically the button that opens it
 * @param modifier [Modifier] to be applied to the anchor's container
 * @param offset [DpOffset] from the original position of the menu. The x offset respects the layout
 *   direction, the y offset is the gap below the anchor.
 * @param shape the shape of the menu
 * @param containerColor the container color of the menu
 * @param elevation the elevation for the shadow below the menu
 * @param border the border to draw around the container of the menu. Pass `null` for no border.
 * @param content the content of this dropdown menu, typically a [DropdownMenuItem]
 */
@Composable
public fun DropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    anchor: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    offset: DpOffset = DpOffset(0.dp, 12.dp),
    shape: Shape = MenuDefaults.shape,
    containerColor: Color = MenuDefaults.containerColor,
    elevation: Dp = MenuDefaults.Elevation,
    border: BorderStroke? = BrutalDefaults.Border,
    content: @Composable ColumnScope.() -> Unit,
) {
    var anchorBounds by remember { mutableStateOf(IntRect.Zero) }
    var menuBounds by remember { mutableStateOf(IntRect.Zero) }
    val transformOrigin = remember(anchorBounds, menuBounds) {
        calculateTransformOrigin(anchorBounds, menuBounds)
    }

    UnstyledDropdownMenu(
        expanded = expanded,
        onExpandedChange = { if (!it) onDismissRequest() },
        modifier = modifier,
        sideOffset = offset.y,
        alignmentOffset = offset.x,
        panel = {
            DropdownMenuPanel(
                modifier = Modifier.onGloballyPositioned {
                    menuBounds = it.boundsInWindow().roundToIntRect()
                },
                enter = scaleIn(
                    animationSpec = tween(MenuAnimationMillis, easing = FastOutSlowInEasing),
                    initialScale = CLOSED_SCALE_TARGET,
                    transformOrigin = transformOrigin,
                ),
                exit = scaleOut(
                    animationSpec = tween(MenuAnimationMillis, easing = FastOutSlowInEasing),
                    targetScale = CLOSED_SCALE_TARGET,
                    transformOrigin = transformOrigin,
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
                                .width(IntrinsicSize.Max),
                            content = content,
                        )
                    }
                }
            }
        },
        anchor = {
            Box(
                Modifier.onGloballyPositioned {
                    anchorBounds = it.boundsInWindow().roundToIntRect()
                },
            ) {
                anchor()
            }
        },
    )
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

/** Contains default values used for [DropdownMenu] and [DropdownMenuItem]. */
public object MenuDefaults {
    /** The default shadow elevation for a menu. */
    public val Elevation: Dp = BrutalElevationDefaults.Medium.default

    /** The default shape for a menu. */
    public val shape: CornerBasedShape
        @Composable get() = AppTheme.shapes.small

    /** The default container color for a menu. */
    public val containerColor: Color
        @Composable get() = AppTheme.colors.brutal.yellow.low

    public val LeadingIconSize: Dp = 24.dp
    public val TrailingIconSize: Dp = 24.dp

    /**
     * Creates a [MenuItemColors] that represents the default text and icon colors used in a
     * [DropdownMenuItemContent].
     *
     * @param textColor the text color of this [DropdownMenuItemContent] when enabled
     * @param leadingIconColor the leading icon color of this [DropdownMenuItemContent] when enabled
     * @param trailingIconColor the trailing icon color of this [DropdownMenuItemContent] when enabled
     * @param disabledTextColor the text color of this [DropdownMenuItemContent] when not enabled
     * @param disabledLeadingIconColor the leading icon color of this [DropdownMenuItemContent] when not enabled
     * @param disabledTrailingIconColor the trailing icon color of this [DropdownMenuItemContent] when not enabled
     */
    @Composable
    public fun itemColors(
        textColor: Color = AppTheme.colors.onSurface,
        leadingIconColor: Color = AppTheme.colors.onSurface,
        trailingIconColor: Color = AppTheme.colors.onSurface,
        disabledTextColor: Color = AppTheme.colors.textDisabled,
        disabledLeadingIconColor: Color = AppTheme.colors.textDisabled,
        disabledTrailingIconColor: Color = AppTheme.colors.textDisabled,
    ): MenuItemColors =
        MenuItemColors(
            textColor = textColor,
            leadingIconColor = leadingIconColor,
            trailingIconColor = trailingIconColor,
            disabledTextColor = disabledTextColor,
            disabledLeadingIconColor = disabledLeadingIconColor,
            disabledTrailingIconColor = disabledTrailingIconColor,
        )

    /** Default padding used for [DropdownMenuItem]. */
    public val DropdownMenuItemContentPadding: PaddingValues =
        PaddingValues(horizontal = DropdownMenuItemHorizontalPadding, vertical = 0.dp)
}

/**
 * Represents the text and icon colors used in a menu item at different states.
 *
 * @param textColor the text color of this [DropdownMenuItemContent] when enabled
 * @param leadingIconColor the leading icon color of this [DropdownMenuItemContent] when enabled
 * @param trailingIconColor the trailing icon color of this [DropdownMenuItemContent] when enabled
 * @param disabledTextColor the text color of this [DropdownMenuItemContent] when not enabled
 * @param disabledLeadingIconColor the leading icon color of this [DropdownMenuItemContent] when not enabled
 * @param disabledTrailingIconColor the trailing icon color of this [DropdownMenuItemContent] when not enabled
 * @constructor create an instance with arbitrary colors. See [MenuDefaults.itemColors] for the default colors used in a [DropdownMenuItemContent].
 */
@Immutable
public class MenuItemColors(
    public val textColor: Color,
    public val leadingIconColor: Color,
    public val trailingIconColor: Color,
    public val disabledTextColor: Color,
    public val disabledLeadingIconColor: Color,
    public val disabledTrailingIconColor: Color,
) {
    /**
     * Returns a copy of this MenuItemColors, optionally overriding some of the values. This uses the Color.Unspecified to mean “use the value from the source”
     */
    public fun copy(
        textColor: Color = this.textColor,
        leadingIconColor: Color = this.leadingIconColor,
        trailingIconColor: Color = this.trailingIconColor,
        disabledTextColor: Color = this.disabledTextColor,
        disabledLeadingIconColor: Color = this.disabledLeadingIconColor,
        disabledTrailingIconColor: Color = this.disabledTrailingIconColor,
    ): MenuItemColors =
        MenuItemColors(
            textColor.takeOrElse { this.textColor },
            leadingIconColor.takeOrElse { this.leadingIconColor },
            trailingIconColor.takeOrElse { this.trailingIconColor },
            disabledTextColor.takeOrElse { this.disabledTextColor },
            disabledLeadingIconColor.takeOrElse { this.disabledLeadingIconColor },
            disabledTrailingIconColor.takeOrElse { this.disabledTrailingIconColor },
        )

    /**
     * Represents the text color for a menu item, depending on its [enabled] state.
     *
     * @param enabled whether the menu item is enabled
     */
    @Stable
    internal fun textColor(enabled: Boolean): Color = if (enabled) textColor else disabledTextColor

    /**
     * Represents the leading icon color for a menu item, depending on its [enabled] state.
     *
     * @param enabled whether the menu item is enabled
     */
    @Stable
    internal fun leadingIconColor(enabled: Boolean): Color =
        if (enabled) leadingIconColor else disabledLeadingIconColor

    /**
     * Represents the trailing icon color for a menu item, depending on its [enabled] state.
     *
     * @param enabled whether the menu item is enabled
     */
    @Stable
    internal fun trailingIconColor(enabled: Boolean): Color =
        if (enabled) trailingIconColor else disabledTrailingIconColor

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        if (other == null || other !is MenuItemColors) return false

        if (textColor != other.textColor) return false
        if (leadingIconColor != other.leadingIconColor) return false
        if (trailingIconColor != other.trailingIconColor) return false
        if (disabledTextColor != other.disabledTextColor) return false
        if (disabledLeadingIconColor != other.disabledLeadingIconColor) return false
        if (disabledTrailingIconColor != other.disabledTrailingIconColor) return false

        return true
    }

    override fun hashCode(): Int {
        var result = textColor.hashCode()
        result = 31 * result + leadingIconColor.hashCode()
        result = 31 * result + trailingIconColor.hashCode()
        result = 31 * result + disabledTextColor.hashCode()
        result = 31 * result + disabledLeadingIconColor.hashCode()
        result = 31 * result + disabledTrailingIconColor.hashCode()
        return result
    }
}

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
                    (
                        max(anchorBounds.left, menuBounds.left) +
                            min(anchorBounds.right, menuBounds.right)
                    ) / 2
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
                    (
                        max(anchorBounds.top, menuBounds.top) +
                            min(anchorBounds.bottom, menuBounds.bottom)
                    ) / 2
                (intersectionCenter - menuBounds.top).toFloat() / menuBounds.height
            }
        }
    return TransformOrigin(pivotX, pivotY)
}

private const val MenuAnimationMillis = 300
private val MenuListItemContainerHeight = 48.dp
private val DropdownMenuItemHorizontalPadding = 12.dp
private val DropdownMenuVerticalPadding = 0.dp
private val DropdownMenuItemDefaultMinWidth = 150.dp
private val DropdownMenuItemDefaultMaxWidth = 280.dp
private const val CLOSED_SCALE_TARGET = 0f

@Preview
@Composable
private fun DropdownMenuPreview() {
    var expanded by remember { mutableStateOf(false) }
    AppPreview {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .wrapContentSize(Alignment.TopEnd)
                .padding(end = 24.dp),
        ) {
            DropdownMenu(
                expanded = expanded,
                offset = DpOffset(0.dp, 10.dp),
                onDismissRequest = { expanded = false },
                anchor = {
                    IconButton(onClick = { expanded = true }) {
                        Icon(icon = AppIcons.Lucide.Settings)
                    }
                },
            ) {
                DropdownMenuItem(
                    text = { Text("Item 1") },
                    leadingIcon = {
                        Icon(icon = AppIcons.Lucide.Droplet)
                    },
                    onClick = { expanded = false },
                )
                HorizontalDivider()

                DropdownMenuItem(
                    text = { Text("Item 3") },
                    trailingIcon = {
                        Icon(icon = AppIcons.Lucide.Wind)
                    },
                    onClick = { expanded = false },
                )
                HorizontalDivider()

                DropdownMenuItem(
                    text = { Text("Item 4") },
                    trailingIcon = {
                        Icon(icon = AppIcons.Lucide.Check)
                    },
                    leadingIcon = {
                        Icon(icon = AppIcons.Lucide.Share)
                    },
                    onClick = { expanded = false },
                )
                HorizontalDivider()

                DropdownMenuItem(
                    text = { Text("Item 5") },
                    onClick = { expanded = false },
                )
            }
        }
    }
}

@Preview
@Composable
private fun DropdownMenuItemPreview() {
    AppPreview {
        Column {
            DropdownMenu(
                expanded = true,
                onDismissRequest = {},
                anchor = { Text("Anchor") },
            ) {
                DropdownMenuItem(
                    text = { Text("Item 1") },
                    onClick = {},
                )

                DropdownMenuItem(
                    text = { Text("Item 3") },
                    onClick = {},
                )

                DropdownMenuItem(
                    text = { Text("Item 4") },
                    onClick = {},
                )

                DropdownMenuItem(
                    text = { Text("Item 5") },
                    onClick = {},
                )
            }
        }
    }
}
