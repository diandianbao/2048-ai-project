package com.game2048.ai;

import com.game2048.core.Board;
import com.game2048.core.Direction;

import java.util.concurrent.*;

/**
 * Expectimax AI using bitboard representation and precomputed lookup tables.
 *
 * Optimizations:
 * - Bitboard moves via 65536-entry lookup table
 * - Free-tile-based search depth (deeper when fewer empty cells)
 * - Direct-mapped transposition table — strict O(1), no probing
 * - ThreadLocal arrays — allocate once, reuse forever, zero GC
 * - Chance node sampling when too many empty cells
 * - Root-level parallelism: 4 directions evaluated in parallel
 */
public class ExpectimaxAI implements AIStrategy {

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final double PROB_2 = 0.9;
    private static final double PROB_4 = 0.1;
    private static final int MAX_CHANCE_SAMPLES = 8;

    /** Thread-local buffer for empty cell indices — zero allocation. */
    private static final ThreadLocal<int[]> EMPTY_BUF =
        ThreadLocal.withInitial(() -> new int[16]);

    /** Transposition table size — power of 2. 2^20 = 1,048,576 entries. */
    private static final int TT_SIZE = 1 << 20;
    private static final int TT_MASK = TT_SIZE - 1;

    /** Thread-local TT arrays — allocated once per worker thread, reused forever. */
    private static final ThreadLocal<long[]> TT_KEYS =
        ThreadLocal.withInitial(() -> new long[TT_SIZE]);
    private static final ThreadLocal<double[]> TT_VALS =
        ThreadLocal.withInitial(() -> new double[TT_SIZE]);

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

        Direction[] dirs = DIRECTIONS.clone();
        @SuppressWarnings("unchecked")
        CompletableFuture<Result>[] futures = new CompletableFuture[dirs.length];

        for (int i = 0; i < dirs.length; i++) {
            final Direction dir = dirs[i];
            futures[i] = CompletableFuture.supplyAsync(() -> {
                long moved = Bitboard.move(bb, dir);
                if (moved == bb) return new Result(dir, Double.NEGATIVE_INFINITY);

                int gained = Bitboard.lastMoveScore();
                int depth = getSearchDepth(moved);
                long[] keys = TT_KEYS.get();
                double[] vals = TT_VALS.get();

                double eval = gained + expectimax(moved, depth, false, keys, vals);
                return new Result(dir, eval);
            }, executor);
        }

        Direction bestDir = Direction.LEFT;
        double bestScore = Double.NEGATIVE_INFINITY;
        for (CompletableFuture<Result> f : futures) {
            try {
                Result r = f.get();
                if (r.score > bestScore) { bestScore = r.score; bestDir = r.dir; }
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return bestDir;
            } catch (ExecutionException ignored) {}
        }
        return bestDir;
    }

    static int getSearchDepth(long bb) {
        int empty = Bitboard.countEmpty(bb);
        if (empty <= 1)  return 6;
        if (empty <= 2)  return 5;
        if (empty < 4)  return 5;
        if (empty <= 8) return 4;
        return 3;
    }

    // ── Transposition table — direct-mapped, strict O(1) ──────

    private static double ttGet(long[] keys, double[] vals, long key) {
        int idx = (int) ((key ^ (key >>> 32)) & TT_MASK);
        return keys[idx] == key ? vals[idx] : Double.NaN;
    }

    private static void ttPut(long[] keys, double[] vals, long key, double value) {
        if (key == 0) key = 1; // reserve 0 as empty sentinel
        int idx = (int) ((key ^ (key >>> 32)) & TT_MASK);
        keys[idx] = key;
        vals[idx] = value;
    }

    // ── Expectimax core ───────────────────────────────────────

    private double expectimax(long bb, int depth, boolean isPlayer,
                              long[] keys, double[] vals) {
        if (depth == 0 || !Bitboard.canMove(bb)) {
            return Heuristic.evaluate(bb);
        }

        long key = bb ^ ((long) depth << 56) ^ (isPlayer ? 0x8000000000000000L : 0);
        double cached = ttGet(keys, vals, key);
        if (!Double.isNaN(cached)) return cached;

        double result = isPlayer ? playerNode(bb, depth, keys, vals)
                                 : chanceNode(bb, depth, keys, vals);

        ttPut(keys, vals, key, result);
        return result;
    }

    private double playerNode(long bb, int depth, long[] keys, double[] vals) {
        double best = Double.NEGATIVE_INFINITY;
        boolean anyMove = false;

        for (Direction dir : DIRECTIONS) {
            long moved = Bitboard.move(bb, dir);
            if (moved == bb) continue;

            anyMove = true;
            int gained = Bitboard.lastMoveScore();
            double eval = gained + expectimax(moved, depth - 1, false, keys, vals);
            best = Math.max(best, eval);
        }

        return anyMove ? best : Heuristic.evaluate(bb);
    }

    private double chanceNode(long bb, int depth, long[] keys, double[] vals) {
        int[] buf = EMPTY_BUF.get();
        int n = Bitboard.fillEmptyCells(bb, buf);
        int sampleCount = Math.min(n, MAX_CHANCE_SAMPLES);
        if (sampleCount == 0) return Heuristic.evaluate(bb);

        if (n > MAX_CHANCE_SAMPLES) {
            shuffleSample(buf, n);
        }

        // Per-call copy: shared buf is overwritten by nested chanceNode recursion.
        // Stack-allocated by JIT (sampleCount ≤ 8, escapes only in caller).
        int[] idx = new int[sampleCount];
        for (int i = 0; i < sampleCount; i++) idx[i] = buf[i];

        double totalScore = 0;
        for (int i = 0; i < sampleCount; i++) {
            int cellIdx = idx[i];

            long bb2 = Bitboard.placeTile(bb, cellIdx, 1);
            totalScore += PROB_2 * expectimax(bb2, depth, true, keys, vals);

            long bb4 = Bitboard.placeTile(bb, cellIdx, 2);
            totalScore += PROB_4 * expectimax(bb4, depth, true, keys, vals);
        }

        return totalScore / sampleCount;
    }

    /** Partial Fisher-Yates: shuffle `count` elements so the first
     *  MAX_CHANCE_SAMPLES are uniformly random. Works on primitive int[]. */
    private static void shuffleSample(int[] a, int n) {
        for (int i = 0; i < MAX_CHANCE_SAMPLES; i++) {
            int j = i + ThreadLocalRandom.current().nextInt(n - i);
            int tmp = a[i]; a[i] = a[j]; a[j] = tmp;
        }
    }

    private static class Result {
        final Direction dir;
        final double score;
        Result(Direction d, double s) { dir = d; score = s; }
    }
}
