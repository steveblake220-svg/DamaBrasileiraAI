package dama

import kotlin.math.abs

class Ai(private val limitMs: Long = 5000) {

    private companion object {
        const val INF = 1_000_000
        const val WIN = 100_000
        const val TT_SIZE = 524288
        const val TT_MASK = 524287L

        val ttKey = LongArray(TT_SIZE)
        val ttDepth = IntArray(TT_SIZE)
        val ttScore = IntArray(TT_SIZE)
        val ttFlag = ByteArray(TT_SIZE)
        val zob = Array(64) { LongArray(5) }
        var ladoChave = 0L

        init {
            val rnd = java.util.Random(20240229L)
            for (i in 0 until 64) {
                for (j in 0 until 5) {
                    zob[i][j] = rnd.nextLong()
                }
            }
            ladoChave = rnd.nextLong()
        }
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

    private fun hash(b: Board, side: Int): Long {
        var h = if (side < 0) ladoChave else 0L
        for (sq in 0 until 64) {
            val p = b.cells[sq]
            if (p != 0) h = h xor zob[sq][p + 2]
        }
        return h
    }

    private fun search(b: Board, side: Int, depth: Int, alphaIn: Int, betaIn: Int): Int {
        nodes++
        if ((nodes and 1023L) == 0L && System.currentTimeMillis() > deadline) timeUp = true
        if (timeUp) return 0

        val moves = b.legalMoves(side)
        if (moves.isEmpty()) return -WIN
        if (depth <= 0 && moves[0].captured.isEmpty()) return evaluate(b, side)

        var alpha = alphaIn
        var beta = betaIn
        val h = hash(b, side)
        val idx = (h and TT_MASK).toInt()
        if (depth > 0 && ttKey[idx] == h && ttDepth[idx] >= depth) {
            val sc = ttScore[idx]
            val flag = ttFlag[idx].toInt()
            if (flag == 0) return sc
            if (flag == 1 && sc > alpha) alpha = sc
            if (flag == 2 && sc < beta) beta = sc
            if (alpha >= beta) return sc
        }

        val alphaOriginal = alpha
        var best = -INF
        for (m in moves) {
            val s = -search(b.apply(m), -side, depth - 1, -beta, -alpha)
            if (timeUp) return 0
            if (s > best) best = s
            if (s > alpha) alpha = s
            if (alpha >= beta) break
        }

        if (depth > 0) {
            ttKey[idx] = h
            ttDepth[idx] = depth
            ttScore[idx] = best
            val flagNova = if (best <= alphaOriginal) 2 else if (best >= beta) 1 else 0
            ttFlag[idx] = flagNova.toByte()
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
                val diagonal = if (row + col == 7) 12 else 0
                320 + centro * 6 + diagonal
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
