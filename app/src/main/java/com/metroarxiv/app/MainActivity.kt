package com.metroarxiv.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.metroarxiv.app.ui.feed.FeedScreen
import com.metroarxiv.app.ui.reader.ReaderScreen
import com.metroarxiv.app.ui.theme.MetroArxivTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            MetroArxivTheme {
                MetroArxivNavHost()
            }
        }
    }
}

@Composable
private fun MetroArxivNavHost() {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = "feed"
    ) {
        composable("feed") {
            FeedScreen(
                onOpenPaper = { arxivId, mode ->
                    val query = if (mode != null) "?mode=$mode" else ""
                    navController.navigate("reader/${Uri.encode(arxivId)}$query")
                }
            )
        }
        composable(
            route = "reader/{arxivId}?mode={mode}",
            arguments = listOf(
                navArgument("arxivId") { type = NavType.StringType },
                navArgument("mode") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                }
            )
        ) { backStackEntry ->
            val encodedId = backStackEntry.arguments?.getString("arxivId").orEmpty()
            val mode = backStackEntry.arguments?.getString("mode")
            ReaderScreen(
                arxivId = Uri.decode(encodedId),
                initialModeParam = mode,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
