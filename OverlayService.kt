package com.chesscheat

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.*
import android.view.WindowManager
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

class OverlayService : Service() {
    private lateinit var projection: MediaProjection
    private lateinit var wm: WindowManager
    private lateinit var arrowView: ArrowView
    private var reader: ImageReader? = null
    private var vd: VirtualDisplay? = null
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var job: Job? = null
    private var lastFen = ""

    override fun onBind(i: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, f: Int, s: Int): Int {
        startForeground(1, notif())
        val code = intent?.getIntExtra("code", 0) ?: return START_NOT_STICKY
        val data = intent.getParcelableExtra<Intent>("data") ?: return START_NOT_STICKY
        projection = (getSystemService(MediaProjectionManager::class.java))
            .getMediaProjection(code, data)
        setupOverlay()
        setupReader()
        startLoop()
        return START_STICKY
    }

    private fun notif(): Notification {
        val ch = NotificationChannel("c", "Cheat", NotificationManager.IMPORTANCE_LOW)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager).createNotificationChannel(ch)
        return NotificationCompat.Builder(this, "c")
            .setContentTitle("Chess Cheat").setSmallIcon(android.R.drawable.ic_menu_view).build()
    }

    private fun setupOverlay() {
        wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        arrowView = ArrowView(this)
        val dm = resources.displayMetrics
        val p = WindowManager.LayoutParams(dm.widthPixels, dm.heightPixels,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT)
        wm.addView(arrowView, p)
    }

    private fun setupReader() {
        val dm = resources.displayMetrics
        reader = ImageReader.newInstance(dm.widthPixels, dm.heightPixels,
            PixelFormat.RGBA_8888, 2)
        vd = projection.createVirtualDisplay("cheat", dm.widthPixels, dm.heightPixels,
            dm.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader!!.surface, null, null)
    }

    private fun startLoop() {
        job?.cancel()
        job = scope.launch {
            while (isActive) {
                val img = reader?.acquireLatestImage()
                if (img != null) {
                    try {
                        val bmp = imgToBitmap(img)
                        val board = BoardDetector.detect(bmp)
                        if (board != null) {
                            val fen = PieceRecognizer.toFen(bmp, board, applicationContext)
                            if (fen != null && fen != lastFen) {
                                lastFen = fen
                                val mv = StockfishEngine.getBestMove(fen)
                                if (mv != null) arrowView.setMove(mv.first, mv.second, board)
                            }
                        } else {
                            arrowView.clear()
                            lastFen = ""
                        }
                    } catch (_: Exception) {}
                    finally { img.close() }
                }
                delay(800)
            }
        }
    }

    private fun imgToBitmap(img: android.media.Image): Bitmap {
        val plane = img.planes[0]
        val w = img.width; val h = img.height
        val rowPadding = plane.rowStride - plane.pixelStride * w
        val bmp = Bitmap.createBitmap(w + rowPadding / plane.pixelStride, h, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(plane.buffer)
        return Bitmap.createBitmap(bmp, 0, 0, w, h)
    }

    override fun onDestroy() {
        super.onDestroy()
        job?.cancel(); scope.cancel()
        try { wm.removeView(arrowView) } catch (_: Exception) {}
        vd?.release(); reader?.close(); projection.stop()
        StockfishEngine.close()
    }
}
