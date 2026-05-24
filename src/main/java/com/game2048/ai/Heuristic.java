package com.game2048.ai;

import com.game2048.core.Board;

/**
 * Heuristic evaluation for 2048 bitboards.
 *
 * Evaluates: free tiles (squared), row/column smoothness+merge-potential (via lookup tables),
 * and max-tile corner discipline (gradual penalty by Manhattan distance).
 */
public class Heuristic {

    private static final double W_EMPTY = 20.0;
    private static final double W_ROW   = 12.0;
    private static final double W_COL   = 12.0;
    private static final double W_CORNER = 25.0;

    private Heuristic() {}

    public static double evaluate(Board board) {
        return evaluate(Bitboard.fromBoard(board));
    }

    public static double evaluate(long bb) {
        int empty = Bitboard.countEmpty(bb);

        // 1. Free tiles — square weighting
        double emptyScore = W_EMPTY * (empty * empty);

        // 2. Row scores + max-tile via lookup (4×row, no 16-loop)
        double rowScore = 0;
        int maxLog = 0;
        int maxR = 0, maxC = 0;

        for (int r = 0; r < Board.SIZE; r++) {
            int row = Bitboard.getRow(bb, r);
            rowScore += LookupTables.ROW_SCORE[row];
            int rowMax = LookupTables.MAX_TILE[row];
            if (rowMax > maxLog) {
                maxLog = rowMax;
                maxR = r;
                // Find column of max tile in this row (only when updating max)
                for (int c = 0; c < Board.SIZE; c++) {
                    if (Bitboard.getTile(bb, r * Board.SIZE + c) == maxLog) {
                        maxC = c;
                        break;
                    }
                }
            }
        }

        // 3. Column scores via transpose
        long tp = Bitboard.transpose(bb);
        double colScore = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            colScore += LookupTables.ROW_SCORE[Bitboard.getRow(tp, r)];
        }

        double phaseFactor = maxLog >= 11 ? 1.5 : (maxLog >= 8 ? 1.2 : 1.0);

        // 4. Corner discipline — cliff penalty
        // Manhattan distance from nearest corner
        int cornerDist = Math.min(
            Math.min(maxR + maxC, maxR + 3 - maxC),
            Math.min(3 - maxR + maxC, 3 - maxR + 3 - maxC));
        boolean inCorner = cornerDist == 0;
        double cornerScore = inCorner ? W_CORNER * maxLog : -W_CORNER * maxLog;

        return emptyScore
             + W_ROW * rowScore * phaseFactor
             + W_COL * colScore * phaseFactor
             + cornerScore;
    }
}
