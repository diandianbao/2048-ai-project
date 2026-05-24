package com.game2048.ai;

import com.game2048.core.Board;

/**
 * Heuristic evaluation for 2048 bitboards.
 *
 * Evaluates: free tiles (squared), row/column smoothness+merge-potential (via lookup tables),
 * and max-tile corner discipline. Weights adapt dynamically based on the largest tile.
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
        int maxLog = 0;
        int maxIdx = -1;

        for (int i = 0; i < Board.SIZE * Board.SIZE; i++) {
            int log = Bitboard.getTile(bb, i);
            if (log > maxLog) { maxLog = log; maxIdx = i; }
        }

        double phaseFactor = maxLog >= 11 ? 1.5 : (maxLog >= 8 ? 1.2 : 1.0);

        // 1. Free tiles — square weighting
        double emptyScore = W_EMPTY * (empty * empty);

        // 2. Row scores via lookup table (smoothness + merge potential)
        double rowScore = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            rowScore += LookupTables.ROW_SCORE[Bitboard.getRow(bb, r)];
        }

        // 3. Column scores via transpose
        long tp = Bitboard.transpose(bb);
        double colScore = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            colScore += LookupTables.ROW_SCORE[Bitboard.getRow(tp, r)];
        }

        // 4. Corner discipline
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
