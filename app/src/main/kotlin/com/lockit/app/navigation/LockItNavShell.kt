package com.lockit.app.navigation

import androidx.activity.compose.BackHandler
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.lockit.app.R
import com.lockit.app.reliability.KeepRunningScreen
import com.lockit.app.reliability.ReliabilityEntryPoint
import com.lockit.core.designsystem.component.LockItDrawerItem
import com.lockit.core.designsystem.theme.LockItMotion
import com.lockit.core.designsystem.theme.LockItShapeTokens
import com.lockit.core.designsystem.theme.LockItSpacing
import com.lockit.feature.apps.AppsScreen
import com.lockit.feature.customlock.CustomLockScreen
import com.lockit.feature.home.HomeScreen
import com.lockit.feature.settings.SettingsScreen
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.launch

private val DrawerWidth = 288.dp
private val DrawerIconSize = 40.dp
private val DrawerIconForegroundScale = 56.dp

@Composable
fun LockItNavShell(
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    onDrawerTitleTap: () -> Unit = {},
) {
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val scope = rememberCoroutineScope()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = LockItDestination.fromRoute(backStackEntry?.destination?.route)
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val reliabilityEntryPoint =
        remember(context) {
            EntryPointAccessors.fromApplication(
                context.applicationContext,
                ReliabilityEntryPoint::class.java,
            )
        }
    var showKeepRunning by remember { mutableStateOf(false) }
    var healthIssueMessage by remember { mutableStateOf<String?>(null) }

    fun evaluateHealth() {
        val perms = reliabilityEntryPoint.permissionStatusChecker().check()
        val controller = reliabilityEntryPoint.protectionController()
        healthIssueMessage =
            when {
                !perms.usageAccess -> "Usage access is turned off"
                !perms.displayOverApps -> "Display over other apps is turned off"
                !controller.isServiceRunning() -> "Protection service stopped"
                else -> null
            }
    }

    DisposableEffect(lifecycleOwner) {
        evaluateHealth()
        val observer =
            LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    evaluateHealth()
                }
            }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showKeepRunning) {
        BackHandler {
            showKeepRunning = false
            evaluateHealth()
        }
        KeepRunningScreen(
            onBack = {
                showKeepRunning = false
                evaluateHealth()
            },
            modifier = modifier,
        )
        return
    }

    // Predictive back closes the drawer before exiting or popping navigation
    BackHandler(enabled = drawerState.isOpen) {
        scope.launch { drawerState.close() }
    }

    val navigateTo: (LockItDestination) -> Unit = { destination ->
        if (destination != currentDestination) {
            navController.navigate(destination.route) {
                popUpTo(navController.graph.findStartDestination().id) {
                    saveState = true
                }
                launchSingleTop = true
                restoreState = true
            }
        }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        modifier = modifier,
        gesturesEnabled = true,
        drawerContent = {
            LockItDrawerContent(
                currentDestination = currentDestination,
                onSelectDestination = { destination ->
                    scope.launch { drawerState.close() }
                    navigateTo(destination)
                },
                onClose = { scope.launch { drawerState.close() } },
                onHeaderTitleTap = onDrawerTitleTap,
            )
        },
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.surface,
        ) {
            NavHost(
                navController = navController,
                startDestination = LockItDestination.HOME.route,
                modifier = Modifier.fillMaxSize(),
                enterTransition = { fadeIn(LockItMotion.stateChangeSpec()) },
                exitTransition = { fadeOut(LockItMotion.stateChangeSpec()) },
                popEnterTransition = { fadeIn(LockItMotion.stateChangeSpec()) },
                popExitTransition = { fadeOut(LockItMotion.stateChangeSpec()) },
            ) {
                composable(LockItDestination.HOME.route) {
                    HomeScreen(
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onNavigateApps = { navigateTo(LockItDestination.APPS) },
                        onNavigateSettings = { navigateTo(LockItDestination.SETTINGS) },
                        healthIssueMessage = healthIssueMessage,
                        onFixPermissions = { showKeepRunning = true },
                    )
                }
                composable(LockItDestination.APPS.route) {
                    AppsScreen(
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                    )
                }
                composable(LockItDestination.CUSTOM_LOCK.route) {
                    CustomLockScreen(
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                    )
                }
                composable(LockItDestination.SETTINGS.route) {
                    SettingsScreen(
                        onOpenDrawer = { scope.launch { drawerState.open() } },
                        onOpenReliabilityGuide = { showKeepRunning = true },
                    )
                }
            }
        }
    }
}

@Composable
private fun LockItDrawerContent(
    currentDestination: LockItDestination,
    onSelectDestination: (LockItDestination) -> Unit,
    onClose: () -> Unit,
    onHeaderTitleTap: () -> Unit,
) {
    ModalDrawerSheet(
        modifier =
        Modifier
            .width(DrawerWidth)
            .fillMaxHeight(),
        drawerShape = LockItShapeTokens.DrawerEnd,
        drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        drawerContentColor = MaterialTheme.colorScheme.onSurface,
        drawerTonalElevation = 0.dp,
    ) {
        Column(
            modifier =
            Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .padding(LockItSpacing.GutterLg),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(LockItSpacing.GutterMd),
                    modifier =
                    Modifier.clickable(
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = onHeaderTitleTap,
                    ),
                ) {
                    Box(
                        modifier =
                        Modifier
                            .size(DrawerIconSize)
                            .clip(LockItShapeTokens.Small)
                            .background(colorResource(R.color.ic_launcher_background)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Image(
                            painter = painterResource(R.mipmap.ic_launcher_foreground),
                            contentDescription = "Lock It app icon",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.size(DrawerIconForegroundScale),
                        )
                    }
                    Text(
                        text = stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(LockItSpacing.TouchTarget),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Close navigation",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Spacer(modifier = Modifier.height(LockItSpacing.GutterXl))

            Column(verticalArrangement = Arrangement.spacedBy(LockItSpacing.GutterXs)) {
                LockItDestination.entries.forEach { destination ->
                    LockItDrawerItem(
                        label = destination.label,
                        icon = destination.icon,
                        selected = destination == currentDestination,
                        onClick = { onSelectDestination(destination) },
                    )
                }
            }
        }
    }
}
