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
class SheetRegressionTest {
    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
    }

    private fun ComposeUiTest.bodies(text: String = "sheet body") =
        onAllNodesWithText(text).fetchSemanticsNodes().size

    /** Runs frames until the sheet counts as visible, so that a request that follows reaches it. */
    private fun ComposeUiTest.advanceUntilVisible(state: SheetState) {
        repeat(30) {
            if (state.isVisible) return
            mainClock.advanceTimeByFrame()
        }
        error("the sheet never became visible")
    }

    // Mirrors PreferencesBottomSheet -> PreferencesList -> AqiInfoSheet: a sheet called from inside a
    // scrolling parent must not compose its content there, where constraints are unbounded.
    @Test
    fun sheetInsideScrollingParentOpens() =
        runComposeUiTest {
            var visible by mutableStateOf(false)
            setContent {
                AppTheme(isDarkTheme = false) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text("row")
                        ModalBottomSheet(isVisible = visible, onDismissRequest = { visible = false }) {
                            Text("sheet body")
                        }
                    }
                }
            }
            waitForIdle()
            visible = true
            settle()
            assertEquals(1, bodies())
        }

    private fun earlyHide(
        framesAfterVisible: Int,
        scrolling: Boolean,
    ) = runComposeUiTest {
        var dismissals = 0
        lateinit var state: SheetState
        lateinit var scope: CoroutineScope
        var visible by mutableStateOf(false)
        setContent {
            AppTheme(isDarkTheme = false) {
                state = rememberModalBottomSheetState()
                scope = rememberCoroutineScope()
                val sheet: @Composable () -> Unit = {
                    ModalBottomSheet(
                        sheetState = state,
                        isVisible = visible,
                        onDismissRequest = { dismissals++ },
                    ) { Text("sheet body") }
                }
                if (scrolling) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text("row")
                        sheet()
                    }
                } else {
                    Box(Modifier.fillMaxSize()) { sheet() }
                }
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        visible = true
        advanceUntilVisible(state)
        repeat(framesAfterVisible) { mainClock.advanceTimeByFrame() }
        val hide = scope.launch { state.hide() }
        mainClock.advanceTimeBy(1_500)
        mainClock.autoAdvance = true
        waitForIdle()

        val label = "frames=$framesAfterVisible scrolling=$scrolling"
        assertTrue(hide.isCompleted, "hide must complete: $label")
        assertEquals(SheetValue.Hidden, state.currentValue, label)
        assertEquals(SheetValue.Hidden, state.targetValue, label)
        assertFalse(state.isVisible, label)
        assertEquals(0, bodies(), "no sheet content may be left composed: $label")
        assertEquals(1, dismissals, "one dismissal is reported: $label")
    }

    // The window and its viewport attach a few frames after the sheet is asked to open, and a hide
    // issued before they are measured used to leave the content composing in the drawer's in-place
    // host, which has unbounded constraints inside a scrolling parent.
    @Test
    fun hideAtEveryFrameOfTheOpeningInAScrollingParent() {
        for (frames in 0..8) earlyHide(frames, scrolling = true)
    }

    @Test
    fun hideAtEveryFrameOfTheOpeningInABoundedParent() {
        for (frames in 0..8) earlyHide(frames, scrolling = false)
    }

    // The sheet is removed and shown again within a few frames. The old drawer state must not leak
    // into the new sheet.
    private fun visibilityToggle(
        framesBeforeRemoval: Int,
        scrolling: Boolean,
    ) = runComposeUiTest {
        lateinit var state: SheetState
        var visible by mutableStateOf(false)
        setContent {
            AppTheme(isDarkTheme = false) {
                state = rememberModalBottomSheetState()
                val sheet: @Composable () -> Unit = {
                    ModalBottomSheet(sheetState = state, isVisible = visible, onDismissRequest = { }) {
                        Text("sheet body")
                    }
                }
                if (scrolling) {
                    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
                        Text("row")
                        sheet()
                    }
                } else {
                    Box(Modifier.fillMaxSize()) { sheet() }
                }
            }
        }
        waitForIdle()
        mainClock.autoAdvance = false
        visible = true
        advanceUntilVisible(state)
        repeat(framesBeforeRemoval) { mainClock.advanceTimeByFrame() }
        visible = false
        repeat(10) { mainClock.advanceTimeByFrame() }
        visible = true
        repeat(10) { mainClock.advanceTimeByFrame() }
        mainClock.advanceTimeBy(1_500)
        mainClock.autoAdvance = true
        waitForIdle()

        val label = "frames=$framesBeforeRemoval scrolling=$scrolling"
        assertEquals(SheetValue.Expanded, state.currentValue, label)
        assertEquals(1, bodies(), label)
    }

    @Test
    fun togglingVisibilityWithinFramesOfOpeningInAScrollingParent() {
        for (frames in 0..5) visibilityToggle(frames, scrolling = true)
    }

    @Test
    fun togglingVisibilityWithinFramesOfOpeningInABoundedParent() {
        for (frames in 0..5) visibilityToggle(frames, scrolling = false)
    }

    @Test
    fun scrimTapDuringOpenAnimationStillReportsDismissal() =
        runComposeUiTest {
            var visible by mutableStateOf(true)
            var dismissCount = 0
            lateinit var state: SheetState
            // Must be off before setContent, otherwise setContent idles until the open animation is done.
            mainClock.autoAdvance = false
            setContent {
                AppTheme(isDarkTheme = false) {
                    Box(Modifier.fillMaxSize().testTag("screen"))
                    state = rememberModalBottomSheetState()
                    ModalBottomSheet(
                        sheetState = state,
                        isVisible = visible,
                        onDismissRequest = {
                            dismissCount++
                            visible = false
                        },
                    ) { Text("sheet body") }
                }
            }
            advanceUntilPanelMoves(state)
            assertEquals(SheetValue.Hidden, state.currentValue)
            assertEquals(SheetValue.Expanded, state.targetValue)

            onNodeWithTag("screen").performTouchInput { click(topCenter) }
            mainClock.advanceTimeBy(2_000)
            mainClock.autoAdvance = true
            waitForIdle()

            assertEquals(SheetValue.Hidden, state.currentValue)
            assertEquals(1, dismissCount, "onDismissRequest must fire once the sheet has closed")
        }

    @Test
    fun navigatorPopsEntryWhenScrimTappedDuringOpen() =
        runComposeUiTest {
            lateinit var nav: NavHostController
            lateinit var navigator: BottomSheetNavigator
            mainClock.autoAdvance = false
            setContent {
                AppTheme(isDarkTheme = false) {
                    navigator = rememberBottomSheetNavigator(true)
                    nav = rememberNavController(navigator)
                    ModalBottomSheetLayout(navigator, Modifier.fillMaxSize()) {
                        NavHost(nav, "home") {
                            composable("home") {
                                Box(Modifier.fillMaxSize().testTag("screen")) { Text("home screen") }
                            }
                            bottomSheet("first") { Column { Text("first sheet") } }
                        }
                    }
                }
            }
            repeat(3) { mainClock.advanceTimeByFrame() }
            runOnUiThread { nav.navigate("first") }
            advanceUntilPanelMoves(navigator.sheetState)

            onNodeWithTag("screen").performTouchInput { click(topCenter) }
            mainClock.advanceTimeBy(2_000)
            mainClock.autoAdvance = true
            waitForIdle()

            assertEquals("home", nav.currentBackStackEntry?.destination?.route)
        }

    // The drawer composes its content in place while hidden. The sheet must not, or its content
    // would enter composition twice, once in the hidden host.
    @Test
    fun sheetContentIsComposedOnce() =
        runComposeUiTest {
            var visible by mutableStateOf(false)
            var enters = 0
            var effects = 0
            setContent {
                AppTheme(isDarkTheme = false) {
                    Box(Modifier.fillMaxSize())
                    ModalBottomSheet(isVisible = visible, onDismissRequest = { visible = false }) {
                        DisposableEffect(Unit) {
                            enters++
                            onDispose { }
                        }
                        LaunchedEffect(Unit) { effects++ }
                        Text("sheet body")
                    }
                }
            }
            visible = true
            settle()

            assertEquals(1, enters, "content entered composition more than once")
            assertEquals(1, effects, "content LaunchedEffect ran more than once")
            assertEquals(1, bodies())
        }

    @Test
    fun aDetachedStateReportsHiddenWhateverConfirmValueChangeSays() =
        runComposeUiTest {
            var visible by mutableStateOf(true)
            val asked = mutableListOf<SheetValue>()
            lateinit var state: SheetState
            setContent {
                AppTheme(isDarkTheme = false) {
                    state = rememberModalBottomSheetState(
                        confirmValueChange = {
                            asked += it
                            it != SheetValue.Hidden
                        },
                    )
                    Box(Modifier.fillMaxSize())
                    ModalBottomSheet(sheetState = state, isVisible = visible, onDismissRequest = { }) {
                        Text("sheet body")
                    }
                }
            }
            settle()
            assertEquals(SheetValue.Expanded, state.currentValue)
            asked.clear()

            visible = false
            settle()
            assertEquals(SheetValue.Hidden, state.currentValue)
            assertEquals(SheetValue.Hidden, state.targetValue)
            assertTrue(state.drawerState.isIdle)
            assertFalse(state.isVisible)
            assertEquals(emptyList(), asked, "removing the sheet is not a change the caller can veto")

            // The reopened sheet slides in instead of appearing open.
            mainClock.autoAdvance = false
            visible = true
            advanceUntilPanelMoves(state)
            assertEquals(SheetValue.Hidden, state.currentValue)
            assertEquals(SheetValue.Expanded, state.targetValue)
            mainClock.autoAdvance = true
            settle()
            assertEquals(SheetValue.Expanded, state.currentValue)
            assertEquals(listOf(SheetValue.Expanded), asked)
        }

    @Test
    fun removingOneOfTwoSheetsSharingAStateKeepsTheOtherOpen() =
        runComposeUiTest {
            var showA by mutableStateOf(true)
            var showB by mutableStateOf(true)
            lateinit var state: SheetState
            lateinit var scope: CoroutineScope
            setContent {
                AppTheme(isDarkTheme = false) {
                    state = rememberModalBottomSheetState()
                    scope = rememberCoroutineScope()
                    Box(Modifier.fillMaxSize())
                    ModalBottomSheet(
                        sheetState = state,
                        isVisible = showA,
                        onDismissRequest = { },
                    ) { Text("A body") }
                    ModalBottomSheet(
                        sheetState = state,
                        isVisible = showB,
                        onDismissRequest = { },
                    ) { Text("B body") }
                }
            }
            settle()
            assertEquals(SheetValue.Expanded, state.currentValue)

            showA = false
            settle()
            assertTrue(state.isAttached)
            assertTrue(state.isVisible)
            assertEquals(SheetValue.Expanded, state.currentValue)
            assertEquals(0, bodies("A body"))
            assertEquals(1, bodies("B body"))

            val hide = scope.launch { state.hide() }
            settle()
            assertTrue(hide.isCompleted)
            assertEquals(SheetValue.Hidden, state.currentValue)

            showB = false
            settle()
            assertFalse(state.isAttached)
        }

    @Test
    fun lastSheetLeavingResetsASharedState() =
        runComposeUiTest {
            var showA by mutableStateOf(true)
            var showB by mutableStateOf(true)
            lateinit var state: SheetState
            setContent {
                AppTheme(isDarkTheme = false) {
                    state = rememberModalBottomSheetState()
                    Box(Modifier.fillMaxSize())
                    ModalBottomSheet(
                        sheetState = state,
                        isVisible = showA,
                        onDismissRequest = { },
                    ) { Text("A body") }
                    ModalBottomSheet(
                        sheetState = state,
                        isVisible = showB,
                        onDismissRequest = { },
                    ) { Text("B body") }
                }
            }
            settle()
            showA = false
            showB = false
            settle()
            assertFalse(state.isAttached)
            assertEquals(SheetValue.Hidden, state.currentValue)
            assertEquals(SheetValue.Hidden, state.targetValue)
        }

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
