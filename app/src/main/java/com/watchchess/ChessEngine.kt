package com.watchchess

import kotlin.math.abs
import kotlin.math.sign
import kotlin.random.Random

enum class GameStatus { PLAYING, CHECK, CHECKMATE, STALEMATE }

data class UndoEntry(
    val from: Int,
    val to: Int,
    val moved: Int,
    val captured: Int
)

data class ChessState(
    val board: IntArray = initialBoard(),
    val turn: Int = 1, // 1 = White, -1 = Black
    val selected: Int = -1,
    val legalTargets: Set<Int> = emptySet(),
    val status: GameStatus = GameStatus.PLAYING,
    val vsAi: Boolean = true,
    val history: List<UndoEntry> = emptyList()
) {
    companion object {
        const val EMPTY = 0
        const val PAWN = 1
        const val KNIGHT = 2
        const val BISHOP = 3
        const val ROOK = 4
        const val QUEEN = 5
        const val KING = 6

        fun initialBoard(): IntArray {
            val back = intArrayOf(ROOK, KNIGHT, BISHOP, QUEEN, KING, BISHOP, KNIGHT, ROOK)
            val b = IntArray(64)
            for (c in 0..7) {
                b[c] = -back[c]
                b[8 + c] = -PAWN
                b[48 + c] = PAWN
                b[56 + c] = back[c]
            }
            return b
        }
    }
}

object ChessEngine {

    private fun pieceValue(p: Int): Int = when (abs(p)) {
        ChessState.PAWN -> 100
        ChessState.KNIGHT -> 320
        ChessState.BISHOP -> 330
        ChessState.ROOK -> 500
        ChessState.QUEEN -> 900
        ChessState.KING -> 20000
        else -> 0
    }

    fun pieceSymbol(p: Int): String = when (p) {
        ChessState.KING -> "♔"
        ChessState.QUEEN -> "♕"
        ChessState.ROOK -> "♖"
        ChessState.BISHOP -> "♗"
        ChessState.KNIGHT -> "♘"
        ChessState.PAWN -> "♙"
        -ChessState.KING -> "♚"
        -ChessState.QUEEN -> "♛"
        -ChessState.ROOK -> "♜"
        -ChessState.BISHOP -> "♝"
        -ChessState.KNIGHT -> "♞"
        -ChessState.PAWN -> "♟"
        else -> ""
    }

    private fun pathClear(b: IntArray, from: Int, to: Int): Boolean {
        val r1 = from / 8; val c1 = from % 8
        val r2 = to / 8; val c2 = to % 8
        val dr = (r2 - r1).sign; val dc = (c2 - c1).sign
        var r = r1 + dr; var c = c1 + dc
        while (r != r2 || c != c2) {
            if (b[r * 8 + c] != ChessState.EMPTY) return false
            r += dr; c += dc
        }
        return true
    }

    private fun pseudoLegal(b: IntArray, from: Int, to: Int): Boolean {
        if (from == to || from !in 0..63 || to !in 0..63) return false
        val p = b[from]
        val target = b[to]
        if (p == ChessState.EMPTY) return false
        if (target != ChessState.EMPTY && target.sign == p.sign) return false

        val r1 = from / 8; val c1 = from % 8
        val r2 = to / 8; val c2 = to % 8
        val dr = r2 - r1; val dc = c2 - c1
        val adr = abs(dr); val adc = abs(dc)

        return when (abs(p)) {
            ChessState.PAWN -> {
                val dir = if (p > 0) -1 else 1
                val startRow = if (p > 0) 6 else 1
                when {
                    dc == 0 && target == ChessState.EMPTY && dr == dir -> true
                    dc == 0 && target == ChessState.EMPTY && r1 == startRow &&
                        dr == 2 * dir && b[(r1 + dir) * 8 + c1] == ChessState.EMPTY -> true
                    adc == 1 && dr == dir && target != ChessState.EMPTY -> true
                    else -> false
                }
            }
            ChessState.KNIGHT -> (adr == 2 && adc == 1) || (adr == 1 && adc == 2)
            ChessState.BISHOP -> adr == adc && pathClear(b, from, to)
            ChessState.ROOK -> (dr == 0 || dc == 0) && pathClear(b, from, to)
            ChessState.QUEEN -> (dr == 0 || dc == 0 || adr == adc) && pathClear(b, from, to)
            ChessState.KING -> adr <= 1 && adc <= 1
            else -> false
        }
    }

    private fun findKing(b: IntArray, side: Int): Int {
        val k = side * ChessState.KING
        for (i in 0..63) if (b[i] == k) return i
        return -1
    }

    private fun isAttacked(b: IntArray, sq: Int, bySide: Int): Boolean {
        val r2 = sq / 8; val c2 = sq % 8
        for (i in 0..63) {
            val p = b[i]
            if (p != ChessState.EMPTY && p.sign == bySide) {
                if (abs(p) == ChessState.PAWN) {
                    val dir = if (p > 0) -1 else 1
                    if (r2 - (i / 8) == dir && abs(c2 - (i % 8)) == 1) return true
                } else if (pseudoLegal(b, i, sq)) {
                    return true
                }
            }
        }
        return false
    }

    private fun applyRaw(b: IntArray, from: Int, to: Int): IntArray {
        val copy = b.copyOf()
        val p = copy[from]
        copy[to] = p
        copy[from] = ChessState.EMPTY
        val r2 = to / 8
        if (p == ChessState.PAWN && r2 == 0) copy[to] = ChessState.QUEEN
        if (p == -ChessState.PAWN && r2 == 7) copy[to] = -ChessState.QUEEN
        return copy
    }

    private fun isLegal(b: IntArray, turn: Int, from: Int, to: Int): Boolean {
        val p = b[from]
        if (p == ChessState.EMPTY || p.sign != turn) return false
        if (!pseudoLegal(b, from, to)) return false
        val next = applyRaw(b, from, to)
        val ksq = findKing(next, turn)
        return ksq >= 0 && !isAttacked(next, ksq, -turn)
    }

    private fun computeStatus(b: IntArray, turn: Int): GameStatus {
        val ksq = findKing(b, turn)
        val inCheck = ksq >= 0 && isAttacked(b, ksq, -turn)
        for (f in 0..63) {
            if (b[f].sign != turn) continue
            for (t in 0..63) {
                if (isLegal(b, turn, f, t)) {
                    return if (inCheck) GameStatus.CHECK else GameStatus.PLAYING
                }
            }
        }
        return if (inCheck) GameStatus.CHECKMATE else GameStatus.STALEMATE
    }

    fun makeMove(state: ChessState, from: Int, to: Int): ChessState {
        if (!isLegal(state.board, state.turn, from, to)) return state
        val nextBoard = applyRaw(state.board, from, to)
        val nextTurn = -state.turn
        val entry = UndoEntry(from, to, state.board[from], state.board[to])
        return state.copy(
            board = nextBoard,
            turn = nextTurn,
            selected = -1,
            legalTargets = emptySet(),
            status = computeStatus(nextBoard, nextTurn),
            history = state.history + entry
        )
    }

    fun tapSquare(state: ChessState, sq: Int): ChessState {
        if (state.status == GameStatus.CHECKMATE || state.status == GameStatus.STALEMATE) return state
        if (state.selected >= 0 && sq in state.legalTargets) {
            val afterMove = makeMove(state, state.selected, sq)
            return if (afterMove.vsAi && afterMove.turn == -1 &&
                afterMove.status != GameStatus.CHECKMATE && afterMove.status != GameStatus.STALEMATE
            ) {
                aiMove(afterMove)
            } else {
                afterMove
            }
        }

        return if (state.board[sq].sign == state.turn) {
            val targets = (0..63).filter { isLegal(state.board, state.turn, sq, it) }.toSet()
            state.copy(selected = sq, legalTargets = targets)
        } else {
            state.copy(selected = -1, legalTargets = emptySet())
        }
    }

    fun undo(state: ChessState): ChessState {
        if (state.history.isEmpty()) return state
        fun popOne(s: ChessState): ChessState {
            val last = s.history.last()
            val b = s.board.copyOf()
            b[last.from] = last.moved
            b[last.to] = last.captured
            val t = -s.turn
            return s.copy(
                board = b,
                turn = t,
                selected = -1,
                legalTargets = emptySet(),
                status = computeStatus(b, t),
                history = s.history.dropLast(1)
            )
        }
        var res = popOne(state)
        if (res.vsAi && res.turn == -1 && res.history.isNotEmpty()) {
            res = popOne(res)
        }
        return res
    }

    private fun evalBoard(b: IntArray, side: Int): Int {
        var score = 0
        for (i in 0..63) {
            val p = b[i]
            if (p == ChessState.EMPTY) continue
            val r = i / 8; val c = i % 8
            val center = when {
                (r == 3 || r == 4) && (c == 3 || c == 4) -> 18
                r in 2..5 && c in 2..5 -> 6
                else -> 0
            }
            val v = pieceValue(p) + center
            score += if (p.sign == side) v else -v
        }
        return score
    }

    fun aiMove(state: ChessState): ChessState {
        var bestFrom = -1
        var bestTo = -1
        var bestScore = Int.MIN_VALUE
        val aiSide = state.turn

        for (f in 0..63) {
            if (state.board[f].sign != aiSide) continue
            for (t in 0..63) {
                if (!isLegal(state.board, aiSide, f, t)) continue
                val b1 = applyRaw(state.board, f, t)

                var worstReply = 0
                for (of in 0..63) {
                    if (b1[of].sign != -aiSide) continue
                    for (ot in 0..63) {
                        if (b1[ot].sign == aiSide && pseudoLegal(b1, of, ot)) {
                            worstReply = maxOf(worstReply, pieceValue(b1[ot]))
                        }
                    }
                }

                val sc = evalBoard(b1, aiSide) - (worstReply * 3) / 4 + Random.nextInt(8)
                if (sc > bestScore) {
                    bestScore = sc
                    bestFrom = f
                    bestTo = t
                }
            }
        }
        return if (bestFrom >= 0) makeMove(state, bestFrom, bestTo) else state
    }
}
