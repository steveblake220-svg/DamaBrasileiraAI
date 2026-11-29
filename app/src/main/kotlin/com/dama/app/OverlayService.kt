package com.dama.app

import android.app.Service
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.os.IBinder
import android.view.Gravity
import android.view.MotionEvent
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import dama.BoardReader
import dama.Screen
import kotlin.math.abs

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var botao: TextView? = null
    private var calibragem: TextView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        val wm = getSystemService(WINDOW_SERVICE) as WindowManager
        windowManager = wm

        val b = TextView(this)
        b.text = "DAMA"
        b.textSize = 16f
        b.setTextColor(Color.WHITE)
        b.setBackgroundColor(Color.parseColor("#CC1565C0"))
        b.setPadding(40, 30, 40, 30)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT
        )
        params.gravity = Gravity.TOP or Gravity.START
        params.x = 50
        params.y = 300

        var inicioX = 0
        var inicioY = 0
        var toqueX = 0f
        var toqueY = 0f
        var moveu = false

        b.setOnTouchListener { _, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    inicioX = params.x
                    inicioY = params.y
                    toqueX = event.rawX
                    toqueY = event.rawY
                    moveu = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - toqueX).toInt()
                    val dy = (event.rawY - toqueY).toInt()
                    if (abs(dx) > 10 || abs(dy) > 10) moveu = true
                    params.x = inicioX + dx
                    params.y = inicioY + dy
                    wm.updateViewLayout(b, params)
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moveu) {
                        if (event.eventTime - event.downTime > 800) {
                            calibrar()
                        } else {
                            cliqueBotao()
                        }
                    }
                    true
                }
                else -> false
            }
        }

        wm.addView(b, params)
        botao = b
    }

    private fun calibrar() {
        val wm = windowManager ?: return
        if (calibragem != null) return

        val v = TextView(this)
        v.text = "Toque no canto SUPERIOR ESQUERDO do tabuleiro"
        v.textSize = 18f
        v.setTextColor(Color.WHITE)
        v.setBackgroundColor(Color.parseColor("#66000000"))
        v.gravity = Gravity.TOP or Gravity.CENTER_HORIZONTAL
        v.setPadding(40, 150, 40, 0)

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )

        var x1 = 0f
        var y1 = 0f
        var passo = 0

        v.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_DOWN) {
                if (passo == 0) {
                    x1 = event.rawX
                    y1 = event.rawY
                    passo = 1
                    v.text = "Agora toque no canto INFERIOR DIREITO do tabuleiro"
                } else {
                    val x2 = event.rawX
                    val y2 = event.rawY
                    val tam = ((x2 - x1) + (y2 - y1)) / 2
                    if (tam > 200) {
                        val prefs = getSharedPreferences("dama", MODE_PRIVATE)
                        prefs.edit()
                            .putInt("left", x1.toInt())
                            .putInt("top", y1.toInt())
                            .putInt("size", tam.toInt())
                            .apply()
                        Toast.makeText(this, "Tabuleiro salvo! Toque em DAMA.", Toast.LENGTH_SHORT).show()
                    } else {
                        Toast.makeText(this, "Não deu certo. Segure o botão DAMA e tente de novo.", Toast.LENGTH_LONG).show()
                    }
                    wm.removeView(v)
                    calibragem = null
                }
            }
            true
        }

        wm.addView(v, params)
        calibragem = v
    }

    private fun cliqueBotao() {
        if (calibragem != null) return

        val captura = CaptureService.instancia
        if (captura == null) {
            val i = Intent(this, PermissaoCapturaActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
            return
        }

        val prefs = getSharedPreferences("dama", MODE_PRIVATE)
        val tamanho = prefs.getInt("size", 0)
        if (tamanho <= 0) {
            calibrar()
            return
        }

        val foto = captura.capturarTela()
        if (foto == null) {
            Toast.makeText(this, "Sem imagem ainda, toque de novo", Toast.LENGTH_SHORT).show()
            return
        }

        val pixels = IntArray(foto.width * foto.height)
        foto.getPixels(pixels, 0, foto.width, 0, 0, foto.width, foto.height)
        val tela = Screen(foto.width, foto.height, pixels)
        val tabuleiro = BoardReader.read(
            tela,
            prefs.getInt("left", 0),
            prefs.getInt("top", 0),
            tamanho
        )
        val brancas = tabuleiro.cells.count { it > 0 }
        val vermelhas = tabuleiro.cells.count { it < 0 }
        Toast.makeText(this, "Brancas: $brancas   Vermelhas: $vermelhas", Toast.LENGTH_LONG).show()
    }

    override fun onDestroy() {
        super.onDestroy()
        val b = botao
        if (b != null) {
            windowManager?.removeView(b)
        }
        val c = calibragem
        if (c != null) {
            windowManager?.removeView(c)
        }
        botao = null
        calibragem = null
    }
}
