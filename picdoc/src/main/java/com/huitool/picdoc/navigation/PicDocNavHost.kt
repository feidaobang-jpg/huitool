package com.huitool.picdoc.navigation

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.huitool.picdoc.AboutDialog
import com.huitool.picdoc.AnalyticsManager
import com.huitool.picdoc.RatingDialog
import com.huitool.picdoc.FeedbackUtils
import com.huitool.picdoc.R
import com.huitool.picdoc.model.ToolIds
import com.huitool.picdoc.ui.common.openPlayStore
import com.huitool.picdoc.ui.common.openWebPage
import com.huitool.picdoc.ui.home.HomeScreen
import com.huitool.picdoc.ui.ocr.OcrScreen
import com.huitool.picdoc.ui.pdf.PdfScreen
import com.huitool.picdoc.ui.photo.PhotoScreen

@Composable
fun PicDocNavHost() {
    val navController = rememberNavController()
    val context = LocalContext.current
    var lastBackTime by remember { mutableStateOf(0L) }
    var showAboutDialog by remember { mutableStateOf(false) }
    var showRatingDialog by remember { mutableStateOf(false) }
    val pressAgainExitText = stringResource(R.string.press_again_exit)

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    LaunchedEffect(Unit) {
        FeedbackUtils.markAppOpened(context)
    }

    LaunchedEffect(currentRoute) {
        AnalyticsManager.logScreenView(AnalyticsManager.routeToScreenName(currentRoute))
    }

    val isHome = currentRoute == NavRoutes.HOME || currentRoute == null

    BackHandler(enabled = isHome) {
        val currentTime = System.currentTimeMillis()
        if (currentTime - lastBackTime < 2000) {
            (context as? Activity)?.finish()
        } else {
            lastBackTime = currentTime
            Toast.makeText(context, pressAgainExitText, Toast.LENGTH_SHORT).show()
        }
    }

    NavHost(navController = navController, startDestination = NavRoutes.HOME) {
        composable(NavRoutes.HOME) {
            HomeScreen(
                onNavigateToOcr = {
                    AnalyticsManager.logHomeToolTap(ToolIds.OCR)
                    navController.navigate(NavRoutes.OCR)
                },
                onNavigateToPdf = {
                    AnalyticsManager.logHomeToolTap(ToolIds.PDF)
                    navController.navigate(NavRoutes.PDF)
                },
                onNavigateToIdPhoto = {
                    AnalyticsManager.logHomeToolTap(ToolIds.PHOTO)
                    navController.navigate(NavRoutes.PHOTO)
                },
                onRate = { showRatingDialog = true },
                onAbout = { showAboutDialog = true }
            )
        }
        composable(NavRoutes.OCR) {
            OcrScreen(
                onBack = {
                    AnalyticsManager.logScreenBack(AnalyticsManager.Screens.OCR)
                    navController.popBackStack()
                }
            )
        }
        composable(NavRoutes.PDF) {
            PdfScreen(
                onBack = {
                    AnalyticsManager.logScreenBack(AnalyticsManager.Screens.PDF)
                    navController.popBackStack()
                }
            )
        }
        composable(NavRoutes.PHOTO) {
            PhotoScreen(
                onBack = {
                    AnalyticsManager.logScreenBack(AnalyticsManager.Screens.ID_PHOTO)
                    navController.popBackStack()
                }
            )
        }
    }

    if (showRatingDialog) {
        RatingDialog(
            onDismiss = { showRatingDialog = false },
            onRate = { openPlayStore(context, context.packageName) }
        )
    }

    if (showAboutDialog) {
        AboutDialog(
            onDismiss = { showAboutDialog = false },
            onPrivacyClick = { openWebPage(context, context.getString(R.string.privacy_policy_url)) }
        )
    }
}
