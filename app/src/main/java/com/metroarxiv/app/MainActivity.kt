package com.metroarxiv.app

import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.metroarxiv.app.ui.feed.FeedScreen
import com.metroarxiv.app.ui.reader.ReaderScreen
import com.metroarxiv.app.ui.theme.AppTheme
import com.metroarxiv.app.ui.theme.MetroArxivTheme

class MainActivity : FragmentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            var currentTheme by remember { mutableStateOf(AppTheme.load(this)) }
            MetroArxivTheme(appTheme = currentTheme) {
                MetroArxivNavHost(
                    currentTheme = currentTheme,
                    onSelectTheme = { theme ->
                        currentTheme = theme
                        AppTheme.save(this, theme)
                    }
                )
            }
        }
    }
}

@Composable
private fun MetroArxivNavHost(
    currentTheme: AppTheme,
    onSelectTheme: (AppTheme) -> Unit
) {
    val navController = rememberNavController()
    NavHost(
        navController = navController,
        startDestination = "feed"
    ) {
        composable("feed") {
            FeedScreen(
                currentTheme = currentTheme,
                onSelectTheme = onSelectTheme,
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
