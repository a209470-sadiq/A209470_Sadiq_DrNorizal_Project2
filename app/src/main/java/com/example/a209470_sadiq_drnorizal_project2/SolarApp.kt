package com.example.a209470_sadiq_drnorizal_project2

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController

/**
 * NavController + NavHost with 10 routes.
 * The ViewModel is created ONCE here and passed to every screen, so they all share the same data.
 */
@Composable
fun SolarApp() {
    val navController = rememberNavController()
    val viewModel: SolarViewModel = viewModel()

    NavHost(navController = navController, startDestination = Routes.HOME) {
        composable(Routes.HOME) {
            SolarCalcScreen(
                viewModel = viewModel,
                onOpenSetup = { navController.navigate(Routes.SETUP) },
                onOpenSolarManager = { navController.navigate(Routes.SOLAR_MANAGER) },
                onOpenSunTools = { navController.navigate(Routes.SUN_TOOLS) },
                onOpenSunAr = { navController.navigate(Routes.SUN_AR) },
                onOpenAppliancePlanner = { navController.navigate(Routes.APPLIANCE_PLANNER) },
                onOpenLiveSolar = { navController.navigate(Routes.LIVE_SOLAR) },
                onOpenCommunity = { navController.navigate(Routes.COMMUNITY) },
                onOpenAbout = { navController.navigate(Routes.ABOUT) },
            )
        }
        composable(Routes.SETUP) {
            SetupScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSaved = {
                    // Go to the summary, and remove the form from the back stack.
                    navController.navigate(Routes.SUMMARY) {
                        popUpTo(Routes.HOME)
                    }
                },
            )
        }
        composable(Routes.SUMMARY) {
            SummaryScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onEdit = { navController.navigate(Routes.SETUP) },
                onHome = { navController.popBackStack(Routes.HOME, inclusive = false) },
                onCommunity = { navController.navigate(Routes.COMMUNITY) },
            )
        }
        composable(Routes.SOLAR_MANAGER) {
            SolarManagerScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
                onSummary = { navController.navigate(Routes.SUMMARY) },
            )
        }
        composable(Routes.SUN_TOOLS) {
            SunToolsScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.SUN_AR) {
            SunArScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
        }
        composable(Routes.APPLIANCE_PLANNER) {
            AppliancePlannerScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.LIVE_SOLAR) {
            LiveSolarScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.COMMUNITY) {
            CommunityScreen(
                viewModel = viewModel,
                onBack = { navController.popBackStack() },
            )
        }
        composable(Routes.ABOUT) {
            AboutScreen(onBack = { navController.popBackStack() })
        }
    }
}
