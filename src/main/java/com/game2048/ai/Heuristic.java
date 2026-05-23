package com.game2048.ai;

import com.game2048.core.Board;

/**
 * Heuristic evaluation for 2048 bitboards.
 *
 * Evaluates: free tiles (squared), row/column monotonicity+smoothness (via lookup tables),
 * and max-tile corner bonus. Weights adapt dynamically based on the largest tile on the board.
 */
public class Heuristic {

    // Base weights — scaled for bitboard values (log2, 0..15)
    private static final double W_EMPTY = 30.0;
    private static final double W_ROW = 12.0;
    private static final double W_COL = 12.0;
    private static final double W_CORNER = 20.0;

    private Heuristic() {}

    /**
     * Evaluate a Board. Converts to bitboard internally.
     */
    public static double evaluate(Board board) {
        return evaluate(Bitboard.fromBoard(board));
    }

    /**
     * Evaluate a bitboard directly.
     */
    public static double evaluate(long bb) {
        int empty = Bitboard.countEmpty(bb);
        int maxLog = 0;
        int maxIdx = -1;

        // Find max tile
        for (int i = 0; i < Board.SIZE * Board.SIZE; i++) {
            int log = Bitboard.getTile(bb, i);
            if (log > maxLog) {
                maxLog = log;
                maxIdx = i;
            }
        }

        // Phase-based: late game needs MORE monotonicity to survive
        double phaseFactor = maxLog >= 11 ? 2.0 : (maxLog >= 8 ? 1.5 : 1.0);

        // 1. Free tiles — square weighting from the document
        double emptyScore = W_EMPTY * (empty * empty);

        // 2. Row heuristic scores via lookup table
        double rowScore = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            rowScore += LookupTables.ROW_SCORE[Bitboard.getRow(bb, r)];
        }

        // 3. Column heuristic scores via transpose + row table
        long t = Bitboard.transpose(bb);
        double colScore = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            colScore += LookupTables.ROW_SCORE[Bitboard.getRow(t, r)];
        }

        // 4. Corner discipline — reward corner, penalize non-corner
        double cornerScore = 0;
        if (maxIdx >= 0) {
            int r = maxIdx / Board.SIZE;
            int c = maxIdx % Board.SIZE;
            boolean inCorner = (r == 0 || r == Board.SIZE - 1) && (c == 0 || c == Board.SIZE - 1);
            cornerScore = inCorner ? W_CORNER * maxLog : -W_CORNER * maxLog;
        }

        return emptyScore
             + W_ROW * rowScore * phaseFactor
             + W_COL * colScore * phaseFactor
             + cornerScore;
    }

}
