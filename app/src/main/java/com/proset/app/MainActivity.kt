package com.proset.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.proset.app.platform.notify.NotificationHelper
import com.proset.app.ui.navigation.ProSetRoot
import com.proset.app.ui.theme.ProSetTheme
import com.proset.app.widget.WidgetBridge
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    private val openTab = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        openTab.value = intent.getStringExtra(NotificationHelper.EXTRA_OPEN)
        val container = (application as ProSetApplication).container
        setContent {
            val oled by container.preferences.oledBlack.collectAsStateWithLifecycle(initialValue = true)
            val tab by openTab
            ProSetTheme(oledBlack = oled) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    ProSetRoot(
                        container = container,
                        openTab = tab
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        openTab.value = intent.getStringExtra(NotificationHelper.EXTRA_OPEN)
    }

    override fun onStart() {
        super.onStart()
        lifecycleScope.launch {
            (application as? ProSetApplication)?.container?.preferences?.ensureWaterRollover()
            WidgetBridge.refresh()
        }
    }
}
