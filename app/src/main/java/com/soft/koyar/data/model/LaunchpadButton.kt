package com.soft.koyar.data.model

import kotlinx.serialization.Serializable

/**
 * Represents a single button in the Studio Launchpad grid (15 pads).
 */
@Serializable
data class LaunchpadButton(
    val id: Int,
    val label: String,
    val command: String
)

