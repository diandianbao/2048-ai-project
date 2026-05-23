package com.game2048;

import com.game2048.ai.ExpectimaxAI;
import com.game2048.core.Direction;
import com.game2048.core.GameState;
import com.game2048.log.GameLogger;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;
import java.util.stream.IntStream;

/**
 * Headless AI game simulation — no GUI, runs as fast as possible.
 * Each game is logged to the logs/ directory.
 */
public class SimulationRunner {

    public static class GameResult {
        public final int score;
        public final int moves;
        public final int maxTile;
        public final String logFile;

        GameResult(int score, int moves, int maxTile, String logFile) {
            this.score = score;
            this.moves = moves;
            this.maxTile = maxTile;
            this.logFile = logFile;
        }

        @Override
        public String toString() {
            return String.format("score=%d moves=%d max=%d", score, moves, maxTile);
        }
    }

    public static class BatchResult {
        public final List<GameResult> results;
        public final int min;
        public final int max;
        public final double avg;
        public final double durationSec;

        BatchResult(List<GameResult> results, double durationSec) {
            this.results = results;
            this.min = results.stream().mapToInt(r -> r.score).min().orElse(0);
            this.max = results.stream().mapToInt(r -> r.score).max().orElse(0);
            this.avg = results.stream().mapToInt(r -> r.score).average().orElse(0);
            this.durationSec = durationSec;
        }
    }

    public static GameResult runOne() {
        GameState state = new GameState();
        ExpectimaxAI ai = new ExpectimaxAI();
        GameLogger logger = null;

        try {
            logger = new GameLogger();
            logger.logInitial(state);
        } catch (IOException ignored) {}

        while (!state.isGameOver()) {
            Direction dir = ai.getBestMove(state.getBoard(), state.getScore());
            GameState.MoveRecord rec = state.makeMove(dir);
            if (rec.changed && logger != null) {
                logger.logMove(rec.direction, rec.tileRow, rec.tileCol, rec.tileValue);
            }
        }

        String logPath = null;
        if (logger != null) {
            logger.closeWithScore(state.getScore());
            logPath = logger.getLogFile().getName();
        }

        return new GameResult(state.getScore(), state.getMoveCount(),
            state.getBoard().getMaxTile(), logPath);
    }

    public static BatchResult runBatch(int count) {
        int parallelism = Math.max(1, Runtime.getRuntime().availableProcessors() / 2);
        ForkJoinPool pool = new ForkJoinPool(parallelism);

        long start = System.currentTimeMillis();
        List<GameResult> results;
        try {
            results = pool.submit(() ->
                IntStream.range(0, count)
                    .parallel()
                    .mapToObj(i -> runOne())
                    .toList()
            ).get();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            results = new ArrayList<>();
        } catch (ExecutionException e) {
            results = new ArrayList<>();
        } finally {
            pool.shutdown();
        }

        double duration = (System.currentTimeMillis() - start) / 1000.0;
        return new BatchResult(results, duration);
    }
}
