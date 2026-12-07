package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.LocalSaveableStateRegistry
import androidx.compose.runtime.saveable.SaveableStateRegistry
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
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

/** Activity recreation with a sheet open, for callers that do and do not restore their own visibility. */
@OptIn(ExperimentalTestApi::class)
class SheetRestoreTest {
    /** Stands in for activity recreation: [kill] saves the registry and removes the content, [revive] composes it again. */
    private class Recreation {
        private var registry by mutableStateOf(SaveableStateRegistry(null) { true })
        private var alive by mutableStateOf(true)
        private var saved: Map<String, List<Any?>>? = null

        @Composable
        fun Provide(content: @Composable () -> Unit) {
            if (alive) {
                CompositionLocalProvider(
                    LocalSaveableStateRegistry provides registry,
                    content = content,
                )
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

    private class Caller(
        val restoresVisibility: Boolean,
    ) {
        var startVisible = true
        var setVisible: (Boolean) -> Unit = {}
        lateinit var state: SheetState
    }

    @Composable
    private fun Caller.Content() {
        AppTheme(isDarkTheme = false) {
            var visible by if (restoresVisibility) {
                rememberSaveable { mutableStateOf(startVisible) }
            } else {
                remember { mutableStateOf(startVisible) }
            }
            setVisible = { visible = it }
            state = rememberModalBottomSheetState()
            Box(Modifier.fillMaxSize().testTag("screen"))
            ModalBottomSheet(
                sheetState = state,
                isVisible = visible,
                onDismissRequest = { visible = false },
            ) { Text("sheet body") }
        }
    }

    @Test
    fun aCallerThatDoesNotRestoreVisibilityGetsAHiddenStateAndAnAnimatedOpen() =
        runComposeUiTest {
            val death = Recreation()
            val caller = Caller(restoresVisibility = false)
            setContent { death.Provide { caller.Content() } }
            settleSheet()
            assertEquals(SheetValue.Expanded, caller.state.currentValue)

            caller.startVisible = false
            mainClock.autoAdvance = false
            runOnUiThread { death.kill() }
            mainClock.advanceTimeByFrame()
            runOnUiThread { death.revive() }
            repeat(3) { mainClock.advanceTimeByFrame() }
            assertEquals(
                SheetValue.Hidden,
                caller.state.currentValue,
                "nothing is attached, so nothing is open",
            )
            assertEquals(SheetValue.Hidden, caller.state.targetValue)
            assertFalse(caller.state.isVisible)

            caller.setVisible(true)
            repeat(2) { mainClock.advanceTimeByFrame() }
            assertEquals(SheetValue.Hidden, caller.state.currentValue, "the sheet opens from hidden")
            assertEquals(SheetValue.Expanded, caller.state.targetValue)
            var sawInMotion = false
            repeat(40) {
                if (caller.state.drawerState.offset > 0.5f &&
                    !caller.state.drawerState.isIdle
                ) {
                    sawInMotion = true
                }
                mainClock.advanceTimeByFrame()
            }
            assertTrue(sawInMotion, "the panel slides in")
            mainClock.autoAdvance = true
            settleSheet()
            assertEquals(SheetValue.Expanded, caller.state.currentValue)
        }

    @Test
    fun aCallerThatRestoresVisibilityComesBackOpenWithoutSlidingIn() =
        runComposeUiTest {
            val death = Recreation()
            val caller = Caller(restoresVisibility = true)
            setContent { death.Provide { caller.Content() } }
            settleSheet()

            mainClock.autoAdvance = false
            runOnUiThread { death.kill() }
            mainClock.advanceTimeByFrame()
            runOnUiThread { death.revive() }
            repeat(8) {
                mainClock.advanceTimeByFrame()
                assertEquals(SheetValue.Expanded, caller.state.currentValue, "frame $it")
                assertEquals(SheetValue.Expanded, caller.state.targetValue, "frame $it")
            }
            mainClock.autoAdvance = true
            settleSheet()
            assertEquals(1, sheetBodies())
        }

    @Test
    fun aRestoredOpenNavigatorSheetComesBackOpenAndCanBePopped() =
        runComposeUiTest {
            val death = Recreation()
            lateinit var navController: NavHostController
            lateinit var navigator: BottomSheetNavigator
            setContent {
                death.Provide {
                    AppTheme(isDarkTheme = false) {
                        navigator = rememberBottomSheetNavigator()
                        navController = rememberNavController(navigator)
                        ModalBottomSheetLayout(navigator, Modifier.fillMaxSize()) {
                            NavHost(navController, "home") {
                                composable("home") { Box(Modifier.fillMaxSize()) { Text("home screen") } }
                                bottomSheet("first") { Column { Text("first sheet") } }
                            }
                        }
                    }
                }
            }
            settleSheet()
            runOnUiThread { navController.navigate("first") }
            settleSheet()
            assertEquals(SheetValue.Expanded, navigator.sheetState.currentValue)

            mainClock.autoAdvance = false
            runOnUiThread { death.kill() }
            mainClock.advanceTimeByFrame()
            runOnUiThread { death.revive() }
            repeat(12) {
                mainClock.advanceTimeByFrame()
                assertEquals(SheetValue.Expanded, navigator.sheetState.currentValue, "no slide in, frame $it")
            }
            mainClock.autoAdvance = true
            settleSheet()
            assertEquals("first", navController.currentBackStackEntry?.destination?.route)
            assertEquals(1, sheetBodies("first sheet"))

            runOnUiThread { navController.popBackStack() }
            settleSheet()
            assertEquals("home", navController.currentBackStackEntry?.destination?.route)
            assertEquals(0, sheetBodies("first sheet"))
        }
}
