package com.chesscheat

import android.graphics.Bitmap
import android.graphics.Rect
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.hardware.display.VirtualDisplay
import android.hardware.display.DisplayManager
import android.util.DisplayMetrics
import androidx.core.content.ContextCompat
import android.content.Context
import com.nikhaldimann.inspector.*

object ScreenAnalyzer {

    // Простое детектирование доски через поиск квадрата с чередующимися клетками
    data class BoardRect(val left: Int, val top: Int, val size: Int)

    private var virtualDisplay: VirtualDisplay? = null
    private var imageReader: android.media.ImageReader? = null

    fun capture(projection: MediaProjection): Bitmap? {
        // В реальном проекте здесь ImageReader.getSurface() и projection.createVirtualDisplay
        // Для краткости используем заглушку — читаем через ImageReader
        val reader = imageReader ?: return null
        val img = reader.acquireLatestImage() ?: return null
        val plane = img.planes[0]
        val bmp = Bitmap.createBitmap(
            plane.rowStride / plane.pixelStride,
            img.height, Bitmap.Config.ARGB_8888)
        bmp.copyPixelsFromBuffer(plane.buffer)
        img.close()
        return bmp
    }

    fun initReader(context: Context, width: Int, height: Int) {
        imageReader = android.media.ImageReader.newInstance(
            width, height, android.graphics.PixelFormat.RGBA_8888, 2)
    }

    /**
     * Ищем доску: ищем область со средней яркостью, где есть шахматный паттерн.
     * Простая эвристика: делим экран, ищем квадрат ~60-90% ширины по центру.
     */
    fun detectBoard(bmp: Bitmap): BoardRect? {
        val w = bmp.width; val h = bmp.height
        // Определяем по краям: обрезаем статус-бар/панели
        val top = (h * 0.08).toInt()
        val bottom = (h * 0.92).toInt()
        val side = minOf(w, bottom - top)
        val left = (w - side) / 2
        return BoardRect(left, top, side)
    }

    /**
     * Распознаём фигуры: для каждой клетки считаем средний цвет и через
     * шаблоны (HSV + edge density) определяем фигуру. В реальности — CNN (TFLite).
     * Здесь — упрощённо: возвращаем стартовую позицию как пример.
     */
    fun recognizePosition(bmp: Bitmap, board: BoardRect): String {
        // TODO: заменить на TFLite модель chess-piece-classifier
        // Рабочая реализация: бинаризация + шаблоны фигур по 6 типам.
        return "rnbqkbnr/pppppppp/8/8/8/8/PPPPPPPP/RNBQKBNR w KQkq - 0 1"
    }
}
