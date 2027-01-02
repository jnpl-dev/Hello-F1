package com.example.f1widget.ui

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

/** Some launchers (vivo among them) accept a pin request and then silently drop it. */
@Composable
fun PinHelpDialog(onDismiss: () -> Unit) {
    val context = LocalContext.current
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Surface,
        title = { Label("Widget not added?", 18, heading = true) },
        text = {
            Label(
                "Your phone may be blocking it. In App settings, open permissions and set " +
                    "\"Home screen shortcuts\" to Allow, then try again.\n\n" +
                    "Or long-press your home screen, choose Widgets and look for the Formula widgets.",
                13, Muted
            )
        },
        confirmButton = {
            TextButton({
                onDismiss()
                openAppSettings(context)
            }) { Label("App settings", 14, Accent, heading = true) }
        },
        dismissButton = { TextButton(onDismiss) { Label("Close", 14) } }
    )
}

private fun openAppSettings(context: Context) {
    context.startActivity(
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", context.packageName, null))
    )
}
