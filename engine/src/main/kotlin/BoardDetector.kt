package dama

class Screen(val width: Int, val height: Int, val pixels: IntArray) {

    fun brightness(x: Int, y: Int): Int {
        val cx = x.coerceIn(0, width - 1)
        val cy = y.coerceIn(0, height - 1)
        val p = pixels[cy * width + cx]
        val r = (p shr 16) and 0xFF
        val g = (p shr 8) and 0xFF
        val b = p and 0xFF
        return (r + g + b) / 3
    }
}

object BoardDetector {

    private val CANDIDATES = intArrayOf(8, 10, 12)

    fun detectSize(screen: Screen, left: Int, top: Int, size: Int): Int? {
        var bestN: Int? = null
        var bestScore = 0.0
        for (n in CANDIDATES) {
            val s = score(screen, left, top, size, n)
            if (s > bestScore) {
                bestScore = s
                bestN = n
            }
        }
        return if (bestScore >= 0.9) bestN else null
    }

    private fun score(screen: Screen, left: Int, top: Int, size: Int, n: Int): Double {
        val cell = size.toDouble() / n
        val values = IntArray(n * n)
        for (r in 0 until n) {
            for (c in 0 until n) {
                val x = left + (c * cell + cell * 0.15).toInt()
                val y = top + (r * cell + cell * 0.15).toInt()
                values[r * n + c] = screen.brightness(x, y)
            }
        }
        val lowest = values.minOrNull() ?: return 0.0
        val highest = values.maxOrNull() ?: return 0.0
        if (highest - lowest < 30) return 0.0
        val mid = (lowest + highest) / 2

        var match = 0
        for (r in 0 until n) {
            for (c in 0 until n) {
                val light = values[r * n + c] > mid
                val even = (r + c) % 2 == 0
                if (light == even) match++
            }
        }
        val total = n * n
        return maxOf(match, total - match).toDouble() / total
    }
}
