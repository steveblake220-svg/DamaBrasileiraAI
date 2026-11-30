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
import dama.GameTracker
import dama.Move
import dama.Screen
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private class SetaView(
    contexto: Context,
    private val pontos: List<PointF>,
    cor: Int
) : View(contexto) {

    private val tintaCor = Paint(Paint.ANTI_ALIAS_FLAG)
    private val contorno = Paint(Paint.ANTI_ALIAS_FLAG)

    init {
        tintaCor.color = cor
        tintaCor.strokeWidth = 18f
        tintaCor.strokeCap = Paint.Cap.ROUND
        tintaCor.style = Paint.Style.STROKE
        contorno.color = Color.BLACK
        contorno.strokeWidth = 30f
        contorno.strokeCap = Paint.Cap.ROUND
        contorno.style = Paint.Style.STROKE
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val loc = IntArray(2)
        getLocationOnScreen(loc)
        canvas.translate(-loc[0].toFloat(), -loc[1].toFloat())

        val a = pontos[pontos.size - 2]
        val b = pontos[pontos.size - 1]
        val ang = atan2((b.y - a.y).toDouble(), (b.x - a.x).toDouble())
        val tam = 55.0

        for (tinta in listOf(contorno, tintaCor)) {
            for (i in 0 until pontos.size - 1) {
                canvas.drawLine(pontos[i].x, pontos[i].y, pontos[i + 1].x, pontos[i + 1].y, tinta)
            }
            for (lado in doubleArrayOf(0.5, -0.5)) {
                val x = b.x - (tam * cos(ang + lado)).toFloat()
                val y = b.y - (tam * sin(ang + lado)).toFloat()
                canvas.drawLine(b.x, b.y, x, y, tinta)
            }
            canvas.drawCircle(pontos[0].x, pontos[0].y, 45f, tinta)
        }
    }
}

class OverlayService : Service() {

    private val LARANJA = Color.parseColor("#FFB300")
    private val VERDE = Color.parseColor("#00E676")

    private var windowManager: WindowManager? = null
    private var botao: TextView? = null
    private var seta: View? = null
    private val principal = Handler(Looper.getMainLooper())

    private var auto = false
    private var ocupado = false
    private var geracao = 0
    private var area: IntArray? = null
    private var lida: IntArray? = null
    private var estavel: IntArray? = null
    private var jogadaAtual: Move? = null
    private var modelo: Board? = null
    private var corMinha: IntArray? = null
    private var corOutra: IntArray? = null
    private var proximaBusca = 0L
    private var ultimoErro = ""

    private val ciclo = object : Runnable {
        override fun run() {
            if (!auto) return
            varrer()
            principal.postDelayed(this, 700)
        }
    }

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
                            inverterLado()
                        } else {
                            alternar()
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

    private fun estado(texto: String) {
        principal.post {
            if (auto) botao?.text = "DAMA ● $texto"
        }
    }

    private fun alternar() {
        if (auto) {
            parar()
            return
        }
        if (CaptureService.instancia == null) {
            val i = Intent(this, PermissaoCapturaActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
            aviso("Aceite a permissão e toque em DAMA de novo.")
            return
        }
        auto = true
        ocupado = false
        area = null
        lida = null
        estavel = null
        jogadaAtual = null
        modelo = null
        corMinha = null
        corOutra = null
        proximaBusca = 0L
        botao?.text = "DAMA ●"
        botao?.setBackgroundColor(Color.parseColor("#CC2E7D32"))
        aviso("Automático ligado. Jogue normalmente.")
        principal.post(ciclo)
    }

    private fun parar() {
        auto = false
        geracao++
        principal.removeCallbacks(ciclo)
        tirarSeta()
        botao?.text = "DAMA"
        botao?.setBackgroundColor(Color.parseColor("#CC1565C0"))
        aviso("Automático desligado.")
    }

    private fun inverterLado() {
        val m = corMinha
        corMinha = corOutra
        corOutra = m
        modelo = null
        estavel = null
        lida = null
        jogadaAtual = null
        geracao++
        tirarSeta()
        aviso("Lado invertido. A seta vai valer para as outras peças.")
    }

    private fun varrer() {
        val captura = CaptureService.instancia ?: return
        if (ocupado) return
        ocupado = true
        seta?.visibility = View.INVISIBLE
        botao?.visibility = View.INVISIBLE
        principal.postDelayed({
            val foto = captura.capturarTela()
            seta?.visibility = View.VISIBLE
            botao?.visibility = View.VISIBLE
            if (foto == null) {
                ocupado = false
            } else {
                Thread(null, Runnable { processar(foto) }, "dama-ia", 16_000_000L).start()
            }
        }, 120)
    }

    private fun apareceuPretaNova(antes: IntArray, depois: IntArray): Boolean {
        for (i in antes.indices) {
            if (depois[i] < 0 && antes[i] >= 0) return true
        }
        return false
    }

    private fun ehInicial(c: IntArray): Boolean {
        val ini = Board.initial().cells
        var igual = true
        var inversa = true
        for (i in 0 until 64) {
            val s = if (ini[i] > 0) 1 else if (ini[i] < 0) -1 else 0
            if (c[i] != s) igual = false
            if (c[i] != -s) inversa = false
        }
        return igual || inversa
    }

    private fun processar(foto: Bitmap) {
        try {
            val larg = foto.width
            val alt = foto.height
            val pixels = IntArray(larg * alt)
            foto.getPixels(pixels, 0, larg, 0, 0, larg, alt)
            foto.recycle()
            val tela = Screen(larg, alt, pixels)

            var a = area
            if (a == null || !BoardLocator.valido(tela, a)) {
                a = null
                if (System.currentTimeMillis() >= proximaBusca) {
                    a = BoardLocator.find(tela)
                    if (a == null) proximaBusca = System.currentTimeMillis() + 3000
                }
                area = a
            }
            val caixa: IntArray = a ?: run {
                lida = null
                estavel = null
                jogadaAtual = null
                estado("sem tabuleiro")
                principal.post {
                    tirarSeta()
                    ocupado = false
                }
                return
            }

            var leitura = BoardReader.read(tela, caixa[0], caixa[1], caixa[2], corMinha, corOutra)
            if (ehInicial(leitura.celulas)) {
                leitura = BoardReader.read(tela, caixa[0], caixa[1], caixa[2], null, null)
                modelo = null
            }
            corMinha = leitura.corMinha
            corOutra = leitura.corOutra
            val celulas = leitura.celulas

            if (celulas.count { it > 0 } == 0) {
                lida = null
                estavel = null
                jogadaAtual = null
                estado("sem peças")
                principal.post {
                    tirarSeta()
                    ocupado = false
                }
                return
            }

            val est = estavel
            if (est != null && est.contentEquals(celulas)) {
                val j = jogadaAtual
                principal.post {
                    if (j != null && seta == null && auto) {
                        mostrarSeta(j.path, caixa[0], caixa[1], caixa[2], VERDE)
                    }
                    ocupado = false
                }
                return
            }

            val anterior = lida
            lida = celulas
            if (anterior == null || !anterior.contentEquals(celulas)) {
                principal.post {
                    tirarSeta()
                    ocupado = false
                }
                return
            }

            val velha = estavel
            estavel = celulas
            jogadaAtual = null
            val atual = GameTracker.atualizar(modelo, celulas)
            modelo = atual

            val vezMinha = velha == null || apareceuPretaNova(velha, celulas)
            if (!vezMinha) {
                estado("adversário")
                principal.post {
                    tirarSeta()
                    ocupado = false
                }
                return
            }

            estado("pensando")
            geracao++
            val minha = geracao
            val inicio = System.currentTimeMillis()
            var ultimo: List<Int>? = null
            val jogada = Ai(3000).bestMove(atual, Board.WHITE) { m, _ ->
                if (System.currentTimeMillis() - inicio >= 800 && m.path != ultimo) {
                    ultimo = m.path
                    principal.post {
                        if (auto && geracao == minha) {
                            tirarSeta()
                            mostrarSeta(m.path, caixa[0], caixa[1], caixa[2], LARANJA)
                        }
                    }
                }
            }
            jogadaAtual = jogada
            estado(if (jogada != null) "sua vez" else "sem jogada")
            principal.post {
                if (geracao == minha) {
                    tirarSeta()
                    if (jogada != null && auto) {
                        mostrarSeta(jogada.path, caixa[0], caixa[1], caixa[2], VERDE)
                    }
                }
                ocupado = false
            }
        } catch (e: Throwable) {
            val msg = "Erro: " + e.javaClass.simpleName + " " + (e.message ?: "")
            principal.post {
                ocupado = false
                if (msg != ultimoErro) {
                    ultimoErro = msg
                    aviso(msg)
                }
            }
        }
    }

    private fun mostrarSeta(caminho: List<Int>, left: Int, top: Int, tamanho: Int, cor: Int) {
        val wm = windowManager ?: return
        if (seta != null) return
        val celula = tamanho / 8f
        val pontos = caminho.map {
            PointF(left + ((it % 8) + 0.5f) * celula, top + ((it / 8) + 0.5f) * celula)
        }
        val v = SetaView(this, pontos, cor)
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
        auto = false
        principal.removeCallbacks(ciclo)
        tirarSeta()
        val b = botao
        if (b != null) {
            windowManager?.removeView(b)
        }
        botao = null
    }
}
