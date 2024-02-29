package dev.bg.octo.util.ktx

import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult

/*
    Don't repeat currently shown messages
 */
suspend fun SnackbarHostState.showUniqueSnackbar(
    message: String,
    action: (() -> Unit)? = null,
    actionLabel: String? = null,
    withDismissAction: Boolean = false,
    duration: SnackbarDuration = if (actionLabel == null) SnackbarDuration.Short else SnackbarDuration.Indefinite
) {
    if (this.currentSnackbarData?.visuals?.message != message) {
        if (action == null) {
            showSnackbar(message, actionLabel, withDismissAction, duration)
        } else {
            when (showSnackbar(message, actionLabel, withDismissAction, duration)) {
                SnackbarResult.Dismissed -> {}
                SnackbarResult.ActionPerformed -> action.invoke()
            }
        }
    }
}