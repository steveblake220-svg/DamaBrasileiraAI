package com.dama.app

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import dama.Ai
import dama.Board

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val texto = TextView(this)
        texto.textSize = 20f
        texto.setPadding(40, 80, 40, 40)
        texto.text = "Dama Universal\n\nPensando..."
        setContentView(texto)

        Thread {
            val jogada = Ai(2000).bestMove(Board.initial(), Board.WHITE)
            val resposta = if (jogada == null) {
                "Sem jogadas"
            } else {
                "Melhor jogada: " + nome(jogada.from) + " -> " + nome(jogada.to)
            }
            runOnUiThread { texto.text = "Dama Universal\n\n" + resposta }
        }.start()
    }

    private fun nome(casa: Int): String {
        val coluna = "abcdefgh"[casa % 8]
        val linha = 8 - casa / 8
        return "" + coluna + linha
    }
}
