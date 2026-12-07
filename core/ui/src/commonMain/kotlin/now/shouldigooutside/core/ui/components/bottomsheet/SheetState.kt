package now.shouldigooutside.core.ui.components.bottomsheet

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.DrawerSnapPoint
import com.composeunstyled.DrawerSnapPoints
import com.composeunstyled.UnstyledDrawerState
import now.shouldigooutside.core.ui.AppTheme

/**
 * State of a modal bottom sheet, a thin layer over the Compose Unstyled drawer state.
 *
 * The sheet only has two resting values: [SheetValue.Hidden] and [SheetValue.Expanded].
 */
@Stable
public class SheetState internal constructor(
    initialValue: SheetValue,
    confirmValueChange: (SheetValue) -> Boolean,
) {
    internal var confirmValueChange: (SheetValue) -> Boolean = confirmValueChange

    internal val drawerState: UnstyledDrawerState<SheetValue> = UnstyledDrawerState(
        initialValue = initialValue,
        snapPoints = SheetSnapPoints,
        animationSpec = SheetAnimationSpec,
        confirmValueChange = { change -> this.confirmValueChange(change.targetValue) },
    )

    /** The value the sheet is resting at, or was resting at before a drag or animation began. */
    public val currentValue: SheetValue
        get() = drawerState.currentValue

    /** The value the sheet is moving towards, or [currentValue] when it is at rest. */
    public val targetValue: SheetValue
        get() = drawerState.targetValue

    /** Whether the sheet is anywhere other than fully hidden. */
    public val isVisible: Boolean
        get() = currentValue != SheetValue.Hidden

    /**
     * Animate the sheet in. Returns once the sheet rests, or immediately when [confirmValueChange]
     * vetoes the change. Only moves while a sheet using this state is in composition.
     */
    public suspend fun show() {
        drawerState.animateTo(SheetValue.Expanded)
    }

    /**
     * Animate the sheet out. Returns once the sheet rests, or immediately when [confirmValueChange]
     * vetoes the change. Only moves while a sheet using this state is in composition.
     */
    public suspend fun hide() {
        drawerState.animateTo(SheetValue.Hidden)
    }

    internal companion object {
        fun saver(confirmValueChange: (SheetValue) -> Boolean): Saver<SheetState, Boolean> =
            Saver(
                save = { it.isVisible },
                restore = { visible ->
                    SheetState(
                        initialValue = if (visible) SheetValue.Expanded else SheetValue.Hidden,
                        confirmValueChange = confirmValueChange,
                    )
                },
            )
    }
}

public enum class SheetValue {
    Hidden,
    Expanded,
}

@Stable
public object BottomSheetDefaults {
    public val ExpandedShape: Shape
        @Composable get() = RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp)

    public val ContainerColor: Color
        @Composable get() = AppTheme.colors.surface

    public val ScrimColor: Color
        @Composable get() = AppTheme.colors.scrim.copy(alpha = 0.32f)

    public val SheetMaxWidth: Dp = 640.dp

    public val windowInsets: WindowInsets
        @Composable get() = WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom)
}

/**
 * Create and [androidx.compose.runtime.remember] a [SheetState] for a modal bottom sheet.
 *
 * @param skipPartiallyExpanded Kept for source compatibility. The sheet has no partially expanded
 *   state, so it always expands fully and hides completely.
 * @param confirmValueChange Optional callback invoked to confirm or veto a pending state change.
 */
@Composable
public fun rememberModalBottomSheetState(
    @Suppress("UNUSED_PARAMETER") skipPartiallyExpanded: Boolean = false,
    confirmValueChange: (SheetValue) -> Boolean = { true },
): SheetState {
    val state = rememberSaveable(
        saver = SheetState.saver(confirmValueChange),
    ) {
        SheetState(initialValue = SheetValue.Hidden, confirmValueChange = confirmValueChange)
    }
    SideEffect { state.confirmValueChange = confirmValueChange }
    return state
}

private val SheetSnapPoints = DrawerSnapPoints<SheetValue> {
    SheetValue.Hidden at DrawerSnapPoint.Zero
    SheetValue.Expanded at DrawerSnapPoint.ContentSize
}

internal val SheetAnimationSpec = tween<Float>(durationMillis = 300, easing = FastOutSlowInEasing)
