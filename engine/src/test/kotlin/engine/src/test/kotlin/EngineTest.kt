package dama

import kotlin.test.Test
import kotlin.test.assertEquals

class EngineTest {

    @Test
    fun posicaoInicialTem7Jogadas() {
        val moves = Board.initial().legalMoves(Board.WHITE)
        assertEquals(7, moves.size)
    }

    @Test
    fun capturaObrigatoria() {
        val b = Board()
        b.cells[42] = 1
        b.cells[56] = 1
        b.cells[35] = -1
        val moves = b.legalMoves(Board.WHITE)
        assertEquals(1, moves.size)
        assertEquals(listOf(35), moves[0].captured)
        assertEquals(28, moves[0].to)
    }

    @Test
    fun leiDaMaioria() {
        val b = Board()
        b.cells[42] = 1
        b.cells[35] = -1
        b.cells[21] = -1
        b.cells[33] = -1
        val moves = b.legalMoves(Board.WHITE)
        assertEquals(1, moves.size)
        assertEquals(2, moves[0].captured.size)
    }

    @Test
    fun damaVoadora() {
        val b = Board()
        b.cells[56] = 2
        b.cells[35] = -1
        val moves = b.legalMoves(Board.WHITE)
        assertEquals(4, moves.size)
    }
}
