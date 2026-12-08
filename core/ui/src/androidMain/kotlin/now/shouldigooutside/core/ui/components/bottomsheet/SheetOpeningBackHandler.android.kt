package now.shouldigooutside.core.ui.components.bottomsheet

import android.os.Build
import android.window.OnBackInvokedCallback
import android.window.OnBackInvokedDispatcher
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.window.DialogWindowProvider

@Composable
internal actual fun SheetOpeningBackHandler(
    enabled: Boolean,
    onBack: () -> Unit,
) {
    if (!enabled || Build.VERSION.SDK_INT < Build.VERSION_CODES.UPSIDE_DOWN_CAKE) return

    // The sheet is composed in the drawer's modal, whose window has the dispatcher the drawer
    // registered its own callback on.
    val window = (LocalView.current.parent as? DialogWindowProvider)?.window ?: return
    val dispatcher = window.onBackInvokedDispatcher
    val currentOnBack by rememberUpdatedState(onBack)

    DisposableEffect(dispatcher) {
        val callback = OnBackInvokedCallback { currentOnBack() }
        dispatcher.registerOnBackInvokedCallback(OnBackInvokedDispatcher.PRIORITY_OVERLAY + 1, callback)
        onDispose { dispatcher.unregisterOnBackInvokedCallback(callback) }
    }
}
