package com.chesscheat

import android.content.Context
import android.graphics.*
import android.view.View

class ArrowView(context: Context) : View(context) {

    private var arrow: ChessEngine.BestMove? = null
    private var board: ScreenAnalyzer.BoardRect? = null

    fun setArrow(move: ChessEngine.BestMove?, b: ScreenAnalyzer.BoardRect?) {
        arrow = move; board = b; invalidate()
    }

    fun clear() { arrow = null; invalidate() }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val m = arrow ?: return
        val b = board ?: return

        val cell = b.size / 8f
        val (fx, fy) = sqToXY(m.from, b, cell)
        val (tx, ty) = sqToXY(m.to, b, cell)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#80FF3300")
            strokeWidth = cell * 0.25f
            style = Paint.Style.STROKE
            strokeCap = Paint.Cap.ROUND
        }

        // Линия
        canvas.drawLine(fx, fy, tx, ty, paint)

        // Наконечник
        val angle = Math.atan2((ty - fy).toDouble(), (tx - fx).toDouble())
        val headLen = cell * 0.5
        val p1 = PointF(
            tx - headLen * Math.cos(angle - Math.PI / 6).toFloat(),
            ty - headLen * Math.sin(angle - Math.PI / 6).toFloat()
        )
        val p2 = PointF(
            tx - headLen * Math.cos(angle + Math.PI / 6).toFloat(),
            ty - headLen * Math.sin(angle + Math.PI / 6).toFloat()
        )
        val head = Path().apply {
            moveTo(tx, ty); lineTo(p1.x, p1.y); lineTo(p2.x, p2.y); close()
        }
        paint.style = Paint.Style.FILL
        canvas.drawPath(head, paint)
    }

    private fun sqToXY(sq: String, b: ScreenAnalyzer.BoardRect, cell: Float): Pair<Float, Float> {
        val file = sq[0] - 'a'
        val rank = sq[1] - '1'
        val x = b.left + file * cell + cell / 2
        val y = b.top + (7 - rank) * cell + cell / 2
        return x to y
    }
}
