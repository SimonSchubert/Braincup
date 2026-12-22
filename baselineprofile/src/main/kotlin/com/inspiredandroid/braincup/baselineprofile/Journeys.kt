package com.inspiredandroid.braincup.baselineprofile

import android.content.Intent
import android.net.Uri
import androidx.benchmark.macro.MacrobenchmarkScope
import androidx.test.uiautomator.By
import androidx.test.uiautomator.Direction
import androidx.test.uiautomator.Until

const val PACKAGE_NAME = "com.inspiredandroid.braincup"

private const val ACTION_OPEN_ROUTE = "$PACKAGE_NAME.action.OPEN_ROUTE"
private const val WAIT_MS = 5_000L

/** Opens a screen the way a launcher shortcut does: braincup://open/<pathSuffix>. */
fun MacrobenchmarkScope.openRoute(pathSuffix: String) {
    val intent = Intent(ACTION_OPEN_ROUTE, Uri.parse("braincup://open/$pathSuffix"))
        .setClassName(PACKAGE_NAME, "$PACKAGE_NAME.MainActivity")
    startActivityAndWait(intent)
    device.waitForIdle()
}

/** Flings the main scrollable down and back up again. */
fun MacrobenchmarkScope.scrollDownAndUp(times: Int = 2) {
    val list = device.findObject(By.scrollable(true)) ?: return
    // Keep clear of the gesture navigation area at the bottom edge.
    list.setGestureMargin(device.displayWidth / 5)
    repeat(times) { list.fling(Direction.DOWN) }
    device.waitForIdle()
    repeat(times) { list.fling(Direction.UP) }
    device.waitForIdle()
}

/** Starts the game from its instructions screen and taps around the board for a while. */
fun MacrobenchmarkScope.playGame(urlSlug: String) {
    openRoute(urlSlug)
    device.wait(Until.findObject(By.text("Start")), WAIT_MS)?.click() ?: return
    device.waitForIdle()
    val w = device.displayWidth
    val h = device.displayHeight
    listOf(0.3f to 0.45f, 0.7f to 0.55f, 0.5f to 0.65f, 0.4f to 0.5f).forEach { (x, y) ->
        device.click((w * x).toInt(), (h * y).toInt())
        Thread.sleep(300)
    }
    device.waitForIdle()
}
