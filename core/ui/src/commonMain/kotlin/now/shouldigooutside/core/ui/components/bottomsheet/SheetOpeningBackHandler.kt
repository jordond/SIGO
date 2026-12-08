package now.shouldigooutside.core.ui.components.bottomsheet

import androidx.compose.runtime.Composable

/**
 * Handles Back for a sheet that has not finished opening, while [enabled].
 *
 * On Android 14 and later the drawer takes Back through a predictive back callback that swallows
 * it until the sheet has settled open. This puts a callback above the drawer's for that stretch.
 * Everywhere else Back and Escape reach the drawer as key events, which it handles at any time,
 * so there this does nothing.
 */
@Composable
internal expect fun SheetOpeningBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
)
