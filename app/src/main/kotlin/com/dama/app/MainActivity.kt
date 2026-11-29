package com.dama.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import dama.Ai
import dama.Board

class MainActivity : Activity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val tela = LinearLayout(this)
        tela.orientation = LinearLayout.VERTICAL
        tela.setPadding(40, 80, 40, 40)

        val texto = TextView(this)
        texto.textSize = 20f
        texto.text = "Dama Universal\n\nPensando..."
        tela.addView(texto)

        val ligar = Button(this)
        ligar.text = "Ligar botão flutuante"
        ligar.setOnClickListener { ligarBotao() }
        tela.addView(ligar)

        val desligar = Button(this)
        desligar.text = "Desligar botão flutuante"
        desligar.setOnClickListener {
            stopService(Intent(this, OverlayService::class.java))
        }
        tela.addView(desligar)

        setContentView(tela)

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

    private fun ligarBotao() {
        if (!Settings.canDrawOverlays(this)) {
            val intent = Intent(
                Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + packageName)
            )
            startActivity(intent)
            return
        }
        startService(Intent(this, OverlayService::class.java))
    }

    private fun nome(casa: Int): String {
        val coluna = "abcdefgh"[casa % 8]
        val linha = 8 - casa / 8
        return "" + coluna + linha
    }
}
