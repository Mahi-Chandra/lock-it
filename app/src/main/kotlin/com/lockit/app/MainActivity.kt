package com.lockit.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.lifecycleScope
import com.lockit.app.debug.LockItAppEntry
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.engine.ProtectionController
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject
    lateinit var settingsRepository: SettingsRepository

    @Inject
    lateinit var protectionController: ProtectionController

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            val current = settings
            if (current == null) {
                LockItTheme {
                    Surface(modifier = Modifier.fillMaxSize()) {}
                }
            } else {
                LockItAppEntry(
                    themeMode = current.themeMode,
                    onboardingDone = current.onboardingDone,
                )
            }
        }
    }

    override fun onResume() {
        super.onResume()
        lifecycleScope.launch {
            val settings = settingsRepository.settings.first()
            if (settings.onboardingDone && settings.protectionEnabled && protectionController.canMonitor()) {
                protectionController.startService()
            }
        }
    }
}
