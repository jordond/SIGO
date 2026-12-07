package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.components.bottomsheet.SheetState
import now.shouldigooutside.core.ui.components.bottomsheet.SheetValue
import now.shouldigooutside.core.ui.components.bottomsheet.rememberModalBottomSheetState
import now.shouldigooutside.core.ui.navigation.bottomsheet.BottomSheetNavigator
import now.shouldigooutside.core.ui.navigation.bottomsheet.ModalBottomSheetLayout
import now.shouldigooutside.core.ui.navigation.bottomsheet.bottomSheet
import now.shouldigooutside.core.ui.navigation.bottomsheet.rememberBottomSheetNavigator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class SheetGestureTest {
    private fun ComposeUiTest.settle() = settleSheet()

    private fun ComposeUiTest.bodies(text: String = "sheet body") = sheetBodies(text)

    private fun interleave(
        requests: List<SheetValue>,
        expected: SheetValue,
    ) = runComposeUiTest {
        lateinit var state: SheetState
        lateinit var scope: CoroutineScope
        setContent {
            AppTheme(isDarkTheme = false) {
                state = rememberModalBottomSheetState()
                scope = rememberCoroutineScope()
                Box(Modifier.fillMaxSize())
                ModalBottomSheet(
                    sheetState = state,
                    isVisible = true,
                    onDismissRequest = { },
                ) { Text("sheet body") }
            }
        }
        settle()
        mainClock.autoAdvance = false
        val jobs: List<Job> = requests.map { value ->
            scope.launch { if (value == SheetValue.Hidden) state.hide() else state.show() }
        }
        repeat(4) { mainClock.advanceTimeByFrame() }
        mainClock.advanceTimeBy(1_500)
        mainClock.autoAdvance = true
        waitForIdle()

        assertTrue(jobs.all { it.isCompleted }, "every request must return")
        assertEquals(expected, state.currentValue)
        assertEquals(expected, state.targetValue)
        assertEquals(if (expected == SheetValue.Hidden) 0 else 1, bodies())
    }

    @Test
    fun hideShowHideSettlesHidden() =
        interleave(listOf(SheetValue.Hidden, SheetValue.Expanded, SheetValue.Hidden), SheetValue.Hidden)

    @Test
    fun hideShowSettlesExpanded() =
        interleave(listOf(SheetValue.Hidden, SheetValue.Expanded), SheetValue.Expanded)

    @Test
    fun showHideShowSettlesExpanded() =
        interleave(listOf(SheetValue.Expanded, SheetValue.Hidden, SheetValue.Expanded), SheetValue.Expanded)

    @Composable
    private fun GesturesOffSheet(
        gesturesEnabled: Boolean,
        state: SheetState,
        onDismiss: () -> Unit,
    ) {
        AppTheme(isDarkTheme = false) {
            Box(Modifier.fillMaxSize().testTag("screen"))
            ModalBottomSheet(
                sheetState = state,
                isVisible = true,
                onDismissRequest = onDismiss,
                sheetGesturesEnabled = gesturesEnabled,
                dragHandle = { Box(Modifier.size(48.dp)) },
            ) {
                Box(Modifier.size(200.dp).testTag("body")) { Text("sheet body") }
            }
        }
    }

    private fun ComposeUiTest.dismissActions() =
        onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.Dismiss)).fetchSemanticsNodes().size

    @Test
    fun disabledSheetGesturesNeitherDragNorExposeADismissAction() =
        runComposeUiTest {
            var dismissals = 0
            lateinit var state: SheetState
            setContent {
                state = rememberModalBottomSheetState()
                GesturesOffSheet(gesturesEnabled = false, state = state, onDismiss = { dismissals++ })
            }
            settle()
            val resting = state.drawerState.offset
            // The scrim's click-outside action is the only dismiss action, the handle adds none.
            assertEquals(1, dismissActions(), "the handle must not offer a dismiss action")

            onNodeWithTag("body").performTouchInput {
                swipe(Offset(centerX, top + 10f), Offset(centerX, bottom - 10f), durationMillis = 100)
            }
            settle()

            assertEquals(0, dismissals)
            assertEquals(SheetValue.Expanded, state.currentValue)
            assertEquals(resting, state.drawerState.offset)
        }

    @Test
    fun enabledSheetGesturesDragAndExposeADismissAction() =
        runComposeUiTest {
            var dismissals = 0
            lateinit var state: SheetState
            setContent {
                state = rememberModalBottomSheetState()
                GesturesOffSheet(gesturesEnabled = true, state = state, onDismiss = { dismissals++ })
            }
            settle()
            assertEquals(2, dismissActions(), "the scrim and the handle both offer a dismiss action")

            // The control for the disabled case: the same drag dismisses the sheet.
            onNodeWithTag("body").performTouchInput {
                swipe(Offset(centerX, top + 10f), Offset(centerX, bottom - 10f), durationMillis = 100)
            }
            settle()
            assertEquals(1, dismissals)
        }
}
