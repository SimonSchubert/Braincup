package com.inspiredandroid.braincup.navigation

import androidx.navigation.NavController
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.inspiredandroid.braincup.app.IqTestPlay
import com.inspiredandroid.braincup.app.IqTestResult
import com.inspiredandroid.braincup.app.IqTestReview
import com.inspiredandroid.braincup.app.Playing
import com.inspiredandroid.braincup.app.SessionComplete
import com.inspiredandroid.braincup.app.SessionInterstitial

/**
 * After the system kills the process the back stack is restored, but the running game, daily session
 * or IQ test lived in memory and is gone, so its screen would come back blank. Call once, before
 * anything else navigates: later on the same screens are legitimately on the stack.
 */
internal fun NavController.popRestoredScreensWithoutState() {
    while (currentBackStackEntry?.destination?.needsInMemoryState() == true) {
        if (!popBackStack()) return
    }
}

private fun NavDestination.needsInMemoryState(): Boolean = hasRoute<Playing>() ||
    hasRoute<SessionInterstitial>() ||
    hasRoute<SessionComplete>() ||
    hasRoute<IqTestPlay>() ||
    hasRoute<IqTestResult>() ||
    hasRoute<IqTestReview>()
