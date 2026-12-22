package com.inspiredandroid.braincup.games.tools

/**
 * Finds the solutions of a Nurikabe board of at most 64 cells.
 *
 * A set of cells is one [Long], so testing whether two islands collide, or whether a 2x2 block can
 * still be broken up, is a single instruction. Every clue is given one of the islands it could own;
 * the clue with the fewest islands left goes first, and a branch is dropped as soon as the sea can no
 * longer be pool-free or connected.
 */
internal class NurikabeSolver(private val rows: Int, private val cols: Int) {

    private val total = rows * cols
    private val full: Long = if (total == Long.SIZE_BITS) -1L else (1L shl total) - 1
    private val notFirstCol: Long
    private val notLastCol: Long
    private val blocks: LongArray

    init {
        require(total <= Long.SIZE_BITS) { "Board of $rows x $cols does not fit a Long" }
        var firstCol = 0L
        for (row in 0 until rows) firstCol = firstCol or (1L shl (row * cols))
        notFirstCol = full and firstCol.inv()
        notLastCol = full and (firstCol shl (cols - 1)).inv()
        val block = 1L or (1L shl 1) or (1L shl cols) or (1L shl (cols + 1))
        blocks = LongArray((rows - 1) * (cols - 1)) { i ->
            block shl (i / (cols - 1) * cols + i % (cols - 1))
        }
    }

    private var budget = 0
    private var limit = 0
    private val found = ArrayList<Long>()

    /**
     * Up to [limit] solutions, each as the set of its island cells. Null when the search used up
     * [budget] candidate islands first, in which case nothing is known about the count.
     */
    fun solve(clues: Map<Int, Int>, limit: Int, budget: Int): List<Long>? {
        this.budget = budget
        this.limit = limit
        found.clear()
        val candidates = ArrayList<LongArray>(clues.size)
        for ((cell, size) in clues) {
            candidates.add(islandsOf(cell, size, clues.keys) ?: return null)
        }
        return if (search(candidates, 0L)) found.toList() else null
    }

    /** The cells of [cells] and everything orthogonally next to them. */
    private fun grow(cells: Long): Long = cells or
        ((cells and notLastCol) shl 1) or
        ((cells and notFirstCol) ushr 1) or
        ((cells shl cols) and full) or
        (cells ushr cols)

    /** Every island of [size] cells through [clue] that keeps clear of the other clues. */
    private fun islandsOf(clue: Int, size: Int, clueCells: Set<Int>): LongArray? {
        var others = 0L
        for (cell in clueCells) if (cell != clue) others = others or (1L shl cell)
        val start = 1L shl clue
        val islands = ArrayList<Long>()

        // Branching on "take this cell" or "never take it" reaches each island exactly once.
        fun extend(island: Long, excluded: Long, remaining: Int): Boolean {
            if (remaining == 0) {
                islands.add(island)
                return budget-- > 0
            }
            val frontier = grow(island) and island.inv() and excluded.inv()
            if (frontier == 0L) return true
            val cell = frontier and -frontier
            return extend(island or cell, excluded, remaining - 1) &&
                extend(island, excluded or cell, remaining)
        }

        val forbidden = grow(others)
        if (forbidden and start != 0L) return LongArray(0)
        return if (extend(start, forbidden, size - 1)) islands.toLongArray() else null
    }

    /** Returns false once the budget is gone. */
    private fun search(candidates: List<LongArray>, islands: Long): Boolean {
        var reachable = islands
        var next = -1
        for (i in candidates.indices) {
            val options = candidates[i]
            if (options.isEmpty()) return true
            for (island in options) reachable = reachable or island
            if (next < 0 || options.size < candidates[next].size) next = i
        }
        if (blocks.any { it and reachable == 0L }) return true
        if (!seaCanConnect(certainSea = full and reachable.inv(), open = full and islands.inv())) return true
        if (next < 0) {
            found.add(islands)
            return true
        }

        for (island in candidates[next]) {
            val blocked = grow(island)
            val rest = ArrayList<LongArray>(candidates.size - 1)
            for (i in candidates.indices) {
                if (i == next) continue
                budget -= candidates[i].size
                rest.add(candidates[i].filter { it and blocked == 0L }.toLongArray())
            }
            if (budget <= 0) return false
            if (!search(rest, islands or island)) return false
            if (found.size >= limit) return true
        }
        return true
    }

    /** Whether the cells that must be sea can all still be joined through cells that are not island. */
    private fun seaCanConnect(certainSea: Long, open: Long): Boolean {
        if (certainSea == 0L) return true
        var region = certainSea and -certainSea
        while (true) {
            val grown = grow(region) and open
            if (grown == region) break
            region = grown
        }
        return certainSea and region.inv() == 0L
    }
}
