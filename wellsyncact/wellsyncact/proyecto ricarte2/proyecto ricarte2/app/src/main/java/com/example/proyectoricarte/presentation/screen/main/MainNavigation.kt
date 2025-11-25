package com.example.proyectoricarte.presentation.screen.main

import androidx.compose.runtime.Composable
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.proyectoricarte.presentation.screen.activity.ActivityScreen
import com.example.proyectoricarte.presentation.screen.dashboard.DashboardScreen
import com.example.proyectoricarte.presentation.screen.heartrate.HeartRateScreen
import com.example.proyectoricarte.presentation.screen.login.LoginScreen
import com.example.proyectoricarte.presentation.screen.login.RegisterScreen
import com.example.proyectoricarte.presentation.screen.profile.ProfileSetupScreen
import com.example.proyectoricarte.presentation.screen.reports.ReportsScreen
import com.example.proyectoricarte.presentation.screen.settings.SettingsScreen
import com.example.proyectoricarte.presentation.screen.sleep.SleepScreen
import com.example.proyectoricarte.presentation.screen.splash.SplashScreen

@Composable
fun MainNavigation() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "splash"
    ) {
        composable("splash") {
            SplashScreen(navController = navController)
        }
        composable("login") {
            LoginScreen(navController = navController)
        }
        composable("register") {
            RegisterScreen(navController = navController)
        }
        composable("profile_setup") {
            ProfileSetupScreen(navController = navController)
        }
        composable("dashboard") {
            DashboardScreen(navController = navController)
        }
        composable("heartrate") {
            HeartRateScreen(navController = navController)
        }
        composable("activity") {
            ActivityScreen(navController = navController)
        }
        composable("sleep") {
            SleepScreen(navController = navController)
        }
        composable("reports") {
            ReportsScreen(navController = navController)
        }
        composable("settings") {
            SettingsScreen(navController = navController)
        }
    }
}