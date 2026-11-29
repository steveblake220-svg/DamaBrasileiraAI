package com.dama.app

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper

class CaptureService : Service() {

    private var projecao: MediaProjection? = null
    private var leitor: ImageReader? = null
    private var tela: VirtualDisplay? = null
    private var largura = 0
    private var altura = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        instancia = this
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val codigo = intent?.getIntExtra(EXTRA_CODIGO, 0) ?: 0
        val dados = intent?.getParcelableExtra<Intent>(EXTRA_DADOS)
        if (dados == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        iniciarNotificacao()

        val gerente = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val p = gerente.getMediaProjection(codigo, dados)
        projecao = p

        p.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                stopSelf()
            }
        }, Handler(Looper.getMainLooper()))

                val metricas = android.util.DisplayMetrics()
        (getSystemService(Context.WINDOW_SERVICE) as android.view.WindowManager).defaultDisplay.getRealMetrics(metricas)
        largura = metricas.widthPixels
        altura = metricas.heightPixels

        val l = ImageReader.newInstance(largura, altura, PixelFormat.RGBA_8888, 2)
        leitor = l
        tela = p.createVirtualDisplay(
            "DamaCaptura",
            largura,
            altura,
            metricas.densityDpi,
            DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            l.surface,
            null,
            null
        )
        return START_NOT_STICKY
    }

    private fun iniciarNotificacao() {
        val canal = "dama_captura"
        val nm = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        nm.createNotificationChannel(
            NotificationChannel(canal, "Captura de tela", NotificationManager.IMPORTANCE_LOW)
        )
        val notificacao = Notification.Builder(this, canal)
            .setContentTitle("Dama Universal")
            .setContentText("Pronto para analisar o tabuleiro")
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .build()
        if (Build.VERSION.SDK_INT >= 29) {
            startForeground(1, notificacao, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION)
        } else {
            startForeground(1, notificacao)
        }
    }

    fun capturarTela(): Bitmap? {
        val imagem = leitor?.acquireLatestImage() ?: return null
        val plano = imagem.planes[0]
        val passoPixel = plano.pixelStride
        val passoLinha = plano.rowStride
        val sobra = passoLinha - passoPixel * largura
        val grande = Bitmap.createBitmap(
            largura + sobra / passoPixel, altura, Bitmap.Config.ARGB_8888
        )
        grande.copyPixelsFromBuffer(plano.buffer)
        imagem.close()
        return Bitmap.createBitmap(grande, 0, 0, largura, altura)
    }

    override fun onDestroy() {
        super.onDestroy()
        tela?.release()
        projecao?.stop()
        leitor?.close()
        tela = null
        projecao = null
        leitor = null
        instancia = null
    }

    companion object {
        const val EXTRA_CODIGO = "codigo"
        const val EXTRA_DADOS = "dados"
        var instancia: CaptureService? = null
    }
}
