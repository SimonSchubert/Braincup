package com.inspiredandroid.braincup.normalsudoku

import kotlin.test.Test
import kotlin.test.assertEquals

class NormalSudokuPuzzlesTest {

    @Test
    fun shippedPuzzlesAreWhatTheGeneratorProduces() {
        assertEquals(NormalSudokuGenerator.generate(), NormalSudokuPuzzles.all)
    }

    @Test
    fun everyPuzzleHasExactlyOneSolutionAndItIsTheStoredOne() {
        NormalSudokuPuzzles.all.forEach { puzzle ->
            assertEquals(1, NormalSudokuGenerator.countSolutions(puzzle.clues, max = 2), puzzle.id)
            puzzle.clues.forEachIndexed { index, clue ->
                if (clue != '0') assertEquals(puzzle.solution[index], clue, "${puzzle.id} cell $index")
            }
        }
    }

    @Test
    fun tenPuzzlesPerDifficulty() {
        SudokuDifficulty.entries.forEach { assertEquals(10, NormalSudokuPuzzles.byDifficulty(it).size) }
    }
}
