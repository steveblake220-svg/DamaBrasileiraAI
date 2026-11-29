package dama

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object BoardReader {

    private fun cor(screen: Screen, x: Double, y: Double): IntArray {
        val xi = x.toInt().coerceIn(0, screen.width - 1)
        val yi = y.toInt().coerceIn(0, screen.height - 1)
        val p = screen.pixels[yi * screen.width + xi]
        return intArrayOf((p shr 16) and 0xFF, (p shr 8) and 0xFF, p and 0xFF)
    }

    private fun media(screen: Screen, pontos: List<DoubleArray>): IntArray {
        var sr = 0
        var sg = 0
        var sb = 0
        for (p in pontos) {
            val k = cor(screen, p[0], p[1])
            sr += k[0]
            sg += k[1]
            sb += k[2]
        }
        val n = pontos.size
        return intArrayOf(sr / n, sg / n, sb / n)
    }

    private fun dist(a: IntArray, b: IntArray): Double {
        val dr = (a[0] - b[0]).toDouble()
        val dg = (a[1] - b[1]).toDouble()
        val db = (a[2] - b[2]).toDouble()
        return sqrt(dr * dr + dg * dg + db * db)
    }

    fun read(screen: Screen, left: Int, top: Int, size: Int): Board {
        val board = Board()
        val cell = size / 8.0
        val casas = ArrayList<Int>()
        val cores = ArrayList<IntArray>()

        for (r in 0..7) {
            for (c in 0..7) {
                if ((r + c) % 2 != 1) continue
                val cx = left + (c + 0.5) * cell
                val cy = top + (r + 0.5) * cell

                val anel = ArrayList<DoubleArray>()
                for (i in 0 until 8) {
                    val ang = i * PI / 4
                    anel.add(doubleArrayOf(cx + cos(ang) * 0.28 * cell, cy + sin(ang) * 0.28 * cell))
                }
                val cantos = listOf(
                    doubleArrayOf(cx - 0.40 * cell, cy - 0.40 * cell),
                    doubleArrayOf(cx + 0.40 * cell, cy - 0.40 * cell),
                    doubleArrayOf(cx - 0.40 * cell, cy + 0.40 * cell),
                    doubleArrayOf(cx + 0.40 * cell, cy + 0.40 * cell)
                )
                val peca = media(screen, anel)
                val fundo = media(screen, cantos)
                if (dist(peca, fundo) > 45) {
                    casas.add(r * 8 + c)
                    cores.add(peca)
                }
            }
        }
        if (cores.isEmpty()) return board

        val primeira = cores[0]
        val extremo1 = cores.maxByOrNull { dist(it, primeira) }!!
        val extremo2 = cores.maxByOrNull { dist(it, extremo1) }!!
        var ca = extremo1.copyOf()
        var cb = extremo2.copyOf()
        val grupo = IntArray(cores.size)

        for (volta in 0 until 6) {
            val sa = IntArray(4)
            val sb = IntArray(4)
            for (i in cores.indices) {
                val g = if (dist(cores[i], ca) <= dist(cores[i], cb)) 0 else 1
                grupo[i] = g
                val s = if (g == 0) sa else sb
                s[0] += cores[i][0]
                s[1] += cores[i][1]
                s[2] += cores[i][2]
                s[3]++
            }
            if (sa[3] > 0) ca = intArrayOf(sa[0] / sa[3], sa[1] / sa[3], sa[2] / sa[3])
            if (sb[3] > 0) cb = intArrayOf(sb[0] / sb[3], sb[1] / sb[3], sb[2] / sb[3])
        }

        val doisGrupos = dist(ca, cb) > 60
        val somaLinha = DoubleArray(2)
        val qtd = IntArray(2)
        for (i in casas.indices) {
            val g = if (doisGrupos) grupo[i] else 0
            somaLinha[g] += (casas[i] / 8).toDouble()
            qtd[g]++
        }
        val mediaLinha = DoubleArray(2) { if (qtd[it] > 0) somaLinha[it] / qtd[it] else 0.0 }

        val grupoBranco = if (doisGrupos) {
            if (mediaLinha[0] >= mediaLinha[1]) 0 else 1
        } else {
            if (mediaLinha[0] >= 3.5) 0 else -1
        }

        for (i in casas.indices) {
            val g = if (doisGrupos) grupo[i] else 0
            board.cells[casas[i]] = if (g == grupoBranco) Board.WHITE else Board.BLACK
        }
        return board
    }
}
