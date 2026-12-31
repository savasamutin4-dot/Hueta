package com.chesscheat

import android.app.*
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.view.*
import androidx.core.app.NotificationCompat
import kotlinx.coroutines.*

class OverlayService : Service() {

    private lateinit var projection: MediaProjection
    private lateinit var windowManager: WindowManager
    private lateinit var arrowView: ArrowView
    private val scope = CoroutineScope(Dispatchers.Main + Job())
    private var job: Job? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        startForeground(1, buildNotification())
        val code = intent?.getIntExtra("code", 0) ?: 0
        val data = intent?.getParcelableExtra<Intent>("data") ?: return START_NOT_STICKY

        val mpm = getSystemService(MediaProjectionManager::class.java)
        projection = mpm.getMediaProjection(code, data)

        setupOverlay()
        startAnalyzing()
        return START_STICKY
    }

    private fun buildNotification(): Notification {
        val ch = NotificationChannel("cheat", "Chess Cheat",
            NotificationManager.IMPORTANCE_LOW)
        (getSystemService(NOTIFICATION_SERVICE) as NotificationManager)
            .createNotificationChannel(ch)
        return NotificationCompat.Builder(this, "cheat")
            .setContentTitle("Chess Cheat активен")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .build()
    }

    private fun setupOverlay() {
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        arrowView = ArrowView(this)
        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                or WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )
        windowManager.addView(arrowView, params)
    }

    private fun startAnalyzing() {
        job?.cancel()
        job = scope.launch {
            while (isActive) {
                val bitmap = ScreenAnalyzer.capture(projection)
                if (bitmap != null) {
                    val board = ScreenAnalyzer.detectBoard(bitmap)
                    if (board != null) {
                        val fen = ScreenAnalyzer.recognizePosition(bitmap, board)
                        val best = ChessEngine.bestMove(fen)
                        arrowView.setArrow(best, board)
                    } else {
                        arrowView.clear()
                    }
                    bitmap.recycle()
                }
                delay(500) // раз в полсекунды
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        job?.cancel()
        scope.cancel()
        try { windowManager.removeView(arrowView) } catch (_: Exception) {}
        projection.stop()
    }
}
