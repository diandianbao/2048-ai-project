package com.game2048.ai;

import com.game2048.core.Board;
import com.game2048.core.Direction;

import java.util.List;

public class ExpectimaxAI implements AIStrategy {

    private static final Direction[] DIRECTIONS = Direction.values();
    private static final double PROB_2 = 0.9;
    private static final double PROB_4 = 0.1;
    private static final int MAX_CHANCE_CACHE = 8;

    private final int maxDepth;

    public ExpectimaxAI(int maxDepth) {
        this.maxDepth = maxDepth;
    }

    public ExpectimaxAI() {
        this(4);
    }

    @Override
    public Direction getBestMove(Board board) {
        Direction bestDir = Direction.LEFT;
        double bestScore = Double.NEGATIVE_INFINITY;

        for (Direction dir : DIRECTIONS) {
            Board copy = new Board(board);
            int gained = copy.move(dir);

            if (boardUnchanged(board, copy)) continue;

            double score = gained + expectimax(copy, maxDepth - 1, false);
            if (score > bestScore) {
                bestScore = score;
                bestDir = dir;
            }
        }

        return bestDir;
    }

    private double expectimax(Board board, int depth, boolean isPlayer) {
        if (depth == 0 || !board.canMove()) {
            return Heuristic.evaluate(board);
        }

        if (isPlayer) {
            double best = Double.NEGATIVE_INFINITY;
            boolean anyMove = false;

            for (Direction dir : DIRECTIONS) {
                Board copy = new Board(board);
                int gained = copy.move(dir);
                if (boardUnchanged(board, copy)) continue;

                anyMove = true;
                copy.addRandomTile(); // Simulate the random tile after player's move
                double score = gained + expectimax(copy, depth - 1, false);
                best = Math.max(best, score);
            }

            return anyMove ? best : Heuristic.evaluate(board);
        } else {
            // Chance node: enumerate possible random tile placements
            List<Integer> emptyCells = board.getEmptyCellIndices();
            if (emptyCells.isEmpty()) {
                return Heuristic.evaluate(board);
            }

            double totalScore = 0;
            int sampleCount = emptyCells.size();

            // If too many empty cells, sample a subset to speed up
            if (emptyCells.size() > MAX_CHANCE_CACHE) {
                sampleCount = MAX_CHANCE_CACHE;
            }

            double probPerCell2 = PROB_2 / sampleCount;
            double probPerCell4 = PROB_4 / sampleCount;

            // Shuffle and take first sampleCount for sampling
            for (int i = 0; i < sampleCount; i++) {
                int cellIdx = emptyCells.get(i);
                int r = cellIdx / Board.SIZE;
                int c = cellIdx % Board.SIZE;

                // Place a 2
                Board copy2 = new Board(board);
                copy2.setTile(r, c, 2);
                totalScore += probPerCell2 * expectimax(copy2, depth, true);

                // Place a 4
                Board copy4 = new Board(board);
                copy4.setTile(r, c, 4);
                totalScore += probPerCell4 * expectimax(copy4, depth, true);
            }

            return totalScore;
        }
    }

    private boolean boardUnchanged(Board a, Board b) {
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                if (a.getTile(r, c) != b.getTile(r, c)) return false;
            }
        }
        return true;
    }
}
