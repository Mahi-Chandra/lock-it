package com.lockit.app.reliability

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.BatteryChargingFull
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.lockit.core.designsystem.component.LockItIconButton
import com.lockit.core.designsystem.component.LockItPrimaryButton
import com.lockit.core.designsystem.component.LockItTonalButton
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.engine.ProtectionController
import com.lockit.feature.onboarding.OnboardingPermissions
import com.lockit.feature.onboarding.PermissionIntents
import com.lockit.feature.onboarding.PermissionStatusChecker
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

private val StatusIconSize = 18.dp

@EntryPoint
@InstallIn(SingletonComponent::class)
interface ReliabilityEntryPoint {
    fun permissionStatusChecker(): PermissionStatusChecker

    fun protectionController(): ProtectionController
}

@Composable
fun KeepRunningScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val entryPoint =
        remember(context) {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                ReliabilityEntryPoint::class.java,
            )
        }
    val checker = entryPoint.permissionStatusChecker()
    val controller = entryPoint.protectionController()

    var permissions by remember { mutableStateOf(checker.check()) }
    var serviceRunning by remember { mutableStateOf(controller.isServiceRunning()) }

    val notificationLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
            permissions = checker.check()
        }

    DisposableEffect(lifecycleOwner) {
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    permissions = checker.check()
                    if (permissions.usageAccess && !controller.isServiceRunning()) {
                        controller.startService()
                    }
                    serviceRunning = controller.isServiceRunning()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    KeepRunningContent(
        permissions = permissions,
        serviceRunning = serviceRunning,
        onBack = onBack,
        onOpenUsageAccess = { context.startActivity(PermissionIntents.usageAccess()) },
        onOpenOverlay = { context.startActivity(PermissionIntents.overlay(context.packageName)) },
        onOpenNotifications = {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !permissions.notifications) {
                notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                context.startActivity(PermissionIntents.notifications(context.packageName))
            }
        },
        onRestartService = {
            controller.startService()
            serviceRunning = controller.isServiceRunning()
        },
        onOpenAppDetails = {
            val intent =
                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                    data = Uri.fromParts("package", context.packageName, null)
                }
            context.startActivity(intent)
        },
        modifier = modifier,
    )
}

@Composable
private fun KeepRunningContent(
    permissions: OnboardingPermissions,
    serviceRunning: Boolean,
    onBack: () -> Unit,
    onOpenUsageAccess: () -> Unit,
    onOpenOverlay: () -> Unit,
    onOpenNotifications: () -> Unit,
    onRestartService: () -> Unit,
    onOpenAppDetails: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterLg),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterLg),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                LockItIconButton(
                    icon = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    onClick = onBack,
                )
                Text(
                    text = "Keep Lock It running",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm)) {
                Text(
                    text = "Required permissions",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                HealthPermissionRow(
                    title = "Usage access",
                    subtitle = "Detects when a locked app opens",
                    granted = permissions.usageAccess,
                    onClick = onOpenUsageAccess,
                )
                HealthPermissionRow(
                    title = "Display over other apps",
                    subtitle = "Shows the lock screen reliably",
                    granted = permissions.displayOverApps,
                    onClick = onOpenOverlay,
                )
                HealthPermissionRow(
                    title = "Notifications",
                    subtitle = "Shows protection status & pause timer",
                    granted = permissions.notifications,
                    onClick = onOpenNotifications,
                )
            }

            if (permissions.usageAccess && permissions.displayOverApps && !serviceRunning) {
                LockItPrimaryButton(
                    text = "Restart protection",
                    leadingIcon = Icons.Rounded.Refresh,
                    onClick = onRestartService,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            OemBatteryGuidanceCard(onOpenAppDetails = onOpenAppDetails)
        }
    }
}

@Composable
private fun HealthPermissionRow(title: String, subtitle: String, granted: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = LockItShapeTokens.Large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier =
            Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = LockItSpacing.TouchTarget)
                .clickable(onClick = onClick)
                .padding(horizontal = LockItSpacing.GutterLg, vertical = LockItSpacing.GutterMd),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = if (granted) "Enabled" else "Disabled",
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(StatusIconSize),
            )
            Text(
                text = if (granted) "Enabled" else "Fix",
                style = MaterialTheme.typography.labelMedium,
                color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
            )
        }
    }
}

@Composable
private fun OemBatteryGuidanceCard(onOpenAppDetails: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = LockItShapeTokens.Large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        tonalElevation = 0.dp,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(LockItSpacing.GutterLg),
            verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
            ) {
                Icon(
                    imageVector = Icons.Rounded.BatteryChargingFull,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "Battery & background tips",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text =
                "• Samsung: Battery → Unrestricted\n" +
                    "• Xiaomi / Poco: Battery saver → No restrictions & enable Autostart\n" +
                    "• Oppo / Realme / OnePlus: Allow background activity\n" +
                    "• Vivo: Battery → High background power consumption",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LockItTonalButton(
                text = "Open app settings",
                onClick = onOpenAppDetails,
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}
