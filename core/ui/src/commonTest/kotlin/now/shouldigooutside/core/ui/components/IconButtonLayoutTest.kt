package now.shouldigooutside.core.ui.components

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.runComposeUiTest
import androidx.compose.ui.unit.dp
import now.shouldigooutside.core.ui.AppTheme
import kotlin.test.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalTestApi::class)
class IconButtonLayoutTest {
    /** The space the content of an [IconButton] is given, as its maximum constraints in px. */
    private fun contentSpace(buttonModifier: Modifier): Pair<Int, Int> {
        var space = 0 to 0
        runComposeUiTest {
            setContent {
                AppTheme(isDarkTheme = false) {
                    IconButton(modifier = buttonModifier, onClick = {}) {
                        Box(
                            Modifier
                                .layout { measurable, constraints ->
                                    space = constraints.maxWidth to constraints.maxHeight
                                    val placeable = measurable.measure(constraints)
                                    layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                                }.size(1.dp),
                        )
                    }
                }
            }
            waitForIdle()
        }
        return space
    }

    @Test
    fun sixtyDpButtonGivesItsContentFiftyTwoDp() {
        // The Surface this button was built on propagated the 60dp minimum through the 4dp padding.
        assertEquals(52 to 52, contentSpace(Modifier.size(60.dp)))
    }

    @Test
    fun defaultButtonGivesItsContentThirtySixDp() {
        // 44dp minimum less the 4dp padding on each side.
        assertEquals(36 to 36, contentSpace(Modifier))
    }

    @Test
    fun loadingSixtyDpButtonKeepsItsSize() {
        var size = 0 to 0
        runComposeUiTest {
            setContent {
                AppTheme(isDarkTheme = false) {
                    Box(
                        Modifier.layout { measurable, constraints ->
                            val placeable = measurable.measure(constraints)
                            size = placeable.width to placeable.height
                            layout(placeable.width, placeable.height) { placeable.place(0, 0) }
                        },
                    ) {
                        IconButton(modifier = Modifier.size(60.dp), loading = true, onClick = {}) {
                            Box(Modifier.size(1.dp))
                        }
                    }
                }
            }
            waitForIdle()
        }
        assertEquals(60 to 60, size)
    }
}
