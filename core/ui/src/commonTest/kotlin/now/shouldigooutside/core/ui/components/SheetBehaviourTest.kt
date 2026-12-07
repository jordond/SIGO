package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CoroutineScope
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
class SheetBehaviourTest {
    private class Harness {
        lateinit var navController: NavHostController
        lateinit var navigator: BottomSheetNavigator
        lateinit var scope: CoroutineScope
        var homeArrivals = 0

        val route: String?
            get() = navController.currentBackStackEntry?.destination?.route
    }

    /**
     * Stands in for process death or an activity recreation: [kill] saves the registry and removes
     * the content, [revive] composes it again from a registry restored from that save. The content
     * is removed rather than keyed, a key would change the composite hash its values are saved under.
     */
    private class ProcessDeath {
        private var registry by mutableStateOf(SaveableStateRegistry(null) { true })
        private var alive by mutableStateOf(true)
        private var saved: Map<String, List<Any?>>? = null

        @Composable
        fun Provide(content: @Composable () -> Unit) {
            if (alive) {
                CompositionLocalProvider(LocalSaveableStateRegistry provides registry, content = content)
            }
        }

        fun kill() {
            saved = registry.performSave()
            alive = false
        }

        fun revive() {
            registry = SaveableStateRegistry(saved) { true }
            alive = true
        }
    }

    @Composable
    private fun Host(harness: Harness) {
        AppTheme(isDarkTheme = false) {
            val navigator = rememberBottomSheetNavigator()
            val navController = rememberNavController(navigator)
            harness.navigator = navigator
            harness.navController = navController
            harness.scope = rememberCoroutineScope()
            LaunchedEffect(navController) {
                navController.currentBackStackEntryFlow.collect { entry ->
                    if (entry.destination.route == "home") harness.homeArrivals++
                }
            }
            ModalBottomSheetLayout(navigator, Modifier.fillMaxSize()) {
                NavHost(navController, "home") {
                    composable("home") {
                        Box(Modifier.fillMaxSize().testTag("screen")) { Text("home screen") }
                    }
                    bottomSheet("first") { Column { Text("first sheet") } }
                    bottomSheet("second") { Column { Text("second sheet") } }
                }
            }
        }
    }

    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
    }

    private fun ComposeUiTest.openMidAnimation(harness: Harness) {
        mainClock.autoAdvance = false
        runOnUiThread { harness.navController.navigate("first") }
        advanceUntilPanelMoves(harness.navigator.sheetState)
    }

    private fun ComposeUiTest.finish() {
        mainClock.advanceTimeBy(2_000)
        mainClock.autoAdvance = true
        waitForIdle()
    }

    @Test
    fun scrimTapDuringOpenPopsTheEntryExactlyOnce() =
        runComposeUiTest {
            val harness = Harness()
            mainClock.autoAdvance = false
            setContent { Host(harness) }
            repeat(3) { mainClock.advanceTimeByFrame() }
            harness.homeArrivals = 0
            openMidAnimation(harness)
            assertTrue(harness.navigator.navigatorSheetState.isVisible)

            onNodeWithTag("screen").performTouchInput { click(topCenter) }
            finish()

            assertEquals("home", harness.route)
            assertEquals(1, harness.homeArrivals, "the entry must be popped once")
            onNodeWithText("first sheet").assertDoesNotExist()
        }

    @Test
    fun backDuringOpenAnimatesOutBeforeThePop() =
        runComposeUiTest {
            val harness = Harness()
            mainClock.autoAdvance = false
            setContent { Host(harness) }
            repeat(3) { mainClock.advanceTimeByFrame() }
            harness.homeArrivals = 0
            openMidAnimation(harness)

            runOnUiThread { harness.navController.popBackStack() }
            mainClock.advanceTimeBy(80)

            onNodeWithText("first sheet").assertExists()
            assertEquals(SheetValue.Hidden, harness.navigator.navigatorSheetState.targetValue)
            assertEquals("first", harness.route, "the entry stays until the sheet has animated out")

            finish()
            assertEquals("home", harness.route)
            assertEquals(1, harness.homeArrivals)
            onNodeWithText("first sheet").assertDoesNotExist()
        }

    @Test
    fun navigatingReplacesAVisibleSheetAndOpensTheNewOne() =
        runComposeUiTest {
            val harness = Harness()
            setContent { Host(harness) }
            settle()
            runOnUiThread { harness.navController.navigate("first") }
            settle()
            onNodeWithText("first sheet").assertExists()

            runOnUiThread { harness.navController.navigate("second") }
            settle()

            onNodeWithText("first sheet").assertDoesNotExist()
            onNodeWithText("second sheet").assertExists()
            assertEquals("second", harness.route)
            assertEquals(SheetValue.Expanded, harness.navigator.navigatorSheetState.currentValue)
            assertEquals(
                Lifecycle.State.RESUMED,
                harness.navController.currentBackStackEntry
                    ?.lifecycle
                    ?.currentState,
            )

            runOnUiThread { harness.navController.popBackStack() }
            settle()
            onNodeWithText("second sheet").assertDoesNotExist()
            assertEquals("home", harness.route)
        }

    @Test
    fun poppingAfterAnAbruptRemovalStillPops() =
        runComposeUiTest {
            val harness = Harness()
            setContent { Host(harness) }
            settle()
            runOnUiThread { harness.navController.navigate("first") }
            settle()
            runOnUiThread { harness.navController.navigate("second") }
            settle()
            // The replaced sheet left composition while open, and the new one opened regardless.
            assertTrue(harness.navigator.navigatorSheetState.isVisible)

            runOnUiThread { harness.navController.popBackStack() }
            settle()

            assertEquals("home", harness.route)
        }

    @Test
    fun hideReturnsWhenTheSheetLeavesCompositionMidHide() =
        runComposeUiTest {
            var visible by mutableStateOf(true)
            lateinit var state: SheetState
            lateinit var scope: CoroutineScope
            setContent {
                AppTheme(isDarkTheme = false) {
                    state = rememberModalBottomSheetState()
                    scope = rememberCoroutineScope()
                    ModalBottomSheet(sheetState = state, isVisible = visible, onDismissRequest = { }) {
                        Text("sheet body")
                    }
                }
            }
            settle()
            mainClock.autoAdvance = false
            val hide = scope.launch { state.hide() }
            mainClock.advanceTimeByFrame()
            mainClock.advanceTimeBy(48)

            visible = false
            mainClock.advanceTimeBy(100)
            mainClock.autoAdvance = true
            waitForIdle()

            assertTrue(hide.isCompleted, "hide must not wait on a sheet that is gone")
            assertFalse(state.isVisible, "a sheet removed abruptly leaves the state hidden")

            // With no sheet in composition there is nothing to wait for either.
            val hideAgain = scope.launch { state.hide() }
            waitForIdle()
            assertTrue(hideAgain.isCompleted)
        }

    @Test
    fun reopeningAnimatesInFromHiddenAfterAnAbruptRemoval() =
        runComposeUiTest {
            var visible by mutableStateOf(true)
            lateinit var state: SheetState
            setContent {
                AppTheme(isDarkTheme = false) {
                    state = rememberModalBottomSheetState()
                    Box(Modifier.fillMaxSize())
                    ModalBottomSheet(sheetState = state, isVisible = visible, onDismissRequest = { }) {
                        Text("sheet body")
                    }
                }
            }
            settle()
            assertEquals(SheetValue.Expanded, state.currentValue)

            visible = false
            settle()
            mainClock.autoAdvance = false
            visible = true
            advanceUntilPanelMoves(state)

            assertEquals(SheetValue.Hidden, state.currentValue, "the sheet must animate in again")
            assertEquals(SheetValue.Expanded, state.targetValue)
            mainClock.autoAdvance = true
            settle()
            assertEquals(SheetValue.Expanded, state.currentValue)
        }

    @Test
    fun contentIsComposedOncePerOpen() =
        runComposeUiTest {
            var visible by mutableStateOf(false)
            var enters = 0
            setContent {
                AppTheme(isDarkTheme = false) {
                    Box(Modifier.fillMaxSize().testTag("screen"))
                    ModalBottomSheet(isVisible = visible, onDismissRequest = { visible = false }) {
                        DisposableEffect(Unit) {
                            enters++
                            onDispose { }
                        }
                        Text("sheet body")
                    }
                }
            }
            repeat(2) {
                visible = true
                settle()
                onNodeWithTag("screen").performTouchInput { click(topCenter) }
                settle()
                assertFalse(visible)
            }
            assertEquals(2, enters)
        }

    @Test
    fun restoredOpenSheetStaysOpenWithoutAnimatingAndCanBeDismissed() =
        runComposeUiTest {
            val death = ProcessDeath()
            var dismissCount = 0
            lateinit var state: SheetState
            setContent {
                death.Provide {
                    AppTheme(isDarkTheme = false) {
                        var visible by rememberSaveable { mutableStateOf(true) }
                        state = rememberModalBottomSheetState()
                        Box(Modifier.fillMaxSize().testTag("screen"))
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
            }
            settle()
            onNodeWithText("sheet body").assertExists()

            mainClock.autoAdvance = false
            runOnUiThread { death.kill() }
            mainClock.advanceTimeByFrame()
            runOnUiThread { death.revive() }
            // The sheet is open from the first frame of the restored composition, and stays so.
            repeat(8) {
                mainClock.advanceTimeByFrame()
                assertEquals(
                    SheetValue.Expanded,
                    state.currentValue,
                    "a restored open sheet does not slide in again",
                )
                assertEquals(SheetValue.Expanded, state.targetValue)
            }
            mainClock.autoAdvance = true
            settle()
            onNodeWithText("sheet body").assertExists()
            assertEquals(SheetValue.Expanded, state.currentValue)

            onNodeWithTag("screen").performTouchInput { click(topCenter) }
            settle()
            onNodeWithText("sheet body").assertDoesNotExist()
            assertEquals(1, dismissCount)
        }
}
