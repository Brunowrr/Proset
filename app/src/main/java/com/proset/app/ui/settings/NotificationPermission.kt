package com.proset.app.ui.settings

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import android.content.pm.PackageManager

/**
 * Android 13+: pede POST_NOTIFICATIONS antes de ligar um lembrete.
 */
class NotificationPermissionController(
    private val hasPermission: () -> Boolean,
    private val request: (onResult: (Boolean) -> Unit) -> Unit
) {
    fun set(enabled: Boolean, apply: (Boolean) -> Unit) {
        if (!enabled) {
            apply(false)
            return
        }
        if (hasPermission()) apply(true)
        else request(apply)
    }
}

@Composable
fun rememberNotificationPermission(): NotificationPermissionController {
    val context = LocalContext.current
    var pending by remember { mutableStateOf<((Boolean) -> Unit)?>(null) }
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        pending?.invoke(granted)
        pending = null
    }
    return remember(context, launcher) {
        NotificationPermissionController(
            hasPermission = {
                Build.VERSION.SDK_INT < 33 ||
                    ContextCompat.checkSelfPermission(
                        context,
                        Manifest.permission.POST_NOTIFICATIONS
                    ) == PackageManager.PERMISSION_GRANTED
            },
            request = { onResult ->
                pending = onResult
                launcher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        )
    }
}
