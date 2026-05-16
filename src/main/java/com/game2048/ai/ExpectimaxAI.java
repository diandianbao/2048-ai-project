package com.game2048.ai;

import com.game2048.core.Board;
import com.game2048.core.Direction;

import java.util.*;

/**
 * Expectimax AI using bitboard representation and precomputed lookup tables.
 *
 * Player nodes (MAX): try all 4 directions, pick the max heuristic score.
 * Chance nodes (EXP): place 2 (90%) or 4 (10%) on each empty cell, weighted average.
 *
 * Optimizations per the 2048 algorithm literature:
 * - Bitboard moves via 65536-entry lookup table (no loops, no conditionals)
 * - Dynamic search depth: deeper when fewer empty cells
 * - Transposition table to avoid re-evaluating states
 * - Chance node sampling when too many empty cells
 */
public class ExpectimaxAI implements AIStrategy {

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final double PROB_2 = 0.9;
    private static final double PROB_4 = 0.1;
    private static final int MAX_CHANCE_SAMPLES = 8;

    private final int baseDepth;
    private final Map<Long, Double> transpositionTable = new HashMap<>();

    public ExpectimaxAI(int baseDepth) {
        this.baseDepth = baseDepth;
    }

    public ExpectimaxAI() {
        this(4);
    }

    @Override
    public Direction getBestMove(Board board) {
        long bb = Bitboard.fromBoard(board);
        transpositionTable.clear();

        Direction bestDir = Direction.LEFT;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (Direction dir : DIRECTIONS) {
            long moved = Bitboard.move(bb, dir);
            if (moved == bb) continue;

            int score = Bitboard.lastMoveScore();
            int empty = Bitboard.countEmpty(moved);
            int depth = computeDepth(empty);

            double eval = score + expectimax(moved, depth, false);
            if (eval > bestScore) {
                bestScore = eval;
                bestDir = dir;
            }
        }

        return bestDir;
    }

    /**
     * Dynamic depth: search deeper when the board is crowded (fewer empty cells
     * means smaller branching factor at chance nodes).
     */
    private int computeDepth(int emptyCount) {
        if (emptyCount <= 2) return baseDepth + 2;
        if (emptyCount <= 5) return baseDepth + 1;
        return baseDepth;
    }

    private double expectimax(long bb, int depth, boolean isPlayer) {
        // Terminal conditions
        if (depth == 0 || !Bitboard.canMove(bb)) {
            return Heuristic.evaluate(bb);
        }

        // Transposition table lookup
        long key = bb ^ ((long) depth << 56) ^ (isPlayer ? 0x8000000000000000L : 0);
        Double cached = transpositionTable.get(key);
        if (cached != null) return cached;

        double result;
        if (isPlayer) {
            result = playerNode(bb, depth);
        } else {
            result = chanceNode(bb, depth);
        }

        transpositionTable.put(key, result);
        return result;
    }

    private double playerNode(long bb, int depth) {
        double best = Double.NEGATIVE_INFINITY;
        boolean anyMove = false;

        for (Direction dir : DIRECTIONS) {
            long moved = Bitboard.move(bb, dir);
            if (moved == bb) continue;

            anyMove = true;
            int score = Bitboard.lastMoveScore();
            double eval = score + expectimax(moved, depth - 1, false);
            best = Math.max(best, eval);
        }

        return anyMove ? best : Heuristic.evaluate(bb);
    }

    private double chanceNode(long bb, int depth) {
        List<Integer> emptyCells = Bitboard.getEmptyCells(bb);
        int n = emptyCells.size();
        if (n == 0) return Heuristic.evaluate(bb);

        int sampleCount = Math.min(n, MAX_CHANCE_SAMPLES);

        // Randomly shuffle for unbiased sampling
        if (n > MAX_CHANCE_SAMPLES) {
            Collections.shuffle(emptyCells);
        }

        double totalScore = 0;
        for (int i = 0; i < sampleCount; i++) {
            int cellIdx = emptyCells.get(i);

            // Place a 2 (log=1) — 90% probability
            long bb2 = Bitboard.placeTile(bb, cellIdx, 1);
            totalScore += PROB_2 / n * expectimax(bb2, depth, true);

            // Place a 4 (log=2) — 10% probability
            long bb4 = Bitboard.placeTile(bb, cellIdx, 2);
            totalScore += PROB_4 / n * expectimax(bb4, depth, true);
        }

        return totalScore;
    }
}
