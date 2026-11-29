package dama 
import kotlin.math.abs

data class Move(val path: List<Int>, val captured: List<Int>) {
    val from: Int get() = path.first()
    val to: Int get() = path.last()
}

class Board(val cells: IntArray = IntArray(64)) {

    companion object {
        const val WHITE = 1
        const val BLACK = -1

        private val DIRS = arrayOf(
            intArrayOf(-1, -1), intArrayOf(-1, 1),
            intArrayOf(1, -1), intArrayOf(1, 1)
        )

        private fun inside(r: Int, c: Int) = r in 0..7 && c in 0..7

        fun initial(): Board {
            val b = Board()
            for (r in 0..7) for (c in 0..7) {
                if ((r + c) % 2 == 1) {
                    if (r <= 2) b.cells[r * 8 + c] = BLACK
                    if (r >= 5) b.cells[r * 8 + c] = WHITE
                }
            }
            return b
        }
    }

    fun copy() = Board(cells.copyOf())

    fun legalMoves(side: Int): List<Move> {
        val captures = mutableListOf<Move>()
        for (sq in 0 until 64) {
            if (cells[sq] * side > 0) {
                val work = copy()
                val piece = work.cells[sq]
                work.cells[sq] = 0
                work.findCaptures(sq, piece, side, mutableListOf(sq), mutableListOf(), captures)
            }
        }
        if (captures.isNotEmpty()) {
            val max = captures.maxOf { it.captured.size }
            return captures.filter { it.captured.size == max }
        }

        val moves = mutableListOf<Move>()
        for (sq in 0 until 64) {
            val p = cells[sq]
            if (p * side <= 0) continue
            val r0 = sq / 8
            val c0 = sq % 8
            if (abs(p) == 2) {
                for (d in DIRS) {
                    var r = r0 + d[0]
                    var c = c0 + d[1]
                    while (inside(r, c) && cells[r * 8 + c] == 0) {
                        moves.add(Move(listOf(sq, r * 8 + c), emptyList()))
                        r += d[0]
                        c += d[1]
                    }
                }
            } else {
                val dr = -side
                for (dc in intArrayOf(-1, 1)) {
                    val r = r0 + dr
                    val c = c0 + dc
                    if (inside(r, c) && cells[r * 8 + c] == 0) {
                        moves.add(Move(listOf(sq, r * 8 + c), emptyList()))
                    }
                }
            }
        }
        return moves
    }

    private fun findCaptures(
        pos: Int, piece: Int, side: Int,
        path: MutableList<Int>, taken: MutableList<Int>, out: MutableList<Move>
    ) {
        var found = false
        val isKing = abs(piece) == 2
        for (d in DIRS) {
            var r = pos / 8 + d[0]
            var c = pos % 8 + d[1]
            if (isKing) {
                while (inside(r, c) && cells[r * 8 + c] == 0) {
                    r += d[0]
                    c += d[1]
                }
            }
            if (!inside(r, c)) continue
            val enemy = r * 8 + c
            if (cells[enemy] * side >= 0 || enemy in taken) continue

            var lr = r + d[0]
            var lc = c + d[1]
            while (inside(lr, lc) && cells[lr * 8 + lc] == 0) {
                found = true
                val land = lr * 8 + lc
                taken.add(enemy)
                path.add(land)
                findCaptures(land, piece, side, path, taken, out)
                taken.removeAt(taken.size - 1)
                path.removeAt(path.size - 1)
                if (!isKing) break
                lr += d[0]
                lc += d[1]
            }
        }
        if (!found && taken.isNotEmpty()) {
            out.add(Move(path.toList(), taken.toList()))
        }
    }

    fun apply(m: Move): Board {
        val b = copy()
        val piece = b.cells[m.from]
        b.cells[m.from] = 0
        for (x in m.captured) b.cells[x] = 0
        val row = m.to / 8
        val promoted = abs(piece) == 1 && ((piece > 0 && row == 0) || (piece < 0 && row == 7))
        b.cells[m.to] = if (promoted) piece * 2 else piece
        return b
    }
}
