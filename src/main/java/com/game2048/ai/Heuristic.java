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

        // Phase-based weight adjustment
        double phaseFactor = maxLog >= 11 ? 0.3 : (maxLog >= 8 ? 0.6 : 1.0); // 2048, 256

        // 1. Free tiles — square weighting from the document
        double emptyScore = W_EMPTY * (empty * empty);

        // 2. Row heuristic scores via lookup table
        double rowScore = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            rowScore += LookupTables.ROW_SCORE[Bitboard.getRow(bb, r)];
        }

        // 3. Column heuristic scores via lookup table
        double colScore = 0;
        for (int c = 0; c < Board.SIZE; c++) {
            int col = extractRowAsCol(bb, c);
            colScore += LookupTables.ROW_SCORE[col];
        }

        // 4. Corner bonus for max tile
        double cornerScore = 0;
        if (maxIdx >= 0) {
            int r = maxIdx / Board.SIZE;
            int c = maxIdx % Board.SIZE;
            if ((r == 0 || r == Board.SIZE - 1) && (c == 0 || c == Board.SIZE - 1)) {
                cornerScore = W_CORNER * maxLog;
            }
        }

        return emptyScore
             + W_ROW * rowScore * phaseFactor
             + W_COL * colScore * phaseFactor
             + cornerScore;
    }

    private static int extractRowAsCol(long bb, int col) {
        int colVal = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            int tile = Bitboard.getTile(bb, r * Board.SIZE + col);
            colVal |= tile << (r * 4);
        }
        return colVal;
    }
}
