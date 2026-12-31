package com.chesscheat

import android.graphics.Bitmap

object BoardDetector {
    data class Board(val left: Int, val top: Int, val size: Int)

    /**
     * Ищет доску: сканируем строки/столбцы на резкие перепады яркости (граница доски),
     * затем проверяем что внутри — чередование 8x8 клеток по средним яркостям.
     * Возвращает максимальный квадрат с наилучшим "шахматным счётом".
     */
    fun detect(bmp: Bitmap): Board? {
        val w = bmp.width; val h = bmp.height
        val maxSize = minOf(w, h)
        // Даунскейл для скорости
        val scale = 4
        val sw = w / scale; val sh = h / scale
        val small = Bitmap.createScaledBitmap(bmp, sw, sh, false)
        val px = IntArray(sw * sh)
        small.getPixels(px, 0, sw, 0, 0, sw, sh)

        var bestScore = 0f
        var best: Board? = null

        // Гипотезы: доска занимает от 40% до 95% меньшей стороны экрана,
        // центрируется по вертикали с небольшим сдвигом.
        val minSide = (maxSize * 0.40f / scale).toInt()
        val maxSide = (maxSize * 0.95f / scale).toInt()

        for (side in minSide..maxSide step 8) {
            for (top in (sh * 0.05f).toInt()..(sh * 0.25f).toInt() step 6) {
                val left = (sw - side) / 2
                if (top + side > sh) continue
                val score = patternScore(px, sw, left, top, side)
                if (score > bestScore) {
                    bestScore = score
                    best = Board(left * scale, top * scale, side * scale)
                }
            }
            if (bestScore > 0.65f) break // достаточно уверенно
        }
        return if (bestScore > 0.55f) best else null
    }

    /** Считаем шахматный паттерн: 32 "светлых" и 32 "тёмных" клетки чередуются. */
    private fun patternScore(px: IntArray, sw: Int, left: Int, top: Int, side: Int): Float {
        val cell = side / 8f
        val avgs = FloatArray(64)
        for (r in 0 until 8) for (c in 0 until 8) {
            val cx = (left + c * cell + cell / 2).toInt()
            val cy = (top + r * cell + cell / 2).toInt()
            val rad = (cell * 0.3f).toInt().coerceAtLeast(1)
            avgs[r * 8 + c] = avgLuma
