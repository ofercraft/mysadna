package com.feldman.mysadna

import android.content.res.Configuration.ORIENTATION_LANDSCAPE
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavController
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.kyant.backdrop.backdrops.LayerBackdrop
import com.kyant.backdrop.backdrops.layerBackdrop
import com.kyant.backdrop.backdrops.rememberLayerBackdrop

fun isSettingsRouteTransition(from: String?, to: String?): Boolean {
    if (from == null || to == null) return false

    // 🧹 Normalize routes: remove everything after '/' so "Guide/2" -> "Guide"
    val fromKey = from.substringBefore('/')
    val toKey = to.substringBefore('/')

    // 🔒 Safely look up enums
    val fromDest = Dest.entries.find { it.name.equals(fromKey, ignoreCase = true) }
    val toDest = Dest.entries.find { it.name.equals(toKey, ignoreCase = true) }

    if (fromDest == null || toDest == null) return false

    val fromIsSettings = fromDest.parent != null
    val toIsSettings = toDest.parent != null
    return fromIsSettings || toIsSettings
}

@Composable
fun AppNavHost(
    navController: NavHostController,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop = rememberLayerBackdrop(),
) {
    val items = Dest.entries
    var prevRoute by remember { mutableStateOf<String?>(null) }
    var currentRoute by remember { mutableStateOf<String?>(null) }
    var prevIndex by remember { mutableIntStateOf(0) }
    var forward by remember { mutableStateOf(true) }

    DisposableEffect(navController) {
        val listener = NavController.OnDestinationChangedListener { _, destination, _ ->
            val newRoute = destination.route ?: return@OnDestinationChangedListener

            val oldRoute = currentRoute
            if (oldRoute != null && newRoute != oldRoute) {
                val oldIndex = items.indexOfFirst {
                    oldRoute.startsWith(it.name, ignoreCase = true)
                }.takeIf { it != -1 } ?: prevIndex
                val newIndex = items.indexOfFirst {
                    newRoute.startsWith(it.name, ignoreCase = true)
                }.takeIf { it != -1 } ?: oldIndex
                forward = newIndex > oldIndex

                println("new: $newRoute $newIndex, old: $oldRoute $oldIndex forward $forward")
                prevIndex = newIndex
            }

            prevRoute = oldRoute
            currentRoute = newRoute
        }

        navController.addOnDestinationChangedListener(listener)
        onDispose { navController.removeOnDestinationChangedListener(listener) }
    }

    val settingsTransition = remember(currentRoute, prevRoute) {
        isSettingsRouteTransition(prevRoute, currentRoute)
    }
    val duration = 400
    val isLandscape = LocalConfiguration.current.orientation == ORIENTATION_LANDSCAPE
    val easing = LinearOutSlowInEasing

    NavHost(
        navController = navController,
        startDestination = Dest.Home.name,
        enterTransition = {
            when {
                settingsTransition -> fadeIn(animationSpec = tween(duration, easing = easing))
                forward -> {
                    // Landscape → slide up, Portrait → slide right
                    val slideIn = if (isLandscape)
                        slideInVertically(initialOffsetY = { it / 6 }, animationSpec = tween(duration, easing = easing))
                    else
                        slideInHorizontally(initialOffsetX = { it / 6 }, animationSpec = tween(duration, easing = easing))

                    scaleIn(initialScale = 0.92f, animationSpec = tween(duration, easing = easing)) +
                            fadeIn(animationSpec = tween(duration, easing = easing)) + slideIn
                }
                else -> {
                    // Landscape → slide down, Portrait → slide left
                    val slideIn = if (isLandscape)
                        slideInVertically(initialOffsetY = { -it / 6 }, animationSpec = tween(duration, easing = easing))
                    else
                        slideInHorizontally(initialOffsetX = { -it / 6 }, animationSpec = tween(duration, easing = easing))

                    scaleIn(initialScale = 0.92f, animationSpec = tween(duration, easing = easing)) +
                            fadeIn(animationSpec = tween(duration, easing = easing)) + slideIn
                }
            }
        },
        exitTransition = {
            when {
                settingsTransition -> fadeOut(animationSpec = tween(duration, easing = easing))
                forward -> {
                    // Landscape → slide down, Portrait → slide left
                    val slideOut = if (isLandscape)
                        slideOutVertically(targetOffsetY = { -it / 8 }, animationSpec = tween(duration, easing = easing))
                    else
                        slideOutHorizontally(targetOffsetX = { -it / 8 }, animationSpec = tween(duration, easing = easing))

                    scaleOut(targetScale = 0.95f, animationSpec = tween(duration, easing = easing)) +
                            fadeOut(animationSpec = tween(duration, easing = easing)) + slideOut
                }
                else -> {
                    // Landscape → slide up, Portrait → slide right
                    val slideOut = if (isLandscape)
                        slideOutVertically(targetOffsetY = { it / 8 }, animationSpec = tween(duration, easing = easing))
                    else
                        slideOutHorizontally(targetOffsetX = { it / 8 }, animationSpec = tween(duration, easing = easing))

                    scaleOut(targetScale = 0.95f, animationSpec = tween(duration, easing = easing)) +
                            fadeOut(animationSpec = tween(duration, easing = easing)) + slideOut
                }
            }
        },
        popEnterTransition = {
            scaleIn(initialScale = 0.92f, animationSpec = tween(duration, easing = easing)) +
                    fadeIn(animationSpec = tween(duration, easing = easing))
        },
        popExitTransition = {
            scaleOut(targetScale = 0.95f, animationSpec = tween(duration, easing = easing)) +
                    fadeOut(animationSpec = tween(duration, easing = easing))
        },
        modifier = modifier
    ) {
        composable(Dest.Home.name) { HomeScreen() }
        composable(Dest.Guides.name) {
            GuidesScreen(
                onGuideClick = { id -> navController.navigate("${Dest.Guide.name}/$id") },
                backdrop = backdrop
            )
        }

        composable(
            route = "${Dest.Guide.name}/{id}",
            arguments = listOf(navArgument("id") { type = NavType.IntType })
        ) { backStackEntry ->
            val guideId = backStackEntry.arguments?.getInt("id") ?: 0
            GuideScreen(guideId = guideId)
        }

        composable(Dest.Inventory.name) { InventoryScreen() }
    }

}
