package com.inspiredandroid.braincup.games

import com.inspiredandroid.braincup.app.NurikabeUiState
import com.inspiredandroid.braincup.games.tools.NurikabeSolver
import com.inspiredandroid.braincup.games.tools.OrthogonalNeighborTable
import kotlinx.collections.immutable.toImmutableMap
import kotlinx.collections.immutable.toImmutableSet
import kotlin.random.Random

/**
 * Nurikabe: paint the "sea" (walls) around numbered "islands" so that
 *  - every numbered clue belongs to one island of exactly that many connected (orthogonal) cells,
 *  - each island contains exactly one clue,
 *  - islands never touch each other orthogonally (the sea separates them),
 *  - the sea is a single orthogonally-connected region, and
 *  - the sea contains no 2x2 block of cells.
 *
 * Level-based stateful puzzle modeled on [ShikakuGame] and [LightsOutGame]: one puzzle per attempt,
 * no timer, score = highest level reached. The player paints/erases sea cells; [toggleWall] flips a
 * single cell, [setWalls] paints a stroke. The board is solved when the painted cells satisfy every
 * rule above. Solve detection accepts ANY valid sea, which is the correct Nurikabe semantics.
 *
 * Every generated board has exactly one solution, so it can be worked out by logic rather than by
 * guessing which of several answers was meant; see [withUniqueClues].
 */
class NurikabeGame(
    level: Int = 1,
    private val random: Random = Random.Default,
) : LevelGame(level) {

    var rows: Int = 5
        internal set

    var cols: Int = 5
        internal set

    /** cellIndex (row*cols+col) -> island size. Each clue cell is white and anchors one island. */
    internal val clues: MutableMap<Int, Int> = mutableMapOf()

    /** Player-painted sea (wall) cells, by cellIndex. Clue cells are never paintable. */
    internal val walls: MutableSet<Int> = mutableSetOf()

    /** The generator's own sea, kept for tests/regression; not used during play. */
    internal var generatedSea: Set<Int> = emptySet()
        private set

    /** The generator's own islands (each a set of cellIndexes), kept for tests; not used in play. */
    internal var generatedIslands: List<Set<Int>> = emptyList()
        private set

    private data class Difficulty(
        val rows: Int,
        val cols: Int,
        /** Preferred number of islands; boards outside the range are kept only as a fallback. */
        val islandCount: IntRange,
        /** Boards with a larger island are rejected, keeping puzzles clean and the solver bounded. */
        val maxIslandSize: Int,
        /** Target proportion of cells painted as sea before growth stops. */
        val seaFraction: Double,
    )

    private fun difficultyFor(level: Int): Difficulty = when {
        level <= 3 -> Difficulty(rows = 5, cols = 5, islandCount = 3..6, maxIslandSize = 5, seaFraction = 0.5)
        level <= 6 -> Difficulty(rows = 6, cols = 6, islandCount = 4..9, maxIslandSize = 6, seaFraction = 0.5)
        level <= 9 -> Difficulty(rows = 7, cols = 7, islandCount = 5..11, maxIslandSize = 6, seaFraction = 0.5)
        else -> Difficulty(rows = 7, cols = 7, islandCount = 4..10, maxIslandSize = 7, seaFraction = 0.46)
    }

    private data class Solution(
        val islands: List<Set<Int>>,
        val sea: Set<Int>,
        val clues: Map<Int, Int>,
    )

    override fun generateRound() {
        val difficulty = difficultyFor(level)
        rows = difficulty.rows
        cols = difficulty.cols
        walls.clear()

        // Prefer a board with the desired number of islands and not too many 1s, which are solved the
        // moment they are read. A unique board that misses either still beats an ambiguous one.
        val solver = NurikabeSolver(rows, cols)
        var spare: Solution? = null
        var chosen: Solution? = null
        var attempts = 0
        while (chosen == null && attempts < MAX_GENERATION_ATTEMPTS) {
            attempts++
            val candidate = buildSolution(difficulty) ?: continue
            val preferred = candidate.islands.size in difficulty.islandCount &&
                candidate.islands.count { it.size == 1 } * 2 <= candidate.islands.size
            if (!preferred && spare != null) continue
            val unique = withUniqueClues(candidate, solver) ?: continue
            if (preferred) chosen = unique else spare = unique
        }

        val solution = chosen ?: spare ?: degenerateFallback()
        applySolution(solution)
        generatedSea = solution.sea
        generatedIslands = solution.islands
    }

    /**
     * Places the clues of [solution] so that it is the only solution, or returns null when no such
     * placement turned up.
     *
     * Which cell of an island carries its number decides most of the ambiguity, so a board with a
     * second solution is not thrown away: the clues move until they contradict every rival found so
     * far, and only then is the solver asked again. Most rivals share their weakness, so a handful
     * of rounds settles a board either way.
     */
    private fun withUniqueClues(solution: Solution, solver: NurikabeSolver): Solution? {
        val target = solution.islands.fold(0L) { cells, island -> island.fold(cells) { acc, cell -> acc or (1L shl cell) } }
        val rivals = ArrayList<List<Set<Int>>>()
        var clueMap = solution.clues
        repeat(MAX_RIVALS) {
            val solutions = solver.solve(clueMap, limit = 2, budget = SOLUTION_BUDGET) ?: return null
            val rival = solutions.firstOrNull { it != target } ?: return solution.copy(clues = clueMap)
            rivals.add(whiteComponents(BooleanArray(rows * cols) { rival and (1L shl it) == 0L }))
            clueMap = cluesAgainst(solution.islands, rivals) ?: return null
        }
        return null
    }

    /** A random clue placement on [islands] under which none of [rivals] is a solution. */
    private fun cluesAgainst(islands: List<Set<Int>>, rivals: List<List<Set<Int>>>): Map<Int, Int>? {
        repeat(CLUE_PLACEMENT_TRIES) {
            val placement = islands.associate { it.random(random) to it.size }
            val accepted = rivals.any { rival ->
                rival.size == placement.size &&
                    rival.all { island -> island.singleOrNull { it in placement }?.let { placement[it] } == island.size }
            }
            if (!accepted) return placement
        }
        return null
    }

    private fun applySolution(solution: Solution) {
        clues.clear()
        clues.putAll(solution.clues)
    }

    /**
     * Grows the sea (wall) outward from a random seed, adding one frontier cell at a time and only
     * when doing so would not complete a 2x2 sea block, until it reaches the target sea fraction and
     * has cut every island down to size, or can grow no further. Because the sea starts from one cell and only ever absorbs cells adjacent
     * to it, the result is automatically connected and pool-free; the white cells left behind form
     * the islands, which are pairwise non-adjacent precisely because the sea separates them. This is
     * far more reliable than growing islands first and hoping the leftover sea happens to be legal.
     *
     * Returns null only for a board with fewer than two islands or one island larger than
     * [Difficulty.maxIslandSize] (kept small so puzzles stay clean and the solver stays bounded), in which case the caller resamples.
     */
    private fun buildSolution(difficulty: Difficulty): Solution? {
        val total = rows * cols
        val isSea = BooleanArray(total)
        val inFrontier = BooleanArray(total)
        // A cell that would complete a 2x2 pool can never become addable, since the sea only grows.
        val blocked = BooleanArray(total)
        val frontier = ArrayList<Int>()

        fun pushFrontier(cell: Int) {
            if (!isSea[cell] && !inFrontier[cell] && !blocked[cell]) {
                inFrontier[cell] = true
                frontier.add(cell)
            }
        }

        val seed = random.nextInt(total)
        isSea[seed] = true
        var seaCount = 1
        for (n in neighbors(seed)) pushFrontier(n)

        val targetSea = (total * difficulty.seaFraction).toInt().coerceIn(1, total - 1)
        var islands = emptyList<Set<Int>>()
        while (frontier.isNotEmpty()) {
            if (seaCount >= targetSea) {
                islands = whiteComponents(isSea)
                if (islands.none { it.size > difficulty.maxIslandSize }) break
            }
            val pick = random.nextInt(frontier.size)
            val cell = frontier[pick]
            frontier[pick] = frontier[frontier.size - 1]
            frontier.removeAt(frontier.size - 1)
            inFrontier[cell] = false
            if (wouldCompletePool(cell, isSea)) {
                blocked[cell] = true
                continue
            }
            isSea[cell] = true
            seaCount++
            for (n in neighbors(cell)) pushFrontier(n)
        }

        val sea = (0 until total).filter { isSea[it] }.toSet()
        if (frontier.isEmpty()) islands = whiteComponents(isSea)
        if (islands.size < 2) return null
        if (islands.any { it.size > difficulty.maxIslandSize }) return null

        val clueMap = HashMap<Int, Int>(islands.size)
        for (island in islands) clueMap[island.random(random)] = island.size
        return Solution(islands, sea, clueMap)
    }

    /** True when painting [cell] as sea would complete a 2x2 all-sea block in any of its corners. */
    private fun wouldCompletePool(cell: Int, isSea: BooleanArray): Boolean {
        val r = cell / cols
        val c = cell % cols
        for (topRow in (r - 1)..r) {
            for (leftCol in (c - 1)..c) {
                if (topRow < 0 || leftCol < 0 || topRow + 1 >= rows || leftCol + 1 >= cols) continue
                val topLeft = topRow * cols + leftCol
                val others = intArrayOf(topLeft, topLeft + 1, topLeft + cols, topLeft + cols + 1)
                if (others.all { it == cell || isSea[it] }) return true
            }
        }
        return false
    }

    /**
     * Connected components of the cells in [candidates] that satisfy [inRegion].
     *
     * The board is walked three different ways (the painted sea, the solved check, the
     * connectivity check) and they only differ in which cells count as inside, so they share one
     * fill rather than three copies of the same stack loop. [whiteComponents] says why the
     * generator keeps its own.
     */
    private fun componentsOf(candidates: Iterable<Int>, inRegion: (Int) -> Boolean): List<Set<Int>> {
        // Every cell index is in 0 until rows * cols, so the visited set is a flat array rather
        // than a HashSet: the generator runs this per attempt and the boxing showed up in
        // NurikabeMeasureTest.
        val visited = BooleanArray(rows * cols)
        val components = ArrayList<Set<Int>>()
        for (start in candidates) {
            if (!inRegion(start) || visited[start]) continue
            visited[start] = true
            val component = HashSet<Int>()
            val stack = ArrayDeque<Int>()
            stack.addLast(start)
            component.add(start)
            while (stack.isNotEmpty()) {
                val cell = stack.removeLast()
                for (n in neighbors(cell)) {
                    if (inRegion(n) && !visited[n]) {
                        visited[n] = true
                        component.add(n)
                        stack.addLast(n)
                    }
                }
            }
            components.add(component)
        }
        return components
    }

    /**
     * Connected components of the non-sea (white) cells; each becomes one island.
     *
     * Deliberately not [componentsOf]: this is the one fill the generator runs, once per rejected
     * board, and paying a lambda call per neighbour there costs about 10% of generation time on the
     * larger levels (measured with NurikabeMeasureTest). The other three walks are cold enough to
     * share.
     */
    private fun whiteComponents(isSea: BooleanArray): List<Set<Int>> {
        val total = rows * cols
        val visited = BooleanArray(total)
        val components = ArrayList<Set<Int>>()
        for (start in 0 until total) {
            if (isSea[start] || visited[start]) continue
            val component = HashSet<Int>()
            val stack = ArrayDeque<Int>()
            stack.addLast(start)
            visited[start] = true
            while (stack.isNotEmpty()) {
                val cell = stack.removeLast()
                component.add(cell)
                for (n in neighbors(cell)) {
                    if (!isSea[n] && !visited[n]) {
                        visited[n] = true
                        stack.addLast(n)
                    }
                }
            }
            components.add(component)
        }
        return components
    }

    /**
     * Guaranteed-valid board used only if sampling never yields a uniquely solvable board. Every
     * cell on the even/even lattice is its own size-1 island; the rest is sea. Every 2x2 block holds
     * exactly one lattice cell, so the sea never forms a pool and stays connected, and no two islands
     * touch. Trivial, but still a unique solution.
     */
    private fun degenerateFallback(): Solution {
        val islands = ArrayList<Set<Int>>()
        val sea = HashSet<Int>()
        for (cell in 0 until rows * cols) {
            val r = cell / cols
            val c = cell % cols
            if (r % 2 == 0 && c % 2 == 0) islands.add(setOf(cell)) else sea.add(cell)
        }
        val clues = islands.associate { it.first() to it.size }
        return Solution(islands, sea, clues)
    }

    /**
     * Toggles the sea cell at [index]. Clue cells and out-of-range indices are ignored. Returns
     * whether the board is now solved.
     */
    fun toggleWall(index: Int): Boolean {
        if (index in 0 until rows * cols && index !in clues) {
            if (!walls.add(index)) walls.remove(index)
        }
        return isSolved()
    }

    /**
     * Paints (or erases) sea over a set of cells in one stroke. Clue cells and out-of-range indices
     * are skipped. Returns whether the board is now solved.
     */
    fun setWalls(indices: List<Int>, wall: Boolean): Boolean {
        for (index in indices) {
            if (index !in 0 until rows * cols || index in clues) continue
            if (wall) walls.add(index) else walls.remove(index)
        }
        return isSolved()
    }

    override fun isSolved(): Boolean {
        val total = rows * cols
        if (clues.keys.any { it in walls }) return false

        // Every white (non-sea) component must hold exactly one clue equal to its cell count.
        for (component in componentsOf(0 until total) { it !in walls }) {
            val componentClues = component.mapNotNull { clues[it] }
            if (componentClues.size != 1 || componentClues.first() != component.size) return false
        }

        if (!isConnected(walls)) return false
        if (hasSeaPool(walls)) return false
        return true
    }

    /** True when [cells] form a single orthogonally-connected region (empty counts as connected). */
    private fun isConnected(cells: Set<Int>): Boolean = componentsOf(cells) { it in cells }.size <= 1

    /** True when [sea] fully covers any 2x2 block, which Nurikabe forbids. */
    private fun hasSeaPool(sea: Set<Int>): Boolean {
        for (r in 0 until rows - 1) {
            for (c in 0 until cols - 1) {
                val topLeft = r * cols + c
                if (topLeft in sea &&
                    topLeft + 1 in sea &&
                    topLeft + cols in sea &&
                    topLeft + cols + 1 in sea
                ) {
                    return true
                }
            }
        }
        return false
    }

    private val neighborTable = OrthogonalNeighborTable()

    private fun neighbors(index: Int): IntArray = neighborTable[index, rows, cols]

    /**
     * Counts how many ways the current clues can be solved, stopping at [limit]. A board too open to
     * search reports [limit], so it never passes for unique.
     */
    internal fun solutionCount(limit: Int): Int = NurikabeSolver(rows, cols).solve(clues, limit, SOLUTION_BUDGET)?.size ?: limit

    override fun toUiState(): NurikabeUiState {
        val satisfied = HashSet<Int>()
        val invalid = HashSet<Int>()
        // Tracks whether every white region is already a correct single-clue island, i.e. the board
        // would be solved but for the sea possibly being disconnected.
        var allIslandsSatisfied = true
        val visited = BooleanArray(rows * cols)
        for (start in 0 until rows * cols) {
            if (start in walls || visited[start]) continue
            val region = ArrayList<Int>()
            var clueCount = 0
            var clueValue = -1
            val stack = ArrayDeque<Int>()
            stack.addLast(start)
            visited[start] = true
            while (stack.isNotEmpty()) {
                val cell = stack.removeLast()
                region.add(cell)
                clues[cell]?.let {
                    clueCount++
                    clueValue = it
                }
                for (n in neighbors(cell)) {
                    if (n !in walls && !visited[n]) {
                        visited[n] = true
                        stack.addLast(n)
                    }
                }
            }
            // Only single-clue regions get a verdict; multi-clue regions are still in progress.
            val regionSatisfied = clueCount == 1 && region.size == clueValue
            if (regionSatisfied) {
                satisfied.addAll(region)
            } else if (clueCount == 1 && region.size > clueValue) {
                invalid.addAll(region)
            }
            if (!regionSatisfied) allIslandsSatisfied = false
        }

        val pool = HashSet<Int>()
        for (r in 0 until rows - 1) {
            for (c in 0 until cols - 1) {
                val topLeft = r * cols + c
                if (topLeft in walls &&
                    topLeft + 1 in walls &&
                    topLeft + cols in walls &&
                    topLeft + cols + 1 in walls
                ) {
                    pool.add(topLeft)
                    pool.add(topLeft + 1)
                    pool.add(topLeft + cols)
                    pool.add(topLeft + cols + 1)
                }
            }
        }

        // When every island is already correct and there is no pool, the only thing standing between
        // the player and a win is the sea being a single region. If it is in pieces, flag every cell
        // outside the largest piece so the player can see what still needs to be joined.
        val disconnectedSea = HashSet<Int>()
        if (allIslandsSatisfied && pool.isEmpty() && walls.isNotEmpty()) {
            val components = wallComponents()
            if (components.size > 1) {
                val largest = components.maxByOrNull { it.size }
                for (component in components) {
                    if (component !== largest) disconnectedSea.addAll(component)
                }
            }
        }

        return NurikabeUiState(
            rows = rows,
            cols = cols,
            clueByCellIndex = clues.toImmutableMap(),
            seaCells = walls.toImmutableSet(),
            satisfiedCells = satisfied.toImmutableSet(),
            invalidCells = invalid.toImmutableSet(),
            forbiddenPoolCells = pool.toImmutableSet(),
            disconnectedSeaCells = disconnectedSea.toImmutableSet(),
            level = level,
        )
    }

    /** Connected components of the painted sea ([walls]); used to flag a disconnected sea. */
    private fun wallComponents(): List<Set<Int>> = componentsOf(walls) { it in walls }

    companion object {
        /** Upper bound on boards sampled while searching for a uniquely solvable puzzle. */
        private const val MAX_GENERATION_ATTEMPTS = 2_000

        /** How many rival solutions to rule out on one board before trying another. */
        private const val MAX_RIVALS = 12

        /** Random clue placements to test against the known rivals before giving a board up. */
        private const val CLUE_PLACEMENT_TRIES = 60

        /** Candidate islands the solver may examine per check, so generation can never stall. */
        private const val SOLUTION_BUDGET = 100_000
    }
}
