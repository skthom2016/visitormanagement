package com.example.visitormanagement

import android.Manifest
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.visitormanagement.presentation.home.HomeScreen
import com.example.visitormanagement.presentation.visitor.NewVisitorScreen
import com.example.visitormanagement.presentation.viewvisitors.ViewVisitorsScreen
import com.example.visitormanagement.presentation.visitordetail.VisitorDetailScreen
import com.example.visitormanagement.presentation.settings.StorageManagementScreen
import com.example.visitormanagement.ui.theme.VisitormanagementTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {

    private val cameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) {
            // Handle permission denied
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Request camera permission
        cameraPermissionLauncher.launch(Manifest.permission.CAMERA)

        setContent {
            VisitormanagementTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    VisitorManagementNavHost()
                }
            }
        }
    }
}

@Composable
fun VisitorManagementNavHost() {
    val navController = rememberNavController()

    NavHost(
        navController = navController,
        startDestination = "home"
    ) {
        composable("home") {
            HomeScreen(
                onNavigateToNewEntry = {
                    navController.navigate("new_visitor")
                },
                onNavigateToViewVisitors = {
                    navController.navigate("view_visitors")
                },
                onNavigateToSettings = {
                    navController.navigate("storage_settings")
                }
            )
        }

        composable("new_visitor") {
            NewVisitorScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("view_visitors") {
            ViewVisitorsScreen(
                onNavigateBack = {
                    navController.popBackStack()
                },
                onVisitorClick = { visitorId ->
                    navController.navigate("visitor_detail/$visitorId")
                }
            )
        }

        composable(
            route = "visitor_detail/{visitorId}",
            arguments = listOf(navArgument("visitorId") { type = NavType.LongType })
        ) { backStackEntry ->
            val visitorId = backStackEntry.arguments?.getLong("visitorId") ?: 0L
            VisitorDetailScreen(
                visitorId = visitorId,
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }

        composable("storage_settings") {
            StorageManagementScreen(
                onNavigateBack = {
                    navController.popBackStack()
                }
            )
        }
    }
}