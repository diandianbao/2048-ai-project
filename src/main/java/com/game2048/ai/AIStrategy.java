package com.game2048.ai;

import com.game2048.core.Board;
import com.game2048.core.Direction;

public interface AIStrategy {
    Direction getBestMove(Board board, int score);
}
