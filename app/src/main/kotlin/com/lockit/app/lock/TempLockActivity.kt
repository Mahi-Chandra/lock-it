package com.lockit.app.lock

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockit.core.data.datastore.SettingsRepository
import com.lockit.core.designsystem.component.LockItPrimaryButton
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.ThemeMode
import com.lockit.engine.LockSessionTracker
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject

/**
 * Temporary debug lock screen for Step 10 end-to-end verification.
 * Replaced by the full LockActivity in Step 11.
 */
@AndroidEntryPoint
class TempLockActivity : ComponentActivity() {
    @Inject
    lateinit var sessionTracker: LockSessionTracker

    @Inject
    lateinit var settingsRepository: SettingsRepository

    private var lockedPackage: String = ""

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        lockedPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        if (lockedPackage.isEmpty()) {
            finish()
            return
        }

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    sendToHome()
                }
            },
        )

        val appLabel = resolveAppLabel(lockedPackage)

        setContent {
            val settings by settingsRepository.settings.collectAsStateWithLifecycle(initialValue = null)
            LockItTheme(themeMode = settings?.themeMode ?: ThemeMode.LIGHT) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.surface,
                ) {
                    Column(
                        modifier =
                        Modifier
                            .fillMaxSize()
                            .safeDrawingPadding()
                            .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.Section),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "Locked: $lockedPackage",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(LockItSpacing.GutterSm))
                        Text(
                            text = appLabel,
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                        )
                        Spacer(modifier = Modifier.height(LockItSpacing.GutterXl))
                        LockItPrimaryButton(
                            text = "Unlock",
                            onClick = {
                                sessionTracker.onUnlocked(lockedPackage)
                                finish()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val newPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        if (newPackage.isNotEmpty()) {
            lockedPackage = newPackage
        }
    }

    private fun resolveAppLabel(pkg: String): String = try {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    } catch (_: Exception) {
        pkg
    }

    private fun sendToHome() {
        val homeIntent =
            Intent(Intent.ACTION_MAIN).apply {
                addCategory(Intent.CATEGORY_HOME)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK
            }
        startActivity(homeIntent)
        finish()
    }

    companion object {
        const val EXTRA_PACKAGE_NAME = "extra_locked_package"
    }
}
