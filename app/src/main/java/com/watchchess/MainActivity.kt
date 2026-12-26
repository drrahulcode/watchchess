package com.watchchess

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material.MaterialTheme
import androidx.wear.compose.material.Text

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                WatchChessScreen()
            }
        }
    }
}

@Composable
fun WatchChessScreen() {
    var state by remember { mutableStateOf(ChessState()) }

    val statusText = when (state.status) {
        GameStatus.CHECKMATE -> if (state.turn == 1) "Black Wins!" else "White Wins!"
        GameStatus.STALEMATE -> "Draw"
        GameStatus.CHECK -> if (state.turn == 1) "White Check" else "Black Check"
        GameStatus.PLAYING -> if (state.turn == 1) "White" else "Black"
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        val boardSize = minOf(maxWidth, maxHeight) * 0.66f
        val sqSize = boardSize / 8f

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = statusText,
                color = if (state.status == GameStatus.CHECK || state.status == GameStatus.CHECKMATE) {
                    Color(0xFFFF6B6B)
                } else {
                    Color.White
                },
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 3.dp)
            )

            Column(
                modifier = Modifier
                    .size(boardSize)
                    .clip(RoundedCornerShape(4.dp))
            ) {
                for (r in 0..7) {
                    Row {
                        for (c in 0..7) {
                            val sq = r * 8 + c
                            val piece = state.board[sq]
                            val bg = when {
                                state.selected == sq -> Color(0xFFF2C94C)
                                sq in state.legalTargets -> Color(0xFF4CAF50)
                                (r + c) % 2 == 1 -> Color(0xFF8B5A2B)
                                else -> Color(0xFFE8D5B7)
                            }
                            Box(
                                modifier = Modifier
                                    .size(sqSize)
                                    .background(bg)
                                    .clickable { state = ChessEngine.tapSquare(state, sq) },
                                contentAlignment = Alignment.Center
                            ) {
                                if (piece != ChessState.EMPTY) {
                                    Text(
                                        text = ChessEngine.pieceSymbol(piece),
                                        color = if (piece > 0) Color.White else Color(0xFF111111),
                                        fontSize = (sqSize.value * 0.72f).sp
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(top = 4.dp)
            ) {
                MiniBtn("Undo") { state = ChessEngine.undo(state) }
                MiniBtn(if (state.vsAi) "AI" else "2P") {
                    state = state.copy(vsAi = !state.vsAi)
                }
                MiniBtn("New", Color(0xFF8E2424)) {
                    state = ChessState(vsAi = state.vsAi)
                }
            }
        }
    }
}

@Composable
private fun MiniBtn(
    label: String,
    bg: Color = Color(0xFF2C2C2E),
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text = label, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Medium)
    }
}
