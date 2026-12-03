package com.inspiredandroid.braincup.games

import com.inspiredandroid.braincup.app.CpuRoundOutcome
import com.inspiredandroid.braincup.app.GameUiState
import com.inspiredandroid.braincup.app.MiniChessCell
import com.inspiredandroid.braincup.app.MiniChessUiState
import com.inspiredandroid.braincup.chess.Move
import com.inspiredandroid.braincup.chess.PieceColor
import com.inspiredandroid.braincup.chess.Square
import com.inspiredandroid.braincup.games.minichess.ChessBoard
import com.inspiredandroid.braincup.games.minichess.MINI_CHESS_SIZE
import com.inspiredandroid.braincup.games.minichess.ScenarioGenerator
import kotlinx.collections.immutable.ImmutableMap
import kotlinx.collections.immutable.ImmutableSet
import kotlinx.collections.immutable.persistentMapOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet

class MiniChessGame(
    /** AI search depth. Driven by the user's selection on the instructions screen.
     *  1 = easy (no opponent-response prediction), 2 = medium, 3 = hard. */
    private val difficultyDepth: Int = DEFAULT_DEPTH,
) : Game() {
    override val adaptiveDifficulty: Boolean = false

    enum class Phase { PLAYER_TURN, AI_THINKING, ROUND_OVER }

    var board: ChessBoard = ScenarioGenerator.generate(difficultyDepth = difficultyDepth)
        private set
    var phase: Phase = Phase.PLAYER_TURN
        private set
    var outcome: CpuRoundOutcome? = null
        private set
    var lastMoveFrom: Square? = null
        private set
    var lastMoveTo: Square? = null
        private set

    private var halfMoveCount: Int = 0

    /** Snapshot of the board taken when this scenario was generated. Used by [resetScenario]
     *  so the player can retry the same starting position without rolling a fresh one. */
    private var initialBoard: ChessBoard = board

    // A won scenario replayed after Reset pays nothing, or a remembered line would farm XP.
    private var initialBoardAlreadyWon = false

    override fun generateRound() {
        board = ScenarioGenerator.generate(difficultyDepth = difficultyDepth)
        initialBoard = board
        initialBoardAlreadyWon = false
        phase = Phase.PLAYER_TURN
        outcome = null
        lastMoveFrom = null
        lastMoveTo = null
        halfMoveCount = 0
    }

    fun aiDepth(): Int = difficultyDepth

    /** Abandon the current scenario and generate a fresh one without changing [round].
     *  Used by the in-game New Game button. */
    fun restartScenario() {
        board = ScenarioGenerator.generate(difficultyDepth = difficultyDepth)
        initialBoard = board
        initialBoardAlreadyWon = false
        phase = Phase.PLAYER_TURN
        outcome = null
        lastMoveFrom = null
        lastMoveTo = null
        halfMoveCount = 0
    }

    /** Restore the current scenario to its initial position (same board, move 0).
     *  Used by the in-game Reset button. */
    fun resetScenario() {
        if (outcome == CpuRoundOutcome.PLAYER_WIN) initialBoardAlreadyWon = true
        board = initialBoard
        phase = Phase.PLAYER_TURN
        outcome = null
        lastMoveFrom = null
        lastMoveTo = null
        halfMoveCount = 0
    }

    /** Find a legal move matching the from/to squares (promotion handled by the engine). */
    fun findLegalMove(from: Square, to: Square): Move? = board.legalMoves().firstOrNull { it.from == from && it.to == to }

    /** Apply a player's move. Returns the new phase the game is in. Caller must verify the move
     *  was obtained via [findLegalMove] (defense in depth). */
    fun applyPlayerMove(move: Move): PlayerMoveResult {
        require(move in board.legalMoves()) { "applyPlayerMove called with illegal move $move" }
        board = board.apply(move)
        lastMoveFrom = move.from
        lastMoveTo = move.to
        halfMoveCount++

        // After player's move, evaluate position from AI (black) perspective.
        if (board.legalMoves().isEmpty()) {
            outcome = if (board.isInCheck(PieceColor.BLACK)) {
                CpuRoundOutcome.PLAYER_WIN
            } else {
                CpuRoundOutcome.DRAW
            }
            phase = Phase.ROUND_OVER
            return PlayerMoveResult.RoundOver
        }
        if (halfMoveCount >= MAX_HALF_MOVES) {
            outcome = CpuRoundOutcome.DRAW
            phase = Phase.ROUND_OVER
            return PlayerMoveResult.RoundOver
        }
        phase = Phase.AI_THINKING
        return PlayerMoveResult.AiToMove
    }

    /** Apply the AI's chosen move. */
    fun applyAiMove(move: Move) {
        require(move in board.legalMoves()) { "applyAiMove called with illegal move $move" }
        board = board.apply(move)
        lastMoveFrom = move.from
        lastMoveTo = move.to
        halfMoveCount++

        // After AI's move, evaluate position from player (white) perspective.
        if (board.legalMoves().isEmpty()) {
            outcome = if (board.isInCheck(PieceColor.WHITE)) {
                CpuRoundOutcome.PLAYER_LOSS
            } else {
                CpuRoundOutcome.DRAW
            }
            phase = Phase.ROUND_OVER
            return
        }
        if (halfMoveCount >= MAX_HALF_MOVES) {
            outcome = CpuRoundOutcome.DRAW
            phase = Phase.ROUND_OVER
            return
        }
        phase = Phase.PLAYER_TURN
    }

    fun markGiveUp() {
        outcome = CpuRoundOutcome.PLAYER_LOSS
        phase = Phase.ROUND_OVER
    }

    override fun isCorrect(input: String): Boolean = parseMove(input) != null

    override fun solution(): String = "" // not user-facing for chess

    override fun toUiState(): GameUiState {
        val snapshot = board.snapshot()
        val cells = snapshot.map { piece ->
            MiniChessCell(pieceType = piece?.type, isWhite = piece?.color == PieceColor.WHITE)
        }
        val legalByFrom: ImmutableMap<Int, ImmutableSet<Int>>
        val stalematingByFrom: ImmutableMap<Int, ImmutableSet<Int>>
        if (phase == Phase.PLAYER_TURN) {
            val legalMoves = board.legalMoves()
            legalByFrom = legalMoves
                .groupBy({ it.from.toIndex() }, { it.to.toIndex() })
                .mapValues { it.value.toImmutableSet() }
                .toImmutableMap()
            stalematingByFrom = legalMoves
                .filter { move ->
                    val after = board.apply(move)
                    after.legalMoves().isEmpty() && !after.isInCheck(PieceColor.BLACK)
                }
                .groupBy({ it.from.toIndex() }, { it.to.toIndex() })
                .mapValues { it.value.toImmutableSet() }
                .toImmutableMap()
        } else {
            legalByFrom = persistentMapOf()
            stalematingByFrom = persistentMapOf()
        }
        return MiniChessUiState(
            cells = cells.toImmutableList(),
            legalMovesByFrom = legalByFrom,
            stalematingMovesByFrom = stalematingByFrom,
            lastMoveFromIndex = lastMoveFrom?.toIndex(),
            lastMoveToIndex = lastMoveTo?.toIndex(),
            whiteInCheck = board.isInCheck(PieceColor.WHITE),
            blackInCheck = board.isInCheck(PieceColor.BLACK),
            isAiThinking = phase == Phase.AI_THINKING,
            outcome = outcome,
            halfMoveCount = halfMoveCount,
            halfMoveCap = MAX_HALF_MOVES,
            pointsForWin = winPoints(),
        )
    }

    fun parseMove(input: String): Move? {
        val parts = input.split(">")
        if (parts.size != 2) return null
        val from = parts[0].toIntOrNull() ?: return null
        val to = parts[1].toIntOrNull() ?: return null
        if (from !in 0 until MINI_CHESS_SIZE * MINI_CHESS_SIZE) return null
        if (to !in 0 until MINI_CHESS_SIZE * MINI_CHESS_SIZE) return null
        val fromSq = Square(from % MINI_CHESS_SIZE, from / MINI_CHESS_SIZE)
        val toSq = Square(to % MINI_CHESS_SIZE, to / MINI_CHESS_SIZE)
        return findLegalMove(fromSq, toSq)
    }

    sealed class PlayerMoveResult {
        data object AiToMove : PlayerMoveResult()
        data object RoundOver : PlayerMoveResult()
    }

    /** Score awarded for a checkmate win at the current difficulty. Drives both the
     *  highscore (bronze/silver/gold tier) and XP gained via UserStorage. */
    fun winPoints(): Int = if (initialBoardAlreadyWon) 0 else winPointsForDepth(difficultyDepth)

    companion object {
        /** Cap each scenario at 50 ply (25 full moves) to avoid endless games. */
        const val MAX_HALF_MOVES = 50

        /** Default AI depth when none has been chosen. Matches Difficulty.Medium. */
        const val DEFAULT_DEPTH = 3

        /** Maps AI depth (the persisted difficulty key) to win points. The thresholds
         *  here align with [com.inspiredandroid.braincup.games.GameType.MINI_CHESS]'s
         *  silver/gold scores so winning at Easy = bronze, Medium = silver, Hard = gold. */
        fun winPointsForDepth(depth: Int): Int = when (depth) {
            1 -> 5

            // Easy → bronze
            3 -> 10

            // Medium → silver
            5 -> 15

            // Hard → gold
            else -> 10
        }

        fun Square.toIndex(): Int = row * MINI_CHESS_SIZE + file
    }
}
