package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.components.ModalBottomSheet
import now.shouldigooutside.core.ui.components.Text
import now.shouldigooutside.core.ui.components.bottomsheet.SheetState
import now.shouldigooutside.core.ui.components.bottomsheet.rememberModalBottomSheetState
import now.shouldigooutside.core.ui.navigation.bottomsheet.BottomSheetNavigator
import now.shouldigooutside.core.ui.navigation.bottomsheet.ModalBottomSheetLayout
import now.shouldigooutside.core.ui.navigation.bottomsheet.bottomSheet
import now.shouldigooutside.core.ui.navigation.bottomsheet.rememberBottomSheetNavigator
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class SheetRegressionTest {
    // Finding 1: throws IllegalStateException "Drawer Viewport requires finite maximum width and height
    // constraints". Mirrors PreferencesBottomSheet -> PreferencesList -> AqiInfoSheet.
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
            waitForIdle()
            mainClock.advanceTimeBy(1_000)
            waitForIdle()
            onNodeWithText("sheet body").assertExists()
        }

    // Finding 2: dismissCount stays 0 and `visible` stays true.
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
            repeat(3) { mainClock.advanceTimeByFrame() }
            mainClock.advanceTimeBy(100)
            // Mid-animation: current is still Hidden, target is Expanded, offset > 0.
            assertEquals(SheetValueProbe.HIDDEN, state.currentValue.name)
            assertEquals(SheetValueProbe.EXPANDED, state.targetValue.name)

            onNodeWithTag("screen").performTouchInput { click(topCenter) }
            mainClock.advanceTimeBy(2_000)
            mainClock.autoAdvance = true
            waitForIdle()

            assertEquals(SheetValueProbe.HIDDEN, state.currentValue.name)
            assertEquals(1, dismissCount, "onDismissRequest must fire once the sheet has closed")
        }

    // Finding 2, navigator flavour: route stays "first" with no sheet on screen.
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
            repeat(3) { mainClock.advanceTimeByFrame() }
            mainClock.advanceTimeBy(48)

            onNodeWithTag("screen").performTouchInput { click(topCenter) }
            mainClock.advanceTimeBy(2_000)
            mainClock.autoAdvance = true
            waitForIdle()

            assertEquals("home", nav.currentBackStackEntry?.destination?.route)
        }

    // Finding 4: enters == 2 / effects == 2 on this branch (first copy is the hidden in-place host).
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
            waitForIdle()
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            assertEquals(1, enters, "content entered composition more than once")
            assertEquals(1, effects, "content LaunchedEffect ran more than once")
            assertEquals(1, onAllNodesWithText("sheet body").fetchSemanticsNodes().size)
        }

    private object SheetValueProbe {
        const val HIDDEN = "Hidden"
        const val EXPANDED = "Expanded"
    }
}
