package now.shouldigooutside.core.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.runComposeUiTest
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.components.Text
import now.shouldigooutside.core.ui.components.bottomsheet.SheetValue
import now.shouldigooutside.core.ui.navigation.bottomsheet.BottomSheetNavigator
import now.shouldigooutside.core.ui.navigation.bottomsheet.ModalBottomSheetLayout
import now.shouldigooutside.core.ui.navigation.bottomsheet.bottomSheet
import now.shouldigooutside.core.ui.navigation.bottomsheet.rememberBottomSheetNavigator
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class BottomSheetNavigatorTest {
    private class Harness {
        lateinit var navController: NavHostController
        lateinit var navigator: BottomSheetNavigator
        lateinit var scope: CoroutineScope

        val route: String?
            get() = navController.currentBackStackEntry?.destination?.route
    }

    @Composable
    private fun Host(
        harness: Harness,
        confirmValueChange: (SheetValue) -> Boolean = { true },
    ) {
        AppTheme(isDarkTheme = false) {
            val navigator = rememberBottomSheetNavigator(
                skipPartiallyExpanded = true,
                confirmValueChange = confirmValueChange,
            )
            val navController = rememberNavController(navigator)
            harness.navigator = navigator
            harness.navController = navController
            harness.scope = rememberCoroutineScope()
            ModalBottomSheetLayout(
                bottomSheetNavigator = navigator,
                modifier = Modifier.fillMaxSize(),
            ) {
                NavHost(navController = navController, startDestination = "home") {
                    composable("home") { Text("home screen") }
                    bottomSheet("first") {
                        Column { Text("first sheet") }
                    }
                    bottomSheet("second") {
                        Column { Text("second sheet") }
                    }
                }
            }
        }
    }

    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
    }

    private fun ComposeUiTest.navigate(
        harness: Harness,
        route: String,
    ) {
        runOnUiThread { harness.navController.navigate(route) }
        settle()
    }

    private fun ComposeUiTest.hide(harness: Harness) {
        runOnUiThread { harness.scope.launch { harness.navigator.sheetState.hide() } }
    }

    @Test
    fun sheetShowsThenHidesThroughTheNavigator() =
        runComposeUiTest {
            val harness = Harness()
            setContent { Host(harness) }
            settle()
            onNodeWithText("first sheet").assertDoesNotExist()

            navigate(harness, "first")
            onNodeWithText("first sheet").assertExists()
            assertTrue(harness.navigator.navigatorSheetState.isVisible)
            assertEquals("first", harness.route)

            runOnUiThread { harness.navController.popBackStack() }
            settle()
            onNodeWithText("first sheet").assertDoesNotExist()
            assertFalse(harness.navigator.navigatorSheetState.isVisible)
            assertEquals("home", harness.route)
        }

    @Test
    fun secondEntryShowsAfterTheFirstIsDismissed() =
        runComposeUiTest {
            val harness = Harness()
            setContent { Host(harness) }
            settle()

            navigate(harness, "first")
            onNodeWithText("first sheet").assertExists()
            runOnUiThread { harness.navController.popBackStack() }
            settle()
            onNodeWithText("first sheet").assertDoesNotExist()

            navigate(harness, "second")
            onNodeWithText("second sheet").assertExists()
            assertTrue(harness.navigator.navigatorSheetState.isVisible)
            assertEquals("second", harness.route)

            runOnUiThread { harness.navController.popBackStack() }
            settle()
            onNodeWithText("second sheet").assertDoesNotExist()
            assertEquals("home", harness.route)
        }

    @Test
    fun hideDismissesTheSheetAndPopsTheEntry() =
        runComposeUiTest {
            val harness = Harness()
            setContent { Host(harness) }
            settle()
            navigate(harness, "first")
            onNodeWithText("first sheet").assertExists()

            hide(harness)
            settle()

            onNodeWithText("first sheet").assertDoesNotExist()
            assertFalse(harness.navigator.navigatorSheetState.isVisible)
            assertEquals("home", harness.route)
        }

    @Test
    fun confirmValueChangeVetoesDismiss() =
        runComposeUiTest {
            val harness = Harness()
            setContent { Host(harness, confirmValueChange = { it != SheetValue.Hidden }) }
            settle()
            navigate(harness, "first")
            onNodeWithText("first sheet").assertExists()

            hide(harness)
            settle()

            onNodeWithText("first sheet").assertExists()
            assertTrue(harness.navigator.navigatorSheetState.isVisible)
            assertEquals(SheetValue.Expanded, harness.navigator.navigatorSheetState.targetValue)
            assertEquals("first", harness.route)
        }
}
