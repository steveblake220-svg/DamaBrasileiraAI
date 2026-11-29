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
import kotlin.math.abs

class OverlayService : Service() {

    private var windowManager: WindowManager? = null
    private var botao: TextView? = null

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
                                                cliqueBotao()
                    }
                    true
                }
                else -> false
            }
        }

        wm.addView(b, params)
        botao = b
    }

        private fun cliqueBotao() {
        val captura = CaptureService.instancia
        if (captura == null) {
            val i = Intent(this, PermissaoCapturaActivity::class.java)
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            startActivity(i)
            return
        }
        val foto = captura.capturarTela()
        if (foto == null) {
            Toast.makeText(this, "Sem imagem ainda, toque de novo", Toast.LENGTH_SHORT).show()
        } else {
            Toast.makeText(this, "Foto tirada: ${foto.width}x${foto.height}", Toast.LENGTH_SHORT).show()
        }
        } override fun onDestroy() {
        super.onDestroy()
        val b = botao
        if (b != null) {
            windowManager?.removeView(b)
        }
        botao = null
    }
}
