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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.Saver
import androidx.compose.runtime.saveable.rememberSaveable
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
 * A state only means something while a sheet using it is in composition. When the last sheet
 * using it leaves composition the state is reset to [SheetValue.Hidden] (the drawer state behind it
 * is replaced, so no value change is requested and [confirmValueChange] is not asked), and the next
 * sheet animates in from the edge. An open sheet is saved across Android activity recreation and
 * comes back open without animating; see [rememberModalBottomSheetState].
 */
@Stable
public class SheetState internal constructor(
    initialValue: SheetValue,
    confirmValueChange: (SheetValue) -> Boolean,
) {
    internal var confirmValueChange: (SheetValue) -> Boolean = confirmValueChange

    private var attachCount: Int by mutableIntStateOf(0)

    /**
     * The drawer state behind the sheet. It is replaced, never rewound, whenever the sheet has to
     * start over: when the last sheet using this state leaves composition, and when a sheet is
     * hidden before it was ever on screen. The drawer cannot be hidden before a viewport has
     * measured it, so such a state would never settle.
     */
    internal var drawerState: UnstyledDrawerState<SheetValue> by mutableStateOf(newDrawerState(initialValue))
        private set

    private fun newDrawerState(initialValue: SheetValue) =
        UnstyledDrawerState(
            initialValue = initialValue,
            snapPoints = SheetSnapPoints,
            animationSpec = SheetAnimationSpec,
            dismissAnimationSpec = SheetAnimationSpec,
            confirmValueChange = { change -> accepts(change.targetValue) },
        )

    /** Whether a sheet using this state is in composition. */
    internal val isAttached: Boolean
        get() = attachCount > 0

    /** The value the sheet is resting at, or was resting at before a drag or animation began. */
    public val currentValue: SheetValue
        get() = drawerState.currentValue

    /** The value the sheet is moving towards, or [currentValue] when it is at rest. */
    public val targetValue: SheetValue
        get() = drawerState.targetValue

    /**
     * Whether a sheet using this state is in composition and anywhere other than fully hidden
     * and at rest: true from the moment it starts opening until it has finished hiding, also
     * when it is hidden again before it finished opening.
     */
    public val isVisible: Boolean
        get() = isAttached &&
            (
                currentValue != SheetValue.Hidden ||
                    targetValue != SheetValue.Hidden ||
                    !drawerState.isIdle
            )

    /**
     * Whether the drawer shows its modal, which is the drawer's own visibility rule: a value
     * other than hidden, or a panel still on its way out. The sheet is composed only then, so the
     * drawer's hidden in-place host never composes it. Nothing else is part of it, deliberately:
     * the drawer unmounts its modal when this is false, and a sheet that is not presented
     * is never asked to move, see [accepts] and [moveTo].
     */
    internal val isPresented: Boolean
        get() = drawerState.currentValue != SheetValue.Hidden ||
            drawerState.targetValue != SheetValue.Hidden ||
            drawerState.offset > PanelVisibleThreshold

    /** Whether any part of the panel has been on screen, or it is settled open. */
    private val isShown: Boolean
        get() = drawerState.currentValue != SheetValue.Hidden ||
            drawerState.offset > PanelVisibleThreshold

    /**
     * Whether a request to move to [target] may go ahead. Hidden is refused while the panel is
     * not on screen: the drawer only settles after a viewport measured it, and a viewport
     * is only composed while the drawer is presented, which hidden is not. A sheet hidden that
     * early is reset by [moveTo] instead.
     */
    private fun accepts(target: SheetValue): Boolean =
        (target != SheetValue.Hidden || isShown) && confirmValueChange(target)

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
     * leaves). Only moves while a sheet using this state is in composition. A sheet that is hidden
     * before any of it was on screen is reset and returns at once.
     */
    public suspend fun hide() {
        moveTo(SheetValue.Hidden)
    }

    private suspend fun moveTo(value: SheetValue) {
        if (!isAttached) return
        if (value == SheetValue.Hidden && !isShown) {
            // Nothing to animate out. Whatever is pending is dropped with the drawer state.
            if (!drawerState.isAtRest(SheetValue.Hidden)) drawerState = newDrawerState(SheetValue.Hidden)
            return
        }
        val drawer = drawerState
        drawer.targetValue = value
        if (drawer.targetValue != value) return
        snapshotFlow {
            !isAttached ||
                drawerState !== drawer ||
                drawer.targetValue != value ||
                drawer.isAtRest(value)
        }.first { it }
    }

    private fun UnstyledDrawerState<SheetValue>.isAtRest(value: SheetValue) =
        isIdle && currentValue == value && targetValue == value

    internal fun attach() {
        attachCount++
    }

    /** Resets the state to hidden once the last sheet using it is gone. */
    internal fun detach() {
        attachCount = (attachCount - 1).coerceAtLeast(0)
        if (attachCount == 0) drawerState = newDrawerState(SheetValue.Hidden)
    }

    /**
     * Animate the sheet in from hidden. Waits for a sheet that is still animating out to finish,
     * and joins one that is already opening or open.
     */
    internal suspend fun present() {
        snapshotFlow {
            drawerState.targetValue == SheetValue.Expanded ||
                (drawerState.isIdle && drawerState.currentValue == SheetValue.Hidden)
        }.first { it }
        show()
    }

    /**
     * Calls [onDismissed] once each time a sheet that was opening or open ends up hidden and at
     * rest, however that happened: a scrim tap, a drag, Back or [hide]. The drawer's own
     * `onDismissed` is not used, it misses dismissals that start before the open animation ends.
     */
    internal suspend fun reportDismissals(onDismissed: () -> Unit) {
        var opened = false
        snapshotFlow { isVisible }.distinctUntilChanged().collect { visible ->
            if (visible) {
                opened = true
            } else if (opened) {
                opened = false
                onDismissed()
            }
        }
    }
}

/** The drawer's own threshold, in pixels, for a panel counting as on screen. */
private const val PanelVisibleThreshold = 0.5f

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
 * Create and remember a [SheetState] for a modal bottom sheet.
 *
 * An open sheet is saved: after the activity is recreated (a dark mode, language or font size
 * change, or process death) the sheet comes back open, without animating in again. A sheet that
 * was hidden, or animating out, comes back hidden.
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
        saver = Saver<SheetState, Boolean>(
            save = {
                it.isAttached && it.currentValue == SheetValue.Expanded &&
                    it.targetValue == SheetValue.Expanded
            },
            restore = { open ->
                SheetState(
                    initialValue = if (open) SheetValue.Expanded else SheetValue.Hidden,
                    confirmValueChange = confirmValueChange,
                )
            },
        ),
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

/** What the old sheet's `DefaultSpatial` and `FastEffects` motion tokens both resolved to. */
internal val SheetAnimationSpec = tween<Float>(durationMillis = 300, easing = FastOutSlowInEasing)
