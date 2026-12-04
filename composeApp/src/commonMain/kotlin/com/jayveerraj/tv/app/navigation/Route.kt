package com.jayveerraj.tv.app.navigation

import kotlinx.serialization.Serializable

sealed interface Route {
    @Serializable
    data object Home : Route

    @Serializable
    data object Player : Route

    @Serializable
    data object Settings : Route

    @Serializable
    data object Favorites : Route

    @Serializable
    data object About : Route
}
