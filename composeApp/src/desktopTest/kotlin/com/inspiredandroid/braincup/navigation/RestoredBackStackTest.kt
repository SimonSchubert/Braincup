package com.inspiredandroid.braincup.navigation

import androidx.compose.ui.ImageComposeScene
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.inspiredandroid.braincup.app.Instructions
import com.inspiredandroid.braincup.app.IqTestIntro
import com.inspiredandroid.braincup.app.IqTestPlay
import com.inspiredandroid.braincup.app.IqTestResult
import com.inspiredandroid.braincup.app.IqTestReview
import com.inspiredandroid.braincup.app.MainMenu
import com.inspiredandroid.braincup.app.Playing
import com.inspiredandroid.braincup.app.SessionComplete
import com.inspiredandroid.braincup.app.SessionInterstitial
import com.inspiredandroid.braincup.app.Settings
import com.inspiredandroid.braincup.games.GameType
import javax.swing.SwingUtilities
import kotlin.test.Test
import kotlin.test.assertEquals

class RestoredBackStackTest {

    private val gameId = GameType.NURIKABE.id

    // Navigation refuses to run off the UI thread, which on desktop is Swing's.
    private fun pathAfterRestoring(vararg routes: Any): String {
        lateinit var path: String
        SwingUtilities.invokeAndWait { path = restore(routes.toList()) }
        return path
    }

    private fun restore(routes: List<Any>): String {
        lateinit var navController: NavHostController
        val scene = ImageComposeScene(width = 100, height = 100) {
            navController = rememberNavController()
            NavHost(navController, startDestination = MainMenu) {
                composable<MainMenu> {}
                composable<Settings> {}
                composable<Instructions> {}
                composable<Playing> {}
                composable<SessionInterstitial> {}
                composable<SessionComplete> {}
                composable<IqTestIntro> {}
                composable<IqTestPlay> {}
                composable<IqTestResult> {}
                composable<IqTestReview> {}
            }
        }
        try {
            scene.render()
            routes.forEach { navController.navigate(it) }
            navController.popRestoredScreensWithoutState()
            return navController.currentBackStackEntry!!.toUrlPathSuffix()
        } finally {
            scene.close()
        }
    }

    @Test
    fun aLostGameReturnsToItsInstructions() {
        val path = pathAfterRestoring(Instructions(gameId), Playing(gameId))
        assertEquals(navRouteToPathSuffix(Instructions(gameId)), path)
    }

    @Test
    fun aLostDailySessionReturnsToTheMenu() {
        val menu = navRouteToPathSuffix(MainMenu)
        assertEquals(menu, pathAfterRestoring(SessionInterstitial, Playing(gameId)))
        assertEquals(menu, pathAfterRestoring(SessionComplete))
    }

    @Test
    fun aLostIqTestReturnsToItsIntro() {
        val intro = navRouteToPathSuffix(IqTestIntro)
        assertEquals(intro, pathAfterRestoring(IqTestIntro, IqTestPlay))
        assertEquals(intro, pathAfterRestoring(IqTestIntro, IqTestResult, IqTestReview))
    }

    @Test
    fun screensThatRestoreThemselvesStay() {
        assertEquals("settings", pathAfterRestoring(Settings))
    }
}
