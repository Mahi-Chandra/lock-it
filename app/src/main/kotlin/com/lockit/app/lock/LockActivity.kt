package com.lockit.app.lock

import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.OnBackPressedCallback
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.security.BiometricHelper
import com.lockit.engine.LockSessionTracker
import com.lockit.feature.lockscreen.LockScreen
import com.lockit.feature.lockscreen.LockScreenViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.util.function.Consumer
import javax.inject.Inject

private const val WINDOW_BLUR_RADIUS_PX = 72

@AndroidEntryPoint
class LockActivity : FragmentActivity() {
    @Inject
    lateinit var sessionTracker: LockSessionTracker

    @Inject
    lateinit var biometricHelper: BiometricHelper

    private val viewModel: LockScreenViewModel by viewModels()

    private var lockedPackage: String = ""
    private var appLabel: String = ""
    private var isBlurEnabled by mutableStateOf(false)
    private var blurStateListener: Consumer<Boolean>? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        configureSecurityAndWindow()

        lockedPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        if (lockedPackage.isEmpty()) {
            finish()
            return
        }
        appLabel = resolveAppLabel(lockedPackage)
        viewModel.loadTarget(lockedPackage, appLabel)

        onBackPressedDispatcher.addCallback(
            this,
            object : OnBackPressedCallback(true) {
                override fun handleOnBackPressed() {
                    sendToHome()
                }
            },
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()

            LaunchedEffect(state.isUnlocked) {
                if (state.isUnlocked) {
                    sessionTracker.onUnlocked(lockedPackage)
                    finish()
                }
            }

            LaunchedEffect(state.shouldAutoPromptBiometric, state.isReady) {
                if (state.isReady && state.shouldAutoPromptBiometric && !state.isUnlocked) {
                    viewModel.consumeAutoBiometricPrompt()
                    launchBiometricPrompt()
                }
            }

            LockItTheme(themeMode = state.themeMode) {
                LockScreen(
                    state = state,
                    blurActive = isBlurEnabled,
                    onPinDigit = viewModel::onPinDigit,
                    onPinBackspace = viewModel::onPinBackspace,
                    onPatternComplete = viewModel::onPatternComplete,
                    onPasswordChanged = viewModel::onPasswordChanged,
                    onSubmitPassword = viewModel::submitPassword,
                    onRequestBiometric = ::launchBiometricPrompt,
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val newPackage = intent.getStringExtra(EXTRA_PACKAGE_NAME).orEmpty()
        if (newPackage.isNotEmpty() && newPackage != lockedPackage) {
            lockedPackage = newPackage
            appLabel = resolveAppLabel(newPackage)
            viewModel.loadTarget(lockedPackage, appLabel)
        }
    }

    override fun onDestroy() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            blurStateListener?.let { windowManager.removeCrossWindowBlurEnabledListener(it) }
            blurStateListener = null
        }
        super.onDestroy()
    }

    private fun configureSecurityAndWindow() {
        window.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            window.addFlags(WindowManager.LayoutParams.FLAG_BLUR_BEHIND)
            val listener =
                Consumer<Boolean> { enabled ->
                    isBlurEnabled = enabled
                    applyBlurRadius(enabled)
                }
            blurStateListener = listener
            windowManager.addCrossWindowBlurEnabledListener(mainExecutor, listener)
            val enabledNow = windowManager.isCrossWindowBlurEnabled
            isBlurEnabled = enabledNow
            applyBlurRadius(enabledNow)
        }
    }

    private fun applyBlurRadius(enabled: Boolean) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val radius = if (enabled) WINDOW_BLUR_RADIUS_PX else 0
            window.attributes =
                window.attributes.apply {
                    blurBehindRadius = radius
                }
            window.setBackgroundBlurRadius(radius)
        }
    }

    private fun launchBiometricPrompt() {
        if (!biometricHelper.isAvailable() || isFinishing || isDestroyed) return
        biometricHelper.authenticate(
            activity = this,
            title = "Unlock $appLabel",
            subtitle = "Confirm your identity to continue",
            onSuccess = { viewModel.onBiometricSuccess() },
        )
    }

    private fun resolveAppLabel(pkg: String): String = runCatching {
        val info = packageManager.getApplicationInfo(pkg, 0)
        packageManager.getApplicationLabel(info).toString()
    }.getOrDefault(pkg)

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
