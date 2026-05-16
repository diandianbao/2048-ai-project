package com.game2048.ai;

import com.game2048.core.Board;

public class Heuristic {

    private static final double EMPTY_WEIGHT = 270.0;
    private static final double MONOTONIC_WEIGHT = 30.0;
    private static final double SMOOTHNESS_WEIGHT = 10.0;
    private static final double CORNER_WEIGHT = 100.0;

    private static final int[][] SNAKE_PATH = {
        {0, 1, 2, 3},
        {7, 6, 5, 4},
        {8, 9, 10, 11},
        {15, 14, 13, 12}
    };

    public static double evaluate(Board board) {
        int emptyCount = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                if (board.getTile(r, c) == 0) emptyCount++;
            }
        }

        double monotonicity = computeMonotonicity(board);
        double smoothness = computeSmoothness(board);
        double cornerBonus = computeCornerBonus(board);

        return EMPTY_WEIGHT * emptyCount
             + MONOTONIC_WEIGHT * monotonicity
             + SMOOTHNESS_WEIGHT * smoothness
             + CORNER_WEIGHT * cornerBonus;
    }

    /**
     * Evaluate monotonicity along a snake path. Higher = tiles decrease along the snake.
     */
    private static double computeMonotonicity(Board board) {
        double total = 0;
        for (int i = 0; i < Board.SIZE; i++) {
            for (int j = 0; j < Board.SIZE; j++) {
                int idx = SNAKE_PATH[i][j];
                int r1 = idx / Board.SIZE;
                int c1 = idx % Board.SIZE;
                int val = board.getTile(r1, c1);
                if (val == 0) continue;

                // Look ahead along the snake
                for (int k = i * Board.SIZE + j + 1; k < Board.SIZE * Board.SIZE; k++) {
                    int idx2 = SNAKE_PATH[k / Board.SIZE][k % Board.SIZE];
                    int r2 = idx2 / Board.SIZE;
                    int c2 = idx2 % Board.SIZE;
                    int val2 = board.getTile(r2, c2);
                    if (val2 == 0) continue;
                    if (val >= val2) {
                        total += 1.0;
                    } else {
                        total -= 1.0;
                    }
                    break; // Only check the next non-zero tile
                }
            }
        }
        return total;
    }

    /**
     * Penalize large differences between adjacent tiles (lower is smoother).
     */
    private static double computeSmoothness(Board board) {
        double smoothness = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int val = board.getTile(r, c);
                if (val == 0) continue;
                if (c < Board.SIZE - 1 && board.getTile(r, c + 1) != 0) {
                    smoothness -= Math.abs(val - board.getTile(r, c + 1));
                }
                if (r < Board.SIZE - 1 && board.getTile(r + 1, c) != 0) {
                    smoothness -= Math.abs(val - board.getTile(r + 1, c));
                }
            }
        }
        return smoothness;
    }

    /**
     * Bonus if the max tile is in a corner.
     */
    private static double computeCornerBonus(Board board) {
        int maxTile = board.getMaxTile();
        if (maxTile == 0) return 0;

        int[][] corners = {{0, 0}, {0, Board.SIZE - 1}, {Board.SIZE - 1, 0}, {Board.SIZE - 1, Board.SIZE - 1}};
        for (int[] corner : corners) {
            if (board.getTile(corner[0], corner[1]) == maxTile) {
                return Math.log(maxTile) / Math.log(2);
            }
        }
        return 0;
    }
}
