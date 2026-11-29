package com.dama.app

import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PointF
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import android.widget.Toast
import dama.Ai
import dama.Board
import dama.BoardLocator
import dama.BoardReader
import dama.Screen
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private class SetaView(
    contexto: Context,
    private val pontos: List<PointF>,
    private val grade: IntArray
) : View(contexto) {

    private val tinta = Paint(Paint.ANTI_ALIAS_FLAG)
    private val tintaGrade = Paint()

    init {
        tinta.color = Color.parseColor("#00E676")
        tinta.strokeWidth = 16f
        tinta.strokeCap = Paint.Cap.ROUND
        tinta.style = Paint.Style.STROKE
        tintaGrade.color = Color.parseColor("#FF00FF")
        tintaGrade.strokeWidth = 3f
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        canvas.translate(-loc[0].toFloat(), -loc[1].toFloat())

        val cel = grade[2] / 8f
        for (k in 0..8) {
            canvas.drawLine(
                grade[0] + k * cel, grade[1].toFloat(),
                grade[0] + k * cel, (grade[1] + grade[2]).toFloat(), tintaGrade
            )
            canvas.drawLine(
                grade[0].toFloat(), grade[1] + k * cel,
                (grade[0] + grade[2]).toFloat(), grade[1] + k * cel, tintaGrade
            )
        }

        for (i in 0 until pontos.size - 1) {
            canvas.drawLine(pontos[i].x, pontos[i].y, pontos[i + 1].x, pontos[i + 1].y, tinta)
        }
        val a = pontos[pontos.size - 2]
        val b = pontos[pontos.size - 1]
        val ang = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
        val tam = 50.0
        for (lado in doubleArrayOf(0.5, -0.5)) {
            val x = b.x - (tam * cos(ang + lado)).toFloat()
            val y = b.y - (tam * sin(ang + lado)).toFloat()
            canvas.drawLine(b.x, b.y, x, y, tinta)
        }
    }
}

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var botao: TextView? = null
    private var calibragem: TextView? = null
    private var seta: View? = null
    private var ultimaFoto: Bitmap? = null
    private var pensando = false
    private val principal = Handler(Looper.getMainLooper())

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

    private fun aviso(texto: String) {
        Toast.makeText(this, texto, Toast.LENGTH_LONG).show()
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
                        aviso("Tabuleiro salvo! Toque em DAMA.")
                    } else {
                        aviso("Não deu certo. Segure o botão DAMA e tente de novo.")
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
        if (calibragem != null || pensando) return

        val captura = CaptureService.instancia
        if (captura == null) {
            val i = Intent(this, PermissaoCapturaActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
            return
        }

        tirarSeta()
        botao?.visibility = View.INVISIBLE
        principal.postDelayed({ lerEPensar(captura) }, 300)
    }

    private fun lerEPensar(captura: CaptureService) {
        val nova = captura.capturarTela()
        botao?.visibility = View.VISIBLE
        if (nova != null) ultimaFoto = nova
        val foto = ultimaFoto
        if (foto == null) {
            aviso("Sem imagem ainda, toque de novo")
            return
        }

        pensando = true
        aviso("Lendo o tabuleiro...")
        Thread {
            val pixels = IntArray(foto.width * foto.height)
            foto.getPixels(pixels, 0, foto.width, 0, 0, foto.width, foto.height)
            val tela = Screen(foto.width, foto.height, pixels)

            var area = BoardLocator.find(tela)
            if (area == null) {
                val prefs = getSharedPreferences("dama", MODE_PRIVATE)
                val tam = prefs.getInt("size", 0)
                if (tam > 0) {
                    area = intArrayOf(prefs.getInt("left", 0), prefs.getInt("top", 0), tam)
                }
            }
            if (area == null) {
                principal.post {
                    pensando = false
                    aviso("Não achei o tabuleiro. Segure o botão DAMA por 1 segundo para marcar à mão.")
                }
                return@Thread
            }

            val tabuleiro = BoardReader.read(tela, area[0], area[1], area[2])
            val brancas = tabuleiro.cells.count { it > 0 }
            val vermelhas = tabuleiro.cells.count { it < 0 }
            if (brancas == 0) {
                principal.post {
                    pensando = false
                    aviso("Achei o tabuleiro, mas não vi peças suas embaixo.")
                }
                return@Thread
            }

            principal.post { aviso("Vi $brancas minhas e $vermelhas do adversário. Pensando...") }
            val jogada = Ai(5000).bestMove(tabuleiro, Board.WHITE)
            val dados = area
            principal.post {
                pensando = false
                if (jogada == null) {
                    aviso("Não há jogada possível.")
                } else {
                    mostrarSeta(jogada.path, dados[0], dados[1], dados[2])
                }
            }
        }.start()
    }

    private fun mostrarSeta(caminho: List<Int>, left: Int, top: Int, tamanho: Int) {
        val wm = windowManager ?: return
        val celula = tamanho / 8f
        val pontos = caminho.map {
            PointF(left + ((it % 8) + 0.5f) * celula, top + ((it / 8) + 0.5f) * celula)
        }
        val v = SetaView(this, pontos, intArrayOf(left, top, tamanho))
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
                WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        wm.addView(v, params)
        seta = v
        principal.postDelayed({
            if (seta === v) tirarSeta()
        }, 10000)
    }

    private fun tirarSeta() {
        val s = seta
        if (s != null) {
            try {
                windowManager?.removeView(s)
            } catch (e: Exception) {
            }
        }
        seta = null
    }

    override fun onDestroy() {
        super.onDestroy()
        tirarSeta()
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
