package dama

import kotlin.math.abs

object BoardLocator {

    private val PONTOS = doubleArrayOf(0.13, 0.87)

    fun find(screen: Screen): IntArray? {
        var melhor: IntArray? = null
        var melhorNota = 0.0
        val passo = 16

        var size = screen.width / 2
        while (size <= screen.width) {
            var top = 0
            while (top + size <= screen.height) {
                var left = 0
                while (left + size <= screen.width) {
                    val n = nota(screen, left, top, size)
                    if (n > melhorNota) {
                        melhorNota = n
                        melhor = intArrayOf(left, top, size)
                    }
                    left += passo
                }
                top += passo
            }
            size += passo
        }

        val base = melhor ?: return null
        var fino = base
        var notaFina = melhorNota
        for (ds in -passo..passo step 2) {
            for (dt in -passo..passo step 2) {
                for (dl in -passo..passo step 2) {
                    val s = base[2] + ds
                    val t = base[1] + dt
                    val l = base[0] + dl
                    if (s < 100 || l < 0 || t < 0) continue
                    if (l + s > screen.width || t + s > screen.height) continue
                    val n = nota(screen, l, t, s)
                    if (n > notaFina) {
                        notaFina = n
                        fino = intArrayOf(l, t, s)
                    }
                }
            }
        }
        return fino
    }

    fun valido(screen: Screen, area: IntArray): Boolean {
        if (area[0] < 0 || area[1] < 0) return false
        if (area[0] + area[2] > screen.width || area[1] + area[2] > screen.height) return false
        return nota(screen, area[0], area[1], area[2]) >= 58000.0
    }

    private fun nota(screen: Screen, left: Int, top: Int, size: Int): Double {
        val celula = size / 8.0
        val valores = DoubleArray(64)
        var somaPar = 0.0
        var somaImpar = 0.0

        for (r in 0..7) {
            for (c in 0..7) {
                var soma = 0
                for (dy in PONTOS) {
                    for (dx in PONTOS) {
                        soma += screen.brightness(
                            (left + (c + dx) * celula).toInt(),
                            (top + (r + dy) * celula).toInt()
                        )
                    }
                }
                val v = soma / 4.0
                valores[r * 8 + c] = v
                if ((r + c) % 2 == 0) somaPar += v else somaImpar += v
            }
        }

        val mediaPar = somaPar / 32
        val mediaImpar = somaImpar / 32
        val contraste = abs(mediaPar - mediaImpar)
        if (contraste < 20) return 0.0

        val meio = (mediaPar + mediaImpar) / 2
        val parEhClaro = mediaPar > mediaImpar
        var certas = 0
        for (r in 0..7) {
            for (c in 0..7) {
                val claro = valores[r * 8 + c] > meio
                val par = (r + c) % 2 == 0
                if (claro == (par == parEhClaro)) certas++
            }
        }
        if (certas < 52) return 0.0
        return certas * 1000.0 + contraste
    }
}
