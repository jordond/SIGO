package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntRect
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import now.shouldigooutside.core.ui.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@OptIn(ExperimentalTestApi::class)
class DropdownMenuTest {
    private class Recorder {
        var expanded by mutableStateOf(false)
        val changes = mutableListOf<Boolean>()
        var itemClicks = 0
        var scrollState: ScrollState? = null
    }

    private fun ComposeUiTest.show(
        recorder: Recorder,
        itemCount: Int = 3,
        anchorAlignment: Alignment = Alignment.TopStart,
        extraContent: @Composable ColumnScope.() -> Unit = {},
    ) {
        setContent {
            AppTheme(isDarkTheme = false) {
                Box(Modifier.fillMaxSize().testTag("screen"))
                Box(Modifier.fillMaxSize(), contentAlignment = anchorAlignment) {
                    val scrollState = rememberScrollState()
                    recorder.scrollState = scrollState
                    DropdownMenu(
                        expanded = recorder.expanded,
                        onExpandedChange = {
                            recorder.changes += it
                            recorder.expanded = it
                        },
                        scrollState = scrollState,
                        anchor = { Box(Modifier.size(48.dp).testTag("anchor")) },
                    ) {
                        extraContent()
                        repeat(itemCount) { index ->
                            DropdownMenuItem(
                                text = { Text("Item $index") },
                                onClick = { recorder.itemClicks++ },
                                modifier = Modifier.testTag("item-$index"),
                            )
                        }
                    }
                }
            }
        }
        settle()
    }

    private fun ComposeUiTest.settle() {
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
        mainClock.advanceTimeBy(1_000)
        waitForIdle()
    }

    @Test
    fun opensThroughTheExpandedFlagAndShowsItems() =
        runComposeUiTest {
            val recorder = Recorder()
            show(recorder)
            onNodeWithTag("item-0").assertDoesNotExist()

            recorder.expanded = true
            settle()

            onNodeWithTag("item-0").assertExists()
            onNodeWithTag("item-2").assertExists()
        }

    @Test
    fun itemClickInvokesCallbackAndClosesOnce() =
        runComposeUiTest {
            val recorder = Recorder().apply { expanded = true }
            show(recorder)

            onNodeWithTag("item-1").performTouchInput { click() }
            settle()

            assertEquals(1, recorder.itemClicks)
            assertEquals(listOf(false), recorder.changes)
            onNodeWithTag("item-1").assertDoesNotExist()
        }

    @Test
    fun tapOutsideCloses() =
        runComposeUiTest {
            val recorder = Recorder().apply { expanded = true }
            show(recorder)

            onNodeWithTag("screen").performTouchInput { click(bottomRight) }
            settle()

            assertEquals(listOf(false), recorder.changes)
            onNodeWithTag("item-0").assertDoesNotExist()
        }

    @Test
    fun tapOnNonItemAreaInsidePanelKeepsItOpen() =
        runComposeUiTest {
            val recorder = Recorder().apply { expanded = true }
            show(recorder) {
                Box(Modifier.fillMaxWidth().height(24.dp).testTag("spacer"))
            }

            onNodeWithTag("spacer").performTouchInput { click() }
            settle()

            assertTrue(recorder.changes.isEmpty(), "a tap inside the menu must not close it")
            onNodeWithTag("item-0").assertExists()
        }

    @Test
    fun longMenuIsBoundedByTheWindowAndScrolls() =
        runComposeUiTest {
            val recorder = Recorder().apply { expanded = true }
            show(recorder, itemCount = 40)

            val windowHeight = onNodeWithTag("screen").getBoundsInRoot().height
            val panel = onNode(hasScrollAction()).getBoundsInRoot()
            assertTrue(
                panel.height <= windowHeight - MenuVerticalMargin * 2,
                "menu ${panel.height} must fit in the window $windowHeight less the margins",
            )
            assertTrue(panel.top >= MenuVerticalMargin, "menu top ${panel.top} is inside the margin")
            assertTrue(recorder.scrollState!!.maxValue > 0, "a long menu must be scrollable")

            onNode(hasScrollAction()).performScrollToNode(hasTestTag("item-39"))
            settle()
            assertTrue(recorder.scrollState!!.value > 0)
        }

    @Test
    fun menuNearTheBottomOpensAboveTheAnchor() =
        runComposeUiTest {
            val recorder = Recorder().apply { expanded = true }
            show(recorder, itemCount = 6, anchorAlignment = Alignment.BottomStart)

            val anchor = onNodeWithTag("anchor").getBoundsInRoot()
            val first = onNodeWithTag("item-0").getBoundsInRoot()
            val last = onNodeWithTag("item-5").getBoundsInRoot()
            val windowHeight = onNodeWithTag("screen").getBoundsInRoot().height

            assertTrue(first.top < anchor.top, "menu should start above the anchor")
            assertTrue(last.bottom <= anchor.top + 12.dp, "menu should end at the top of the anchor")
            assertTrue(last.bottom <= windowHeight - MenuVerticalMargin)
        }

    @Test
    fun enterOnTheFocusedAnchorRequestsOpening() =
        runComposeUiTest {
            val recorder = Recorder()
            val focus = FocusRequester()
            setContent {
                AppTheme(isDarkTheme = false) {
                    DropdownMenu(
                        expanded = recorder.expanded,
                        onExpandedChange = {
                            recorder.changes += it
                            recorder.expanded = it
                        },
                        anchor = {
                            Box(
                                Modifier
                                    .size(48.dp)
                                    .focusRequester(focus)
                                    .focusTarget()
                                    .testTag("anchor"),
                            )
                        },
                    ) {
                        DropdownMenuItem(
                            text = { Text("Item") },
                            onClick = {},
                            modifier = Modifier.testTag("item"),
                        )
                    }
                }
            }
            waitForIdle()
            runOnUiThread { focus.requestFocus() }
            waitForIdle()

            onNodeWithTag("anchor").performKeyInput { pressKey(Key.Enter) }
            settle()

            assertEquals(listOf(true), recorder.changes)
            onNodeWithTag("item").assertExists()
        }

    @Test
    fun menuPositionFlipsAboveWhenItDoesNotFitBelow() {
        val window = IntSize(400, 800)
        val menu = IntSize(200, 300)
        val offset = IntOffset(0, 12)

        val below =
            calculateMenuPosition(IntRect(20, 100, 68, 148), window, menu, LayoutDirection.Ltr, offset, 48)
        assertEquals(IntOffset(20, 160), below)

        val above =
            calculateMenuPosition(IntRect(20, 700, 68, 748), window, menu, LayoutDirection.Ltr, offset, 48)
        assertEquals(IntOffset(20, 700 - 300 + 12), above)
    }

    @Test
    fun menuPositionTriesEndAlignmentAndHonoursInsets() {
        val window = IntSize(400, 800)
        val menu = IntSize(200, 300)

        val endAligned = calculateMenuPosition(
            IntRect(330, 100, 378, 148),
            window,
            menu,
            LayoutDirection.Ltr,
            IntOffset(0, 0),
            48,
        )
        assertEquals(378 - 200, endAligned.x)

        // Too tall for either side of the anchor: pinned inside the larger of margin and inset.
        val tall = IntSize(200, 600)
        val pinned = calculateMenuPosition(
            IntRect(20, 300, 68, 348),
            window,
            tall,
            LayoutDirection.Ltr,
            IntOffset(0, 0),
            48,
            MenuInsets(top = 80),
        )
        assertEquals(80, pinned.y)
    }
}
