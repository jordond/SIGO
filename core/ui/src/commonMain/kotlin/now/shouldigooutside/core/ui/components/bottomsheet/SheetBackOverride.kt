package now.shouldigooutside.core.ui.components.bottomsheet

import androidx.compose.runtime.Composable

/**
 * Takes Back ahead of the drawer, while [enabled].
 *
 * On Android 14 and later the drawer takes Back through a predictive back callback registered
 * above both the keyboard's and the sheet's own handling. This puts a callback above the drawer's,
 * for the stretches where Back must not reach it: while the sheet has not finished opening, which
 * the drawer would swallow, and while the keyboard is up, which Back should close on its own.
 * Everywhere else Back and Escape reach the drawer as key events, after the keyboard, so there
 * this does nothing.
 */
@Composable
internal expect fun SheetBackOverride(
    enabled: Boolean,
    onBack: () -> Unit,
)
