package com.lockit.app.navigation

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.ui.graphics.vector.ImageVector

enum class LockItDestination(
    val route: String,
    val label: String,
    val icon: ImageVector,
) {
    HOME(
        route = "home",
        label = "Home",
        icon = Icons.Rounded.Home,
    ),
    APPS(
        route = "apps",
        label = "Apps",
        icon = Icons.Rounded.Apps,
    ),
    CUSTOM_LOCK(
        route = "custom_lock",
        label = "Custom Lock",
        icon = Icons.Rounded.Lock,
    ),
    SETTINGS(
        route = "settings",
        label = "Settings",
        icon = Icons.Rounded.Settings,
    ),
    ;

    companion object {
        fun fromRoute(route: String?): LockItDestination = entries.firstOrNull { it.route == route } ?: HOME
    }
}
