package com.inspiredandroid.braincup.baselineprofile

import androidx.benchmark.macro.junit4.BaselineProfileRule
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Records the classes and methods the common journeys run: startup to the main menu, scrolling it,
 * a few games from different categories, the Learn section and the board games. ART compiles them
 * ahead of time at install, so they do not start out interpreted or waiting for the JIT.
 */
@RunWith(AndroidJUnit4::class)
class BaselineProfileGenerator {

    @get:Rule
    val rule = BaselineProfileRule()

    @Test
    fun generate() = rule.collect(packageName = PACKAGE_NAME, includeInStartupProfile = true) {
        pressHome()
        startActivityAndWait()
        scrollDownAndUp()

        listOf("MentalCalculation", "SchulteTable", "MiniSudoku", "VisualMemory", "ColorConfusion", "Wordle")
            .forEach(::playGame)

        openRoute("learn")
        scrollDownAndUp(times = 1)
        openRoute("sudoku/easy-01")
        openRoute("chess/VS_HUMAN/EASY")
        openRoute("settings")
        scrollDownAndUp(times = 1)
        openRoute("achievements")
        scrollDownAndUp(times = 1)
    }
}
