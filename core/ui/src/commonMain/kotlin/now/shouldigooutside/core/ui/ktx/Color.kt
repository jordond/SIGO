package now.shouldigooutside.core.ui.ktx

import androidx.compose.ui.graphics.Color

internal const val DISABLED_ALPHA = 0.38f

public fun Color.disabled(alpha: Float = DISABLED_ALPHA): Color = copy(alpha = alpha)
