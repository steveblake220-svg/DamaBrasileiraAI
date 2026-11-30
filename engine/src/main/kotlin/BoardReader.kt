package dama

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

class Leitura(val celulas: IntArray, val corMinha: IntArray?, val corOutra: IntArray?)

object GameTracker {

    private fun sinal(v: Int): Int = if (v > 0) 1 else if (v < 0) -1 else 0

    private fun igual(modelo: Board, obs: IntArray): Boolean {
        for (i in 0 until 64) {
            if (sinal(modelo.cells[i]) != obs[i]) return false
        }
        return true
    }

    private fun inicial(obs: IntArray): Board {
        val b = Board()
        for (i in 0 until 64) {
            val s = obs[i]
            if (s == 0) continue
            val r = i / 8
            val rei = (s > 0 && r == 0) || (s < 0 && r == 7)
            b.cells[i] = if (rei) s * 2 else s
        }
        return b
    }

    fun atualizar(modelo: Board?, obs: IntArray): Board {
        if (modelo == null) return inicial(obs)
        if (igual(modelo, obs)) return modelo

        for (lado in intArrayOf(Board.WHITE, Board.BLACK)) {
            for (m in modelo.legalMoves(lado)) {
                val r = modelo.apply(m)
                if (igual(r, obs)) return r
            }
        }

        for (lado in intArrayOf(Board.WHITE, Board.BLACK)) {
            for (m in modelo.legalMoves(lado)) {
                val r1 = modelo.apply(m)
                for (m2 in r1.legalMoves(-lado)) {
                    val r2 = r1.apply(m2)
                    if (igual(r2, obs)) return r2
                }
            }
        }

        val b = Board()
        for (i in 0 until 64) {
            val s = obs[i]
            if (s == 0) continue
            val r = i / 8
            val antes = modelo.cells[i]
            val eraRei = antes * s > 0 && abs(antes) == 2
            val rei = eraRei || (s > 0 && r == 0) || (s < 0 && r == 7)
            b.cells[i] = if (rei) s * 2 else s
        }
        return b
    }
}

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

    private fun dono(c: IntArray, m: IntArray?, o: IntArray?): Int {
        if (m != null && o != null) return if (dist(c, m) <= dist(c, o)) 1 else -1
        if (m != null) return if (dist(c, m) < 70) 1 else -1
        if (o != null) return if (dist(c, o) < 70) -1 else 1
        return 0
    }

    fun read(
        screen: Screen,
        left: Int,
        top: Int,
        size: Int,
        corMinha: IntArray?,
        corOutra: IntArray?
    ): Leitura {
        val celulas = IntArray(64)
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
        if (cores.isEmpty()) return Leitura(celulas, corMinha, corOutra)

        if (corMinha != null && corOutra != null) {
            for (i in casas.indices) {
                val dm = dist(cores[i], corMinha)
                val dop = dist(cores[i], corOutra)
                celulas[casas[i]] = if (dm <= dop) Board.WHITE else Board.BLACK
            }
            return Leitura(celulas, corMinha, corOutra)
        }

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
        val donos = IntArray(2)

        if (corMinha == null && corOutra == null) {
            val somaLinha = DoubleArray(2)
            val qtd = IntArray(2)
            for (i in casas.indices) {
                val g = if (doisGrupos) grupo[i] else 0
                somaLinha[g] += (casas[i] / 8).toDouble()
                qtd[g]++
            }
            val mediaLinha = DoubleArray(2) { if (qtd[it] > 0) somaLinha[it] / qtd[it] else 0.0 }
            if (doisGrupos) {
                donos[0] = if (mediaLinha[0] >= mediaLinha[1]) 1 else -1
                donos[1] = -donos[0]
            } else {
                donos[0] = if (mediaLinha[0] >= 3.5) 1 else -1
                donos[1] = donos[0]
            }
        } else {
            donos[0] = dono(ca, corMinha, corOutra)
            donos[1] = if (doisGrupos) dono(cb, corMinha, corOutra) else donos[0]
        }

        var novaMinha = corMinha
        var novaOutra = corOutra
        if (novaMinha == null) {
            if (donos[0] == 1) novaMinha = ca else if (doisGrupos && donos[1] == 1) novaMinha = cb
        }
        if (novaOutra == null) {
            if (donos[0] == -1) novaOutra = ca else if (doisGrupos && donos[1] == -1) novaOutra = cb
        }

        for (i in casas.indices) {
            val g = if (doisGrupos) grupo[i] else 0
            celulas[casas[i]] = if (donos[g] == 1) Board.WHITE else Board.BLACK
        }
        return Leitura(celulas, novaMinha, novaOutra)
    }
}
