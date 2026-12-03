package com.inspiredandroid.braincup.games

import com.inspiredandroid.braincup.app.FeedbackMessage
import com.inspiredandroid.braincup.app.FigureCell
import com.inspiredandroid.braincup.games.tools.Direction
import com.inspiredandroid.braincup.games.tools.Figure
import com.inspiredandroid.braincup.games.tools.GameColor
import com.inspiredandroid.braincup.games.tools.Shape
import com.inspiredandroid.braincup.splitToIntList
import kotlinx.collections.immutable.toImmutableList
import kotlin.random.Random

class PathFinderGame : Game() {
    override val adaptiveDifficulty: Boolean = false
    val directions = mutableListOf<Direction>()
    val gridSize = 4
    var lastDirection = Direction.UP
    var startX = 0
    val startY = 0
    var currentX = 0
    var currentY = 0

    val correctIndex: Int get() = currentY * gridSize + currentX

    override fun generateRound() {
        directions.clear()
        lastDirection = Direction.UP
        startX = Random.nextInt(4)
        currentX = startX
        currentY = startY

        while (directions.size < 3 + round) {
            val direction = Direction.entries.random()
            when {
                direction == Direction.UP && currentY == 0 -> {
                }

                direction == Direction.DOWN && currentY == gridSize - 1 -> {
                }

                direction == Direction.LEFT && currentX == 0 -> {
                }

                direction == Direction.RIGHT && currentX == gridSize - 1 -> {
                }

                direction != lastDirection -> {
                    lastDirection = direction
                    directions.add(direction)
                    when (direction) {
                        Direction.UP -> currentY--
                        Direction.RIGHT -> currentX++
                        Direction.DOWN -> currentY++
                        Direction.LEFT -> currentX--
                    }
                }
            }
        }
    }

    private fun correctGridIndex(): Int = currentY * gridSize + currentX + 1

    override fun isCorrect(input: String): Boolean = try {
        val index = input.toInt()
        index == correctGridIndex()
    } catch (ignore: Exception) {
        val coordinates = input.splitToIntList()
        if (coordinates.count() < 2) {
            false
        } else {
            coordinates[0] == currentX + 1 && coordinates[1] == currentY + 1
        }
    }

    override fun solution(): String = "column ${currentX + 1} and row ${currentY + 1}"

    override fun solutionMessage(): FeedbackMessage = FeedbackMessage.GridPosition(currentX + 1, currentY + 1)

    override fun hint(): String? = ""

    override fun toUiState() = com.inspiredandroid.braincup.app.PathFinderUiState(
        directionFigures = directions.map { it.figure }.toImmutableList(),
        grid = List(gridSize) { row ->
            List(gridSize) { col ->
                val isStart = row == startY && col == startX
                FigureCell(
                    Figure(
                        Shape.SQUARE,
                        if (isStart) GameColor.ORANGE else GameColor.GREY_LIGHT,
                    ),
                )
            }.toImmutableList()
        }.toImmutableList(),
    )
}
