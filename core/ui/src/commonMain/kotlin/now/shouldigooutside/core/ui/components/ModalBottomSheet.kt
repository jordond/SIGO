package now.shouldigooutside.core.ui.components

import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CornerBasedShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.composeunstyled.DragHandle
import com.composeunstyled.DrawerPanelAlignment
import com.composeunstyled.DrawerScope
import com.composeunstyled.Overlay
import com.composeunstyled.Panel
import com.composeunstyled.UnstyledDrawer
import com.composeunstyled.Viewport
import kotlinx.coroutines.launch
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.LocalContainerColor
import now.shouldigooutside.core.ui.LocalContentColor
import now.shouldigooutside.core.ui.components.bottomsheet.SheetAnimationSpec
import now.shouldigooutside.core.ui.components.bottomsheet.SheetBackOverride
import now.shouldigooutside.core.ui.components.bottomsheet.SheetState
import now.shouldigooutside.core.ui.components.bottomsheet.SheetValue
import now.shouldigooutside.core.ui.components.bottomsheet.rememberModalBottomSheetState
import now.shouldigooutside.core.ui.contentColorFor
import now.shouldigooutside.core.ui.preview.AppPreview

/**
 * A modal bottom sheet, shown while [isVisible] is true.
 *
 * @param onDismissRequest Called once each time the sheet has finished closing after it was
 *   opening or open, however that happened: a scrim tap, a drag, Back, the drag handle, and also a
 *   programmatic [SheetState.hide]. It is not only for user dismissals, and the bottom sheet
 *   navigator relies on that to pop its entry. A caller that hides the sheet itself and also
 *   clears [isVisible] gets the callback as well.
 * @param sheetGesturesEnabled Whether dragging the sheet, or the drag handle's accessibility
 *   actions, can dismiss it. The handle still closes it on a tap.
 */
@Composable
public fun ModalBottomSheet(
    modifier: Modifier = Modifier,
    sheetState: SheetState = rememberModalBottomSheetState(),
    isVisible: Boolean,
    onDismissRequest: () -> Unit,
    sheetGesturesEnabled: Boolean = true,
    dragHandle: @Composable (() -> Unit)? = { BottomSheetDefaults.DragHandle() },
    containerColor: Color = LocalContainerColor.current,
    contentColor: Color = contentColorFor(containerColor),
    border: Boolean = true,
    content: @Composable ColumnScope.() -> Unit,
) {
    if (!isVisible) return

    val currentOnDismissRequest by rememberUpdatedState(onDismissRequest)
    val scrimColor = AppTheme.colors.scrim

    // Attach before the effects below run, they only move a sheet that is in composition.
    DisposableEffect(sheetState) {
        sheetState.attach()
        onDispose { sheetState.detach() }
    }
    LaunchedEffect(sheetState) { sheetState.present() }
    LaunchedEffect(sheetState.drawerState) { sheetState.trackShown(sheetState.drawerState) }
    LaunchedEffect(sheetState) { sheetState.reportDismissals { currentOnDismissRequest() } }

    // Keyed on the drawer state: a sheet that has to start over gets a drawer state of its own.
    key(sheetState.drawerState) {
        UnstyledDrawer(
            state = sheetState.drawerState,
            gesturesEnabled = sheetGesturesEnabled,
            overlay = {
                Overlay(
                    modifier = Modifier.fillMaxSize().background(scrimColor),
                    enter = fadeIn(SheetAnimationSpec),
                    exit = fadeOut(SheetAnimationSpec),
                )
            },
        ) {
            // While hidden the drawer composes its content in place, wherever the sheet is called
            // from: with unbounded constraints inside a scrolling parent, and a second time once the
            // modal opens. The drawer only does that while it is not presented, so composing the
            // sheet only while it is leaves the modal as the one place it is composed, and the window
            // whose insets it has to respect.
            if (sheetState.isPresented || LocalInspectionMode.current) {
                SheetViewport(
                    sheetState = sheetState,
                    modifier = modifier,
                    sheetGesturesEnabled = sheetGesturesEnabled,
                    dragHandle = dragHandle,
                    containerColor = containerColor,
                    contentColor = contentColor,
                    border = border,
                    content = content,
                )
            }
        }
    }
}

@Composable
private fun DrawerScope.SheetViewport(
    sheetState: SheetState,
    modifier: Modifier,
    sheetGesturesEnabled: Boolean,
    dragHandle: @Composable (() -> Unit)?,
    containerColor: Color,
    contentColor: Color,
    border: Boolean,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = BottomSheetDefaults.ModalBottomSheetShape
    val contentWindowInsets = BottomSheetDefaults.parent.windowInsets
    val ime = WindowInsets.ime
    val scope = rememberCoroutineScope()

    SheetBackOverride(enabled = sheetState.currentValue == SheetValue.Hidden) {
        scope.launch { sheetState.navigateBack() }
    }

    // The drawer's Back callback outranks the keyboard's, so without this Back with the keyboard
    // up would close the sheet as well. Back closes only the keyboard, as it did before.
    // https://github.com/composablehorizons/compose-unstyled/issues/624
    val keyboardController = LocalSoftwareKeyboardController.current
    val isImeVisible = ime.getBottom(LocalDensity.current) > 0
    SheetBackOverride(enabled = isImeVisible) {
        keyboardController?.hide()
    }

    // The sheet is its own window, nothing resizes it for the keyboard, so the viewport stops
    // above the IME. The inset is then consumed so the content does not pad for it twice.
    Viewport(
        modifier = Modifier.fillMaxSize(),
        panelAlignment = DrawerPanelAlignment.Center,
        windowInsets = ime,
    ) {
        Panel(
            modifier = modifier
                .widthIn(max = BottomSheetDefaults.parent.SheetMaxWidth)
                .fillMaxWidth()
                .consumeWindowInsets(ime),
        ) {
            Column(
                Modifier
                    .fillMaxWidth()
                    .background(color = containerColor, shape = shape)
                    .then(
                        if (border) Modifier.brutalBorder(shape = shape, width = 8.dp) else Modifier,
                    ).windowInsetsPadding(contentWindowInsets),
            ) {
                if (dragHandle != null) {
                    val handleModifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .clickable(interactionSource = null, indication = null) {
                            sheetState.drawerState.targetValue = SheetValue.Hidden
                        }
                    if (sheetGesturesEnabled) {
                        // Adds the dismiss, expand and collapse actions and focus.
                        DragHandle(modifier = handleModifier) { dragHandle() }
                    } else {
                        Box(handleModifier) { dragHandle() }
                    }
                }
                CompositionLocalProvider(
                    LocalContainerColor provides containerColor,
                    LocalContentColor provides contentColor,
                ) {
                    content()
                }
            }
        }
    }
}

internal object BottomSheetDefaults {
    val parent = now.shouldigooutside.core.ui.components.bottomsheet.BottomSheetDefaults

    private val DragHandleHeight = 8.dp
    private val DragHandleWidth = 42.dp
    private val DragHandleShape = RoundedCornerShape(10)
    private val DragHandlePadding = 12.dp
    val ModalBottomSheetShape: CornerBasedShape
        @Composable get() = AppTheme.shapes.large.copy(bottomStart = CornerSize(0), bottomEnd = CornerSize(0))

    @Composable
    fun DragHandle() {
        Box(
            modifier =
                Modifier
                    .padding(DragHandlePadding)
                    .background(color = Color.Unspecified, shape = RoundedCornerShape(12.dp)),
        ) {
            Spacer(
                Modifier
                    .size(width = DragHandleWidth, height = DragHandleHeight)
                    .background(color = LocalContentColor.current, shape = DragHandleShape),
            )
        }
    }
}

@Composable
private fun ModalBottomSheetPreview() {
    ModalBottomSheet(isVisible = true, onDismissRequest = { }) {
        Column {
            Text("Hello bottom sheet")
            Spacer(modifier = Modifier.height(300.dp))
        }
    }
}

@Preview
@Composable
internal fun ModalBottomSheetLightPreview() {
    AppPreview { ModalBottomSheetPreview() }
}

@Preview
@Composable
internal fun ModalBottomSheetDarkPreview() {
    AppPreview(isDarkTheme = true) { ModalBottomSheetPreview() }
}
