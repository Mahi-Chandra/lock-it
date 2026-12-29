package com.lockit.app.debug

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.graphics.drawable.toBitmap
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.lockit.core.data.apps.InstalledAppsSource
import com.lockit.core.designsystem.component.LockItIconButton
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.core.designsystem.theme.LockItTheme
import com.lockit.core.model.ThemeMode
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent

private val AppIconSize = 40.dp
private const val ICON_PX = 96

@EntryPoint
@InstallIn(SingletonComponent::class)
interface DebugDataEntryPoint {
    fun installedAppsSource(): InstalledAppsSource
}

@Composable
fun InstalledAppsDebugScreen(
    themeMode: ThemeMode,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val appsSource =
        remember(context) {
            EntryPointAccessors
                .fromApplication(
                    context.applicationContext,
                    DebugDataEntryPoint::class.java,
                ).installedAppsSource()
        }
    val apps by appsSource.observeInstalledApps().collectAsStateWithLifecycle(initialValue = emptyList())

    LockItTheme(themeMode = themeMode) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                modifier =
                Modifier
                    .fillMaxSize()
                    .safeDrawingPadding(),
            ) {
                Row(
                    modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = LockItSpacing.PageMargin, vertical = LockItSpacing.GutterLg),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
                ) {
                    LockItIconButton(
                        icon = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Back",
                        onClick = onClose,
                    )
                    Column {
                        Text(
                            text = "Installed apps (debug)",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = "${apps.size} launchable apps",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding =
                    PaddingValues(
                        horizontal = LockItSpacing.PageMargin,
                        vertical = LockItSpacing.GutterSm,
                    ),
                    verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterSm),
                ) {
                    items(items = apps, key = { it.packageName }) { app ->
                        val bitmap =
                            remember(app.packageName) {
                                appsSource.loadAppIcon(app.packageName)?.toBitmap(ICON_PX, ICON_PX)?.asImageBitmap()
                            }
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
                                    .padding(horizontal = LockItSpacing.GutterLg, vertical = LockItSpacing.GutterMd),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
                            ) {
                                if (bitmap != null) {
                                    Image(
                                        bitmap = bitmap,
                                        contentDescription = null,
                                        modifier = Modifier.size(AppIconSize),
                                    )
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = app.label,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = app.packageName,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
