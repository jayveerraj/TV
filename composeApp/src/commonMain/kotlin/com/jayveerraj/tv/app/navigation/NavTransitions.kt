package com.jayveerraj.tv.app.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute

private const val DURATION_MS = 250
private const val SLIDE_DIVISOR = 12
private const val PLAYER_INITIAL_SCALE = 0.92f

private typealias NavTransitionScope = AnimatedContentTransitionScope<NavBackStackEntry>

private val NavBackStackEntry.isPlayer: Boolean
    get() = destination.hasRoute<Route.Player>()

private fun fade(): EnterTransition = fadeIn(tween(DURATION_MS))

private fun fadeAway(): ExitTransition = fadeOut(tween(DURATION_MS))

/** Screens slide a little in the direction of travel; the player only cross-fades with them. */
internal fun NavTransitionScope.screenEnter(forward: Boolean): EnterTransition =
    if (initialState.isPlayer) {
        fade()
    } else {
        fade() + slideInHorizontally(tween(DURATION_MS)) { width -> (if (forward) width else -width) / SLIDE_DIVISOR }
    }

internal fun NavTransitionScope.screenExit(forward: Boolean): ExitTransition =
    if (targetState.isPlayer) {
        fadeAway()
    } else {
        fadeAway() + slideOutHorizontally(tween(DURATION_MS)) { width -> (if (forward) -width else width) / SLIDE_DIVISOR }
    }

internal fun playerEnter(): EnterTransition = fade() + scaleIn(tween(DURATION_MS), initialScale = PLAYER_INITIAL_SCALE)

internal fun playerReturn(): EnterTransition = fade()

internal fun playerExit(): ExitTransition = fadeAway()
