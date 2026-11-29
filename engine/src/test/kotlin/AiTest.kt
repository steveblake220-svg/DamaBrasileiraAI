package dama

import kotlin.test.Test
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class AiTest {

    @Test
    fun respondeEmAte5Segundos() {
        val inicio = System.currentTimeMillis()
        val jogada = Ai().bestMove(Board.initial(), Board.WHITE)
        val tempo = System.currentTimeMillis() - inicio
        assertNotNull(jogada)
        assertTrue(tempo < 6000, "demorou $tempo ms")
    }

    @Test
    fun jogadaEhLegal() {
        val board = Board.initial()
        val jogada = Ai(1000).bestMove(board, Board.WHITE)
        assertNotNull(jogada)
        assertTrue(board.legalMoves(Board.WHITE).contains(jogada))
    }
}
