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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.composeunstyled.DrawerSnapPoint
import com.composeunstyled.DrawerSnapPoints
import com.composeunstyled.UnstyledDrawerState
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import now.shouldigooutside.core.ui.AppTheme

/**
 * State of a modal bottom sheet, a thin layer over the Compose Unstyled drawer state.
 *
 * The sheet only has two resting values: [SheetValue.Hidden] and [SheetValue.Expanded].
 *
 * A state only means something while a sheet using it is in composition. A sheet that leaves
 * composition puts the state back to [SheetValue.Hidden], so the next one animates in from the
 * edge. For the same reason the state is not saved: a sheet restored after process death starts
 * hidden and animates in again.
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
        dismissAnimationSpec = SheetAnimationSpec,
        confirmValueChange = { change -> this.confirmValueChange(change.targetValue) },
    )

    /** Whether a sheet using this state is in composition. */
    internal var isAttached: Boolean by mutableStateOf(false)
        private set

    /** The value the sheet is resting at, or was resting at before a drag or animation began. */
    public val currentValue: SheetValue
        get() = drawerState.currentValue

    /** The value the sheet is moving towards, or [currentValue] when it is at rest. */
    public val targetValue: SheetValue
        get() = drawerState.targetValue

    /**
     * Whether the sheet is anywhere other than fully hidden: true from the moment it starts
     * opening until it has finished hiding.
     */
    public val isVisible: Boolean
        get() = currentValue != SheetValue.Hidden || targetValue != SheetValue.Hidden

    /** Whether the drawer has anything to show: [isVisible], or a panel still on its way out. */
    internal val isPresented: Boolean
        get() = isVisible || drawerState.offset > 0.5f

    /**
     * Animate the sheet in. Returns once the sheet rests, immediately when [confirmValueChange]
     * vetoes the change, or when no sheet using this state is in composition (or the last one
     * leaves). Only moves while a sheet using this state is in composition.
     */
    public suspend fun show() {
        moveTo(SheetValue.Expanded)
    }

    /**
     * Animate the sheet out. Returns once the sheet rests, immediately when [confirmValueChange]
     * vetoes the change, or when no sheet using this state is in composition (or the last one
     * leaves). Only moves while a sheet using this state is in composition.
     */
    public suspend fun hide() {
        moveTo(SheetValue.Hidden)
    }

    private suspend fun moveTo(value: SheetValue) {
        if (!isAttached) return
        drawerState.targetValue = value
        if (drawerState.targetValue != value) return
        snapshotFlow {
            !isAttached ||
                drawerState.targetValue != value ||
                (drawerState.isIdle && drawerState.currentValue == value)
        }.first { it }
    }

    internal fun attach() {
        isAttached = true
    }

    /** Leaves the state hidden for the next sheet, wherever this one was left. */
    internal fun detach() {
        isAttached = false
        drawerState.jumpTo(SheetValue.Hidden)
    }

    /**
     * Animate the sheet in from hidden. A state left open by an earlier sheet is first put back
     * at hidden, unless [confirmValueChange] vetoes that.
     */
    internal suspend fun present() {
        if (isVisible) {
            drawerState.jumpTo(SheetValue.Hidden)
            if (targetValue != SheetValue.Hidden) return
        }
        snapshotFlow { drawerState.isIdle && currentValue == SheetValue.Hidden }.first { it }
        show()
    }

    /**
     * Calls [onDismissed] once each time a sheet that was opening or open ends up hidden and at
     * rest, however that happened: a scrim tap, a drag, Back or [hide]. The drawer's own
     * `onDismissed` is not used, it misses dismissals that start before the open animation ends.
     */
    internal suspend fun reportDismissals(onDismissed: () -> Unit) {
        var opened = false
        snapshotFlow {
            when {
                isVisible -> DismissPhase.Open
                drawerState.isIdle -> DismissPhase.Hidden
                else -> DismissPhase.Closing
            }
        }.distinctUntilChanged().collect { phase ->
            when (phase) {
                DismissPhase.Open -> opened = true
                DismissPhase.Closing -> Unit
                DismissPhase.Hidden -> if (opened) {
                    opened = false
                    onDismissed()
                }
            }
        }
    }

    private enum class DismissPhase { Open, Closing, Hidden }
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
 * The state is not saved across process death: it only describes a sheet that is on screen, and
 * one restored by its caller animates in again from hidden.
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
    val state = remember {
        SheetState(initialValue = SheetValue.Hidden, confirmValueChange = confirmValueChange)
    }
    SideEffect { state.confirmValueChange = confirmValueChange }
    return state
}

private val SheetSnapPoints = DrawerSnapPoints<SheetValue> {
    SheetValue.Hidden at DrawerSnapPoint.Zero
    SheetValue.Expanded at DrawerSnapPoint.ContentSize
}

/** What the old sheet's `DefaultSpatial` and `FastEffects` motion tokens both resolved to. */
internal val SheetAnimationSpec = tween<Float>(durationMillis = 300, easing = FastOutSlowInEasing)
