package now.shouldigooutside.core.ui.components

import androidx.compose.ui.test.ComposeUiTest
import androidx.compose.ui.test.ExperimentalTestApi
import now.shouldigooutside.core.ui.components.bottomsheet.SheetState
import kotlin.test.assertFalse
import kotlin.test.assertTrue
import kotlin.test.fail

private const val MaxFramesToWait = 120

/**
 * Runs the clock a frame at a time until the panel is visibly on its way in, so a test that claims
 * to act during the open animation does so on every platform: how many frames the window needs to
 * attach differs between them. The clock must have autoAdvance off.
 */
@OptIn(ExperimentalTestApi::class)
internal fun ComposeUiTest.advanceUntilPanelMoves(state: SheetState) {
    repeat(MaxFramesToWait) {
        if (state.drawerState.offset > 1f) {
            assertPanelInMotion(state)
            return
        }
        mainClock.advanceTimeByFrame()
    }
    fail("the panel never started to move, offset=${state.drawerState.offset}")
}

/** The panel is on screen but has not settled: neither fully hidden nor at rest open. */
internal fun assertPanelInMotion(state: SheetState) {
    assertTrue(state.drawerState.offset > 0f, "the panel is not on screen yet")
    assertFalse(state.drawerState.isIdle, "the panel has already settled")
}
