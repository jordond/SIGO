package now.shouldigooutside.core.ui.foundation

import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.layout
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt

private val MinimumInteractiveSize = 48.dp

/**
 * Grows the layout to at least 48dp in both dimensions and centers the content, so a small
 * control keeps a touch target of the recommended size.
 */
internal fun Modifier.minimumInteractiveComponentSize(): Modifier =
    layout { measurable, constraints ->
        val placeable = measurable.measure(constraints)
        val minimum = MinimumInteractiveSize.roundToPx()
        val width = maxOf(placeable.width, minimum)
        val height = maxOf(placeable.height, minimum)
        layout(width, height) {
            placeable.place(
                x = ((width - placeable.width) / 2f).roundToInt(),
                y = ((height - placeable.height) / 2f).roundToInt(),
            )
        }
    }
