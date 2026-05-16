package com.game2048.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class Board {
    public static final int SIZE = 4;
    private final int[][] grid;
    private final Random random;

    public Board() {
        this.grid = new int[SIZE][SIZE];
        this.random = new Random();
        addRandomTile();
        addRandomTile();
    }

    public Board(Board other) {
        this.grid = new int[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) {
            System.arraycopy(other.grid[r], 0, this.grid[r], 0, SIZE);
        }
        this.random = new Random();
    }

    public int getTile(int row, int col) {
        return grid[row][col];
    }

    public void setTile(int row, int col, int value) {
        grid[row][col] = value;
    }

    public int[][] getGrid() {
        return grid;
    }

    public int move(Direction dir) {
        int[][] rotated = rotateForMerge(grid, dir);
        int score = mergeLeft(rotated);
        int[][] restored = rotateBack(rotated, dir);
        for (int r = 0; r < SIZE; r++) {
            System.arraycopy(restored[r], 0, grid[r], 0, SIZE);
        }
        return score;
    }

    /**
     * Add a random tile (2 with 90% probability, 4 with 10%).
     * @return int[]{row, col, value} or null if board is full
     */
    public int[] addRandomTile() {
        List<int[]> emptyCells = new ArrayList<>();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (grid[r][c] == 0) {
                    emptyCells.add(new int[]{r, c});
                }
            }
        }
        if (emptyCells.isEmpty()) return null;
        int[] cell = emptyCells.get(random.nextInt(emptyCells.size()));
        int val = random.nextInt(10) == 0 ? 4 : 2;
        grid[cell[0]][cell[1]] = val;
        return new int[]{cell[0], cell[1], val};
    }

    /**
     * Place a specific tile (used during replay).
     */
    public void placeTile(int row, int col, int value) {
        grid[row][col] = value;
    }

    public boolean canMove() {
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (grid[r][c] == 0) return true;
                if (r > 0 && grid[r][c] == grid[r - 1][c]) return true;
                if (c > 0 && grid[r][c] == grid[r][c - 1]) return true;
            }
        }
        return false;
    }

    public boolean canMove(Direction dir) {
        int[][] rotated = rotateForMerge(grid, dir);
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE - 1; c++) {
                if (rotated[r][c] == 0 && rotated[r][c + 1] != 0) return true;
                if (rotated[r][c] != 0 && rotated[r][c] == rotated[r][c + 1]) return true;
            }
        }
        return false;
    }

    public List<Integer> getEmptyCellIndices() {
        List<Integer> cells = new ArrayList<>();
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                if (grid[r][c] == 0) {
                    cells.add(r * SIZE + c);
                }
            }
        }
        return cells;
    }

    public int getMaxTile() {
        int max = 0;
        for (int[] row : grid) {
            for (int val : row) {
                max = Math.max(max, val);
            }
        }
        return max;
    }

    /**
     * Merge tiles leftward in-place. Returns score gained.
     */
    private static int mergeLeft(int[][] g) {
        int score = 0;
        for (int r = 0; r < SIZE; r++) {
            int[] merged = new int[SIZE];
            boolean[] justMerged = new boolean[SIZE];
            int pos = 0;
            for (int c = 0; c < SIZE; c++) {
                if (g[r][c] == 0) continue;
                if (pos > 0 && merged[pos - 1] == g[r][c] && !justMerged[pos - 1]) {
                    merged[pos - 1] *= 2;
                    score += merged[pos - 1];
                    justMerged[pos - 1] = true;
                } else {
                    merged[pos++] = g[r][c];
                }
            }
            g[r] = merged;
        }
        return score;
    }

    /**
     * Rotate grid so the target merge direction becomes LEFT.
     * LEFT: identity. RIGHT: flip horizontal. UP: transpose. DOWN: flip vertical + transpose.
     */
    static int[][] rotateForMerge(int[][] g, Direction dir) {
        int[][] result = new int[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                switch (dir) {
                    case LEFT:
                        result[r][c] = g[r][c];
                        break;
                    case RIGHT:
                        result[r][c] = g[r][SIZE - 1 - c];
                        break;
                    case UP:
                        result[r][c] = g[c][r];
                        break;
                    case DOWN:
                        result[r][c] = g[SIZE - 1 - c][r];
                        break;
                }
            }
        }
        return result;
    }

    /**
     * Inverse of rotateForMerge. Each direction's rotation is self-inverse
     * except DOWN which needs a different inverse.
     */
    static int[][] rotateBack(int[][] rotated, Direction dir) {
        int[][] result = new int[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) {
            for (int c = 0; c < SIZE; c++) {
                switch (dir) {
                    case LEFT:
                        result[r][c] = rotated[r][c];
                        break;
                    case RIGHT:
                        result[r][c] = rotated[r][SIZE - 1 - c];
                        break;
                    case UP:
                        result[r][c] = rotated[c][r];
                        break;
                    case DOWN:
                        result[r][c] = rotated[c][SIZE - 1 - r];
                        break;
                }
            }
        }
        return result;
    }

    @Override
    public String toString() {
        StringBuilder sb = new StringBuilder();
        for (int[] row : grid) {
            for (int val : row) {
                sb.append(String.format("%5d", val));
            }
            sb.append('\n');
        }
        return sb.toString();
    }
}
