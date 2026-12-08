package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.click
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.test.swipe
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import now.shouldigooutside.core.ui.AppTheme
import now.shouldigooutside.core.ui.components.bottomsheet.SheetState
import now.shouldigooutside.core.ui.components.bottomsheet.SheetValue
import now.shouldigooutside.core.ui.components.bottomsheet.rememberModalBottomSheetState
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

/** What the user can do to a sheet that has not finished opening. */
@OptIn(ExperimentalTestApi::class)
class SheetOpeningTest {
    private class Opening {
        var visible by mutableStateOf(true)
        var dismissals = 0
        lateinit var state: SheetState
        lateinit var scope: CoroutineScope
    }

    /** Opens a sheet with the clock paused, so a test acts on a chosen frame of the opening. */
    private fun ComposeUiTest.openPaused(
        opening: Opening,
        startVisible: Boolean = true,
        confirmValueChange: (SheetValue) -> Boolean = { true },
    ) {
        opening.visible = startVisible
        mainClock.autoAdvance = false
        setContent {
            AppTheme(isDarkTheme = false) {
                opening.state = rememberModalBottomSheetState(confirmValueChange = confirmValueChange)
                opening.scope = rememberCoroutineScope()
                Box(Modifier.fillMaxSize().testTag("screen"))
                ModalBottomSheet(
                    sheetState = opening.state,
                    isVisible = opening.visible,
                    onDismissRequest = {
                        opening.dismissals++
                        opening.visible = false
                    },
                    dragHandle = { Box(Modifier.size(48.dp).testTag("handle")) },
                ) { Box(Modifier.size(200.dp).testTag("body")) { Text("sheet body") } }
            }
        }
    }

    private fun ComposeUiTest.finish() {
        mainClock.advanceTimeBy(2_000)
        mainClock.autoAdvance = true
        waitForIdle()
    }

    private fun swipeDismissDuringOpening(
        startOffset: Float,
        swipeMillis: Long,
    ) = runComposeUiTest {
        val opening = Opening()
        openPaused(opening)
        var frames = 0
        while (opening.state.drawerState.offset < startOffset &&
            frames++ < 300
        ) {
            mainClock.advanceTimeByFrame()
        }
        assertTrue(opening.state.drawerState.offset >= startOffset, "the panel never reached $startOffset")
        assertFalse(
            opening.state.drawerState.isIdle,
            "the panel settled before the swipe, not during opening",
        )
        assertEquals(SheetValue.Hidden, opening.state.currentValue, "the sheet is still opening")

        onNodeWithTag("body").performTouchInput {
            swipe(Offset(width / 2f, 8f), Offset(width / 2f, 8f + 4000f), durationMillis = swipeMillis)
        }
        finish()

        val case = "start $startOffset px, swipe $swipeMillis ms"
        assertEquals(1, opening.dismissals, "dismissed once, $case")
        assertEquals(SheetValue.Hidden, opening.state.currentValue, case)
        assertEquals(SheetValue.Hidden, opening.state.targetValue, case)
        assertFalse(opening.state.isVisible, case)
        assertEquals(0, sheetBodies(), "no content is left behind, $case")
    }

    @Test
    fun swipeDismissDuringOpeningFromEveryStartOffsetAndSpeed() {
        for (offset in listOf(60f, 120f, 180f, 225f)) {
            for (millis in listOf(50L, 150L)) swipeDismissDuringOpening(offset, millis)
        }
    }

    @Test
    fun contentStaysMountedWhenADragReachesTheBottomWhileStillOpening() =
        runComposeUiTest {
            val opening = Opening()
            openPaused(opening)
            while (opening.state.drawerState.offset < 120f) mainClock.advanceTimeByFrame()
            onNodeWithTag("body").performTouchInput { down(Offset(width / 2f, 8f)) }
            onNodeWithTag("body").performTouchInput { moveBy(Offset(0f, 4000f)) }
            // The drag reaches the bottom while the settled value is still hidden. The frame it
            // does is the one the drawer unmounted the content in, losing its state and focus.
            mainClock.advanceTimeByFrame()
            assertEquals(
                1,
                sheetBodies(),
                "the content keeps its state while the panel is dragged to the bottom",
            )
            onNodeWithTag("body").performTouchInput { up() }
            finish()
            assertEquals(1, opening.dismissals)
            assertEquals(0, sheetBodies())
        }

    // A scrim tap and a handle tap, each on every frame of the opening: the request is either
    // dropped, leaving a sheet that opens and can be closed, or dismisses it once. It is never
    // lost halfway, with a sheet that is neither open nor closed.
    private fun requestOnFrame(
        frame: Int,
        request: ComposeUiTest.() -> Unit,
    ) = runComposeUiTest {
        val opening = Opening()
        openPaused(opening)
        repeat(frame) { mainClock.advanceTimeByFrame() }
        request()
        mainClock.advanceTimeBy(2_000)

        val case = "request on frame $frame"
        if (opening.visible) {
            assertEquals(0, opening.dismissals, case)
            assertEquals(SheetValue.Expanded, opening.state.currentValue, case)
            assertEquals(1, sheetBodies(), case)
            onNodeWithTag("screen").performTouchInput { click(topCenter) }
        }
        finish()
        assertEquals(1, opening.dismissals, "$case: the sheet can be closed")
        assertEquals(SheetValue.Hidden, opening.state.currentValue, case)
        assertFalse(opening.state.isVisible, case)
        assertEquals(0, sheetBodies(), case)
    }

    @Test
    fun aScrimTapOnAnyFrameOfTheOpeningEitherClosesOrIsDropped() {
        for (frame in 0..10) {
            requestOnFrame(
                frame,
            ) { onNodeWithTag("screen").performTouchInput { click(topCenter) } }
        }
    }

    @Test
    fun aHandleTapOnAnyFrameOfTheOpeningEitherClosesOrIsDropped() {
        for (frame in 0..10) {
            requestOnFrame(frame) {
                if (onAllNodesWithTag("handle").fetchSemanticsNodes().isNotEmpty()) {
                    onNodeWithTag("handle").performTouchInput { click(center) }
                }
            }
        }
    }

    // What Back does while the sheet is opening on Android 14 and later, where the drawer's own
    // callback swallows it. Unlike a tap it is never dropped.
    @Test
    fun backOnAnyFrameOfTheOpeningCloses() {
        for (frame in 0..10) {
            runComposeUiTest {
                val opening = Opening()
                openPaused(opening)
                repeat(frame) { mainClock.advanceTimeByFrame() }
                val case = "back on frame $frame"
                assertEquals(SheetValue.Hidden, opening.state.currentValue, "$case: still opening")
                opening.scope.launch { opening.state.navigateBack() }
                finish()
                assertEquals(1, opening.dismissals, case)
                assertEquals(SheetValue.Hidden, opening.state.currentValue, case)
                assertFalse(opening.state.isVisible, case)
                assertEquals(0, sheetBodies(), case)
            }
        }
    }

    @Test
    fun backDuringOpeningIsRefusedWhenTheCallerVetoesHiding() {
        for (frame in 0..10) {
            runComposeUiTest {
                val opening = Opening()
                openPaused(opening, confirmValueChange = { it != SheetValue.Hidden })
                repeat(frame) { mainClock.advanceTimeByFrame() }
                opening.scope.launch { opening.state.navigateBack() }
                finish()
                val case = "back on frame $frame"
                assertEquals(0, opening.dismissals, case)
                assertEquals(SheetValue.Expanded, opening.state.currentValue, case)
                assertEquals(1, sheetBodies(), case)
            }
        }
    }

    @Test
    fun aDismissRequestBeforeThePanelWasEverOnScreenIsResetNotRefused() =
        runComposeUiTest {
            val opening = Opening()
            openPaused(opening, startVisible = false)
            opening.visible = true
            mainClock.advanceTimeByFrame()
            val state = opening.state
            assertTrue(state.drawerState.offset <= 0.5f, "the panel has not been on screen yet")
            opening.visible = false
            finish()
            assertEquals(SheetValue.Hidden, state.currentValue)
            assertFalse(state.isVisible)
            assertEquals(0, sheetBodies())
        }
}
