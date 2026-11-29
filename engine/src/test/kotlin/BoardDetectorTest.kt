package dama

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class BoardDetectorTest {

    private val w = 1000
    private val h = 1000
    private val left = 100
    private val top = 150
    private val size = 720

    private fun cor(v: Int) = (0xFF shl 24) or (v shl 16) or (v shl 8) or v

    private fun telaComTabuleiro(n: Int): Screen {
        val pixels = IntArray(w * h) { cor(128) }
        for (y in top until top + size) {
            for (x in left until left + size) {
                val r = (y - top) * n / size
                val c = (x - left) * n / size
                val claro = (r + c) % 2 == 0
                pixels[y * w + x] = cor(if (claro) 230 else 40)
            }
        }
        return Screen(w, h, pixels)
    }

    @Test
    fun reconhece8x8() {
        assertEquals(8, BoardDetector.detectSize(telaComTabuleiro(8), left, top, size))
    }

    @Test
    fun reconhece10x10() {
        assertEquals(10, BoardDetector.detectSize(telaComTabuleiro(10), left, top, size))
    }

    @Test
    fun reconhece12x12() {
        assertEquals(12, BoardDetector.detectSize(telaComTabuleiro(12), left, top, size))
    }

    @Test
    fun telaSemTabuleiroNaoReconhece() {
        val vazia = Screen(w, h, IntArray(w * h) { cor(128) })
        assertNull(BoardDetector.detectSize(vazia, left, top, size))
    }
}
