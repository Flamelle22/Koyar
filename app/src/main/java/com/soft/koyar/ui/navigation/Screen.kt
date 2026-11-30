package com.soft.koyar.ui.navigation

import kotlinx.serialization.Serializable

/**
 * Screen routes for Navigation architecture.
 */
@Serializable
sealed interface Screen {
    @Serializable
    data object Home : Screen

    @Serializable
    data object Studio : Screen

    @Serializable
    data object Personalization : Screen

    @Serializable
    data object Dashboard : Screen

    @Serializable
    data object Dev : Screen
}
