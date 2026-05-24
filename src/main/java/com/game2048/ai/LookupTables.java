package com.game2048.ai;

/**
 * Precomputed lookup tables for all 65536 possible 16-bit rows.
 * Each row encodes 4 tiles with 4 bits each (nybble).
 */
public class LookupTables {

    /** Indexed by 16-bit row. Low 16 bits = new row, high 16 bits = merge score. */
    public static final int[] MOVE_LEFT = new int[65536];

    /** Row heuristic score (monotonicity + smoothness combined). */
    public static final double[] ROW_SCORE = new double[65536];

    /** Max log tile in a row — O(1) via 4 lookups instead of 16-loop. */
    public static final int[] MAX_TILE = new int[65536];

    static {
        for (int row = 0; row < 65536; row++) {
            int[] tiles = {row & 0xF, (row >> 4) & 0xF, (row >> 8) & 0xF, (row >> 12) & 0xF};

            // Compute left move
            int[] merged = new int[4];
            boolean[] justMerged = new boolean[4];
            int pos = 0;
            int score = 0;
            for (int t : tiles) {
                if (t == 0) continue;
                if (pos > 0 && merged[pos - 1] == t && !justMerged[pos - 1]) {
                    merged[pos - 1] = t + 1; // log2 doubles: log(2x) = log(x)+1
                    score += (1 << (t + 1));  // actual score: 2^(t+1)
                    justMerged[pos - 1] = true;
                } else {
                    merged[pos++] = t;
                }
            }
            int newRow = merged[0] | (merged[1] << 4) | (merged[2] << 8) | (merged[3] << 12);
            MOVE_LEFT[row] = (score << 16) | newRow;

            // Compute row heuristic score
            ROW_SCORE[row] = computeRowScore(tiles);

            int max = 0;
            for (int t : tiles) if (t > max) max = t;
            MAX_TILE[row] = max;
        }
    }

    private static double computeRowScore(int[] t) {
        double mono = monotonicityScore(t);
        double smooth = smoothnessScore(t);
        double merge = mergePotential(t);
        return mono * 0.6 + smooth * 0.4 + merge * 0.3;
    }

    private static double mergePotential(int[] t) {
        double bonus = 0;
        for (int i = 0; i < 3; i++) {
            if (t[i] > 0 && t[i] == t[i + 1]) bonus += t[i];
        }
        return bonus;
    }

    /**
     * Monotonicity: reward rows that are consistently increasing OR decreasing.
     * Takes the better of the two directions, so [2,4,8,16] and [16,8,4,2]
     * get the same score. Empty tiles are rewarded as a proxy for flexibility.
     *
     * Example [1,2,3,0] (log of [2,4,8,0]):
     *   inc: (1<=2)+1 + (2<=3)+1 = 2.0
     *   dec: (1>=2)+0 + (2>=3)+0 = 0.0
     *   empty: 1 → max(2.0, 0.0) + 0.5 = 2.5
     */
    private static double monotonicityScore(int[] t) {
        double incScore = 0, decScore = 0;
        for (int i = 0; i < 3; i++) {
            if (t[i] > 0 && t[i + 1] > 0) {
                if (t[i] <= t[i + 1]) incScore += 1.0;
                if (t[i] >= t[i + 1]) decScore += 1.0;
            }
        }
        int empty = 0;
        for (int tile : t) if (tile == 0) empty++;
        return Math.max(incScore, decScore) + empty * 0.5;
    }

    /**
     * Smoothness: penalize large differences between adjacent tiles.
     * Uses squared difference, so a gap of 5 levels (32 vs 2) costs 25,
     * while a gap of 1 level costs 1. Heavy penalty for big jumps.
     *
     * Example [1,3,1,0] (log of [2,8,2,0]):
     *   (1-3)²=4 + (3-1)²=4 + skip = 8 → returns -8.0
     */
    private static double smoothnessScore(int[] t) {
        double penalty = 0;
        for (int i = 0; i < 3; i++) {
            if (t[i] > 0 && t[i + 1] > 0) {
                int diff = Math.abs(t[i] - t[i + 1]);
                penalty += diff * diff; // squared: large gaps heavily penalized
            }
        }
        return -penalty;
    }
}
