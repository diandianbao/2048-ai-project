package com.game2048.ai;

import com.game2048.core.Board;
import com.game2048.core.Direction;

import java.util.*;
import java.util.concurrent.*;

/**
 * Expectimax AI using bitboard representation and precomputed lookup tables.
 *
 * Player nodes (MAX): try all 4 directions, pick the max heuristic score.
 * Chance nodes (EXP): place 2 (90%) or 4 (10%) on each empty cell, weighted average.
 *
 * Optimizations:
 * - Bitboard moves via 65536-entry lookup table
 * - Score-based search depth (deeper as score increases)
 * - Per-thread transposition table to avoid re-evaluating states
 * - Chance node sampling when too many empty cells
 * - Root-level parallelism: 4 directions evaluated in parallel
 */
public class ExpectimaxAI implements AIStrategy {

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final double PROB_2 = 0.9;
    private static final double PROB_4 = 0.1;
    private static final int MAX_CHANCE_SAMPLES = 8;

    private final ExecutorService executor;

    public ExpectimaxAI() {
        this.executor = Executors.newFixedThreadPool(
            Runtime.getRuntime().availableProcessors(),
            r -> {
                Thread t = new Thread(r, "expectimax");
                t.setDaemon(true);
                return t;
            });
    }

    @Override
    public Direction getBestMove(Board board, int currentScore) {
        long bb = Bitboard.fromBoard(board);
        final int depth = scoreToDepth(currentScore);

        Direction[] dirs = DIRECTIONS.clone();
        @SuppressWarnings("unchecked")
        CompletableFuture<Result>[] futures = new CompletableFuture[dirs.length];

        for (int i = 0; i < dirs.length; i++) {
            final Direction dir = dirs[i];
            futures[i] = CompletableFuture.supplyAsync(() -> {
                long moved = Bitboard.move(bb, dir);
                if (moved == bb) return new Result(dir, Double.NEGATIVE_INFINITY);

                int gained = Bitboard.lastMoveScore();
                Map<Long, Double> tt = new HashMap<>();

                double eval = gained + expectimax(moved, depth, false, tt);
                return new Result(dir, eval);
            }, executor);
        }

        Direction bestDir = Direction.LEFT;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < futures.length; i++) {
            try {
                Result r = futures[i].get();
                if (r.score > bestScore) {
                    bestScore = r.score;
                    bestDir = r.dir;
                }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return bestDir;
            } catch (ExecutionException ignored) {
            }
        }

        return bestDir;
    }

    private static int scoreToDepth(int score) {
        if (score >= 50000) return 6;
        if (score >= 30000) return 5;
        if (score >= 20000) return 4;
        return 3;
    }

    private double expectimax(long bb, int depth, boolean isPlayer,
                              Map<Long, Double> tt) {
        if (depth == 0 || !Bitboard.canMove(bb)) {
            return Heuristic.evaluate(bb);
        }

        long key = bb ^ ((long) depth << 56) ^ (isPlayer ? 0x8000000000000000L : 0);
        Double cached = tt.get(key);
        if (cached != null) return cached;

        double result = isPlayer ? playerNode(bb, depth, tt)
                                 : chanceNode(bb, depth, tt);

        tt.put(key, result);
        return result;
    }

    private double playerNode(long bb, int depth, Map<Long, Double> tt) {
        double best = Double.NEGATIVE_INFINITY;
        boolean anyMove = false;

        for (Direction dir : DIRECTIONS) {
            long moved = Bitboard.move(bb, dir);
            if (moved == bb) continue;

            anyMove = true;
            int gained = Bitboard.lastMoveScore();
            double eval = gained + expectimax(moved, depth - 1, false, tt);
            best = Math.max(best, eval);
        }

        return anyMove ? best : Heuristic.evaluate(bb);
    }

    private double chanceNode(long bb, int depth, Map<Long, Double> tt) {
        List<Integer> emptyCells = Bitboard.getEmptyCells(bb);
        int n = emptyCells.size();
        if (n == 0) return Heuristic.evaluate(bb);

        int sampleCount = Math.min(n, MAX_CHANCE_SAMPLES);

        if (n > MAX_CHANCE_SAMPLES) {
            Collections.shuffle(emptyCells);
        }

        double totalScore = 0;
        for (int i = 0; i < sampleCount; i++) {
            int cellIdx = emptyCells.get(i);

            long bb2 = Bitboard.placeTile(bb, cellIdx, 1);
            totalScore += PROB_2 / n * expectimax(bb2, depth, true, tt);

            long bb4 = Bitboard.placeTile(bb, cellIdx, 2);
            totalScore += PROB_4 / n * expectimax(bb4, depth, true, tt);
        }

        return totalScore;
    }

    private static class Result {
        final Direction dir;
        final double score;
        Result(Direction d, double s) { dir = d; score = s; }
    }
}
