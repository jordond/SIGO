package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.components.bottomsheet.SheetValue
import now.shouldigooutside.core.ui.components.bottomsheet.rememberModalBottomSheetState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class ModalBottomSheetTest {
    @Test
    fun scrimTapDismissesTheSheet() =
        runComposeUiTest {
            var visible by mutableStateOf(true)
            var dismissCount = 0
            setContent {
                AppTheme(isDarkTheme = false) {
                    Box(Modifier.fillMaxSize().testTag("screen"))
                    ModalBottomSheet(
                        isVisible = visible,
                        onDismissRequest = {
                            dismissCount++
                            visible = false
                        },
                    ) {
                        Text("sheet body")
                    }
                }
            }
            waitForIdle()
            mainClock.advanceTimeBy(1_000)
            onNodeWithText("sheet body").assertExists()

            onNodeWithTag("screen").performTouchInput { click(topCenter) }
            waitForIdle()
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            onNodeWithText("sheet body").assertDoesNotExist()
            assertEquals(1, dismissCount)
        }

    @Test
    fun scrollableContentScrollsBeforeTheSheetDrags() =
        runComposeUiTest {
            lateinit var scrollState: androidx.compose.foundation.ScrollState
            var dismissCount = 0
            setContent {
                AppTheme(isDarkTheme = false) {
                    Box(Modifier.fillMaxSize().testTag("screen"))
                    scrollState = rememberScrollState()
                    ModalBottomSheet(
                        isVisible = true,
                        onDismissRequest = { dismissCount++ },
                        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
                    ) {
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .testTag("scrolling")
                                .verticalScroll(scrollState),
                        ) {
                            Box(Modifier.fillMaxWidth().height(4_000.dp))
                        }
                    }
                }
            }
            waitForIdle()
            mainClock.advanceTimeBy(1_000)

            onNodeWithTag("screen").performTouchInput {
                swipe(
                    Offset(centerX, height * 0.8f),
                    Offset(
                        centerX,
                        height * 0.2f,
                    ),
                )
            }
            waitForIdle()
            mainClock.advanceTimeBy(1_000)
            assertTrue(scrollState.value > 0, "content should have scrolled")

            onNodeWithTag("screen").performTouchInput {
                swipe(
                    Offset(centerX, height * 0.2f),
                    Offset(
                        centerX,
                        height * 0.8f,
                    ),
                )
            }
            waitForIdle()
            mainClock.advanceTimeBy(1_000)
            waitForIdle()
            assertEquals(0, dismissCount, "scrolling back up must not dismiss the sheet")
        }

    @Test
    fun confirmValueChangeVetoesScrimDismiss() =
        runComposeUiTest {
            var dismissCount = 0
            setContent {
                AppTheme(isDarkTheme = false) {
                    Box(Modifier.fillMaxSize().testTag("screen"))
                    ModalBottomSheet(
                        isVisible = true,
                        onDismissRequest = { dismissCount++ },
                        sheetState = rememberModalBottomSheetState(
                            confirmValueChange = { it != SheetValue.Hidden },
                        ),
                    ) {
                        Text("sheet body")
                    }
                }
            }
            waitForIdle()
            mainClock.advanceTimeBy(1_000)

            onNodeWithTag("screen").performTouchInput { click(topCenter) }
            waitForIdle()
            mainClock.advanceTimeBy(1_000)
            waitForIdle()

            onNodeWithText("sheet body").assertExists()
            assertEquals(0, dismissCount)
        }
}
