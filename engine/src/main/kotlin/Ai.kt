package dama

import kotlin.math.abs

class Ai(private val limitMs: Long = 5000) {

    private companion object {
        const val INF = 1_000_000
        const val WIN = 100_000
    }

    private var deadline = 0L
    private var timeUp = false
    private var nodes = 0L

    fun bestMove(board: Board, side: Int, aoMelhorar: ((Move, Int) -> Unit)? = null): Move? {
        val moves = board.legalMoves(side).toMutableList()
        if (moves.isEmpty()) return null
        if (moves.size == 1) return moves[0]

        deadline = System.currentTimeMillis() + limitMs
        timeUp = false
        nodes = 0L

        var best = moves[0]
        var depth = 1
        while (depth <= 40) {
            var bestScore = -INF
            var bestThisDepth: Move? = null
            var alpha = -INF
            for (m in moves) {
                val score = -search(board.apply(m), -side, depth - 1, -INF, -alpha)
                if (timeUp) break
                if (score > bestScore) {
                    bestScore = score
                    bestThisDepth = m
                }
                if (score > alpha) alpha = score
            }
            if (timeUp) break
            if (bestThisDepth != null) {
                best = bestThisDepth
                moves.remove(best)
                moves.add(0, best)
                aoMelhorar?.invoke(best, depth)
            }
            if (bestScore >= WIN) break
            depth++
        }
        return best
    }

    private fun search(b: Board, side: Int, depth: Int, alphaIn: Int, beta: Int): Int {
        nodes++
        if ((nodes and 1023L) == 0L && System.currentTimeMillis() > deadline) timeUp = true
        if (timeUp) return 0

        val moves = b.legalMoves(side)
        if (moves.isEmpty()) return -WIN
        if (depth <= 0 && moves[0].captured.isEmpty()) return evaluate(b, side)

        var alpha = alphaIn
        var best = -INF
        for (m in moves) {
            val s = -search(b.apply(m), -side, depth - 1, -beta, -alpha)
            if (timeUp) return 0
            if (s > best) best = s
            if (s > alpha) alpha = s
            if (alpha >= beta) break
        }
        return best
    }

    private fun evaluate(b: Board, side: Int): Int {
        var score = 0
        for (sq in 0 until 64) {
            val p = b.cells[sq]
            if (p == 0) continue
            val row = sq / 8
            val col = sq % 8
            val centro = if (col in 2..5 && row in 2..5) 1 else 0
            val value = if (abs(p) == 2) {
                320 + centro * 6
            } else {
                val advance = if (p > 0) 7 - row else row
                val guarda = if ((p > 0 && row == 7) || (p < 0 && row == 0)) 10 else 0
                100 + advance * 4 + centro * 3 + guarda
            }
            score += if (p > 0) value else -value
        }
        return score * side
    }
}
