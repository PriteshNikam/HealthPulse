package com.developersphere.healthpulse.navigation

import kotlinx.serialization.Serializable

@Serializable
sealed class Screen {

    @Serializable
    data object DashboardScreen : Screen()

    @Serializable
    data object PrivacyPolicyScreen : Screen()
}
