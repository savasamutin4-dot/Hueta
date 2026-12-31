package com.chesscheat

import com.github.bhlangonijr.chesslib.Board
import com.github.bhlangonijr.chesslib.move.MoveGenerator
import com.github.bhlangonijr.chesslib.move.Move
import kotlin.math.max

object ChessEngine {
    data class BestMove(val from: String, val to: String, val score: Int)

    /** Минимакс глубины 2-3 — быстрая оценка. Для силы — вызывать Stockfish через JNI. */
    fun bestMove(fen: String): BestMove? {
        return try {
            val board = Board().apply { loadFen(fen) }
            val moves = MoveGenerator.generateLegalMoves(board)
            var best: Move? = null
            var bestScore = Int.MIN_VALUE
            for (m in moves) {
                board.doMove(m)
                val sc = -negamax(board, 2, -100000, 100000)
                board.undoMove()
                if (sc > bestScore) { bestScore = sc; best = m }
            }
            best?.let { BestMove(it.from.value().lowercase(), it.to.value().lowercase(), bestScore) }
        } catch (e: Exception) { null }
    }

    private fun negamax(board: Board, depth: Int, alpha0: Int, beta0: Int): Int {
        if (depth == 0 || board.isMated || board.isDraw) return eval(board)
        var alpha = alpha0
        var best = Int.MIN_VALUE
        for (m in MoveGenerator.generateLegalMoves(board)) {
            board.doMove(m)
            val sc = -negamax(board, depth - 1, -beta0, -alpha)
            board.undoMove()
            if (sc > best) best = sc
            if (sc > alpha) alpha = sc
            if (alpha >= beta0) break
        }
        return best
    }

    private fun eval(board: Board): Int {
        val vals = mapOf('P' to 100, 'N' to 320, 'B' to 330,
            'R' to 500, 'Q' to 900, 'K' to 0)
        var score = 0
        for (sq in com.github.bhlangonijr.chesslib.Square.values()) {
            val p = board.getPiece(sq) ?: continue
            val v = vals[p.pieceType.name.first()] ?: 0
            score += if (p.isWhite) v else -v
        }
        return if (board.sideToMove == com.github.bhlangonijr.chesslib.Side.WHITE) score else -score
    }
}
