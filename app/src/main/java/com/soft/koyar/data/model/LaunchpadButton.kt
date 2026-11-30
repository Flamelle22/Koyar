package com.soft.koyar.data.model

import kotlinx.serialization.Serializable

/**
 * Represents a single button in the Studio 3x7 Launchpad grid.
 */
@Serializable
data class LaunchpadButton(
    val id: Int,
    val label: String,
    val command: String
)
