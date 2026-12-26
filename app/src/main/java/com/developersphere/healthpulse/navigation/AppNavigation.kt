package com.developersphere.healthpulse.navigation

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.developersphere.healthpulse.presentation.dashboard.DashboardRoute
import com.developersphere.healthpulse.presentation.privacy.PrivacyPolicyScreen

@Composable
fun AppNavigation() {
    val navController = rememberNavController()

    NavHost(navController = navController, startDestination = Screen.DashboardScreen) {
        composable<Screen.DashboardScreen> {
            DashboardRoute(
                onPrivacyPolicyClick = {
                    navController.navigate(Screen.PrivacyPolicyScreen)
                }
            )
        }

        composable<Screen.PrivacyPolicyScreen> {
            PrivacyPolicyScreen(
                onBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}
