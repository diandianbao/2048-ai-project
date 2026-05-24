package com.game2048.ai;

import com.game2048.core.Board;
import com.game2048.core.Direction;

import java.util.ArrayList;
import java.util.List;

/**
 * 64-bit bitboard for 2048. Each tile uses 4 bits storing log2(value).
 * 0 = empty, 1 = 2, 2 = 4, ..., 15 = 32768.
 *
 * Bit layout: row0 in bits 0-15, row1 in 16-31, row2 in 32-47, row3 in 48-63.
 * Within a row: col0 in bits 0-3, col1 in 4-7, col2 in 8-11, col3 in 12-15.
 *
 * ALL 64 bits are used for the board. Merge score is stored separately
 * via a ThreadLocal to avoid corrupting tile data.
 */
public class Bitboard {

    private static final long NYBBLE_MASK = 0xFL;
    private static final long ROW_MASK = 0xFFFFL;

    private static final ThreadLocal<Integer> LAST_MOVE_SCORE = new ThreadLocal<>();

    private Bitboard() {}

    // ── Conversion ────────────────────────────────────────────

    public static long fromBoard(Board board) {
        long bb = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int val = board.getTile(r, c);
                int log = val == 0 ? 0 : log2(val);
                bb |= ((long) log) << ((r * Board.SIZE + c) * 4);
            }
        }
        return bb;
    }

    public static Board toBoard(long bb) {
        Board board = new Board();
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                board.setTile(r, c, 0);
            }
        }
        for (int i = 0; i < Board.SIZE * Board.SIZE; i++) {
            int log = (int) ((bb >>> (i * 4)) & NYBBLE_MASK);
            if (log > 0) {
                board.setTile(i / Board.SIZE, i % Board.SIZE, 1 << log);
            }
        }
        return board;
    }

    // ── Tile access ───────────────────────────────────────────

    public static int getTile(long bb, int index) {
        return (int) ((bb >>> (index * 4)) & NYBBLE_MASK);
    }

    public static long setTile(long bb, int index, int logVal) {
        long mask = NYBBLE_MASK << (index * 4);
        return (bb & ~mask) | (((long) logVal) << (index * 4));
    }

    // ── Row access ────────────────────────────────────────────

    public static int getRow(long bb, int rowIdx) {
        return (int) ((bb >>> (rowIdx * 16)) & ROW_MASK);
    }

    public static long setRow(long bb, int rowIdx, int rowVal) {
        long mask = ROW_MASK << (rowIdx * 16);
        return (bb & ~mask) | (((long) rowVal) << (rowIdx * 16));
    }

    // ── Move ──────────────────────────────────────────────────

    /**
     * Execute a move. Returns the new board (score-free).
     * Use {@link #lastMoveScore()} to get the merge score for this move.
     */
    public static long move(long bb, Direction dir) {
        switch (dir) {
            case LEFT:  return moveLeft(bb);
            case RIGHT: return moveRight(bb);
            case UP:    return moveUp(bb);
            case DOWN:  return moveDown(bb);
            default:    return bb;
        }
    }

    /** Merge score from the most recent {@link #move} call on this thread. */
    public static int lastMoveScore() {
        Integer s = LAST_MOVE_SCORE.get();
        return s != null ? s : 0;
    }

    private static long moveLeft(long bb) {
        long result = 0;
        int totalScore = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            int row = getRow(bb, r);
            int packed = LookupTables.MOVE_LEFT[row];
            int newRow = packed & 0xFFFF;
            int score = packed >>> 16;
            result = setRow(result, r, newRow);
            totalScore += score;
        }
        LAST_MOVE_SCORE.set(totalScore);
        return result;
    }

    private static long moveRight(long bb) {
        long result = 0;
        int totalScore = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            int row = getRow(bb, r);
            int revRow = reverseRow(row);
            int packed = LookupTables.MOVE_LEFT[revRow];
            int newRow = reverseRow(packed & 0xFFFF);
            int score = packed >>> 16;
            result = setRow(result, r, newRow);
            totalScore += score;
        }
        LAST_MOVE_SCORE.set(totalScore);
        return result;
    }

    private static long moveUp(long bb) {
        long result = 0;
        int totalScore = 0;
        for (int c = 0; c < Board.SIZE; c++) {
            int col = extractCol(bb, c);
            int packed = LookupTables.MOVE_LEFT[col];
            int newCol = packed & 0xFFFF;
            int score = packed >>> 16;
            result = setCol(result, c, newCol);
            totalScore += score;
        }
        LAST_MOVE_SCORE.set(totalScore);
        return result;
    }

    private static long moveDown(long bb) {
        long result = 0;
        int totalScore = 0;
        for (int c = 0; c < Board.SIZE; c++) {
            int col = extractCol(bb, c);
            int revCol = reverseRow(col);
            int packed = LookupTables.MOVE_LEFT[revCol];
            int newCol = reverseRow(packed & 0xFFFF);
            int score = packed >>> 16;
            result = setCol(result, c, newCol);
            totalScore += score;
        }
        LAST_MOVE_SCORE.set(totalScore);
        return result;
    }

    // ── Row/Col helpers ───────────────────────────────────────

    private static int reverseRow(int row) {
        int r = 0;
        r |= ((row & 0xF) << 12);
        r |= ((row >> 4) & 0xF) << 8;
        r |= ((row >> 8) & 0xF) << 4;
        r |= ((row >> 12) & 0xF);
        return r;
    }

    private static int extractCol(long bb, int col) {
        int colVal = 0;
        for (int r = 0; r < Board.SIZE; r++) {
            int tile = getTile(bb, r * Board.SIZE + col);
            colVal |= tile << (r * 4);
        }
        return colVal;
    }

    private static long setCol(long bb, int col, int colVal) {
        long result = bb;
        for (int r = 0; r < Board.SIZE; r++) {
            int tile = (colVal >>> (r * 4)) & 0xF;
            result = setTile(result, r * Board.SIZE + col, tile);
        }
        return result;
    }

    // ── Empty cells ───────────────────────────────────────────

    public static int countEmpty(long bb) {
        int count = 0;
        for (int i = 0; i < Board.SIZE * Board.SIZE; i++) {
            if (((bb >>> (i * 4)) & NYBBLE_MASK) == 0) count++;
        }
        return count;
    }

    public static List<Integer> getEmptyCells(long bb) {
        List<Integer> cells = new ArrayList<>();
        for (int i = 0; i < Board.SIZE * Board.SIZE; i++) {
            if (((bb >>> (i * 4)) & NYBBLE_MASK) == 0) {
                cells.add(i);
            }
        }
        return cells;
    }

    public static long placeTile(long bb, int cellIdx, int logVal) {
        return setTile(bb, cellIdx, logVal);
    }

    // ── Game state ────────────────────────────────────────────

    public static boolean canMove(long bb) {
        for (Direction dir : Direction.values()) {
            long moved = move(bb, dir);
            if (moved != bb) return true;
        }
        return false;
    }

    public static int getMaxTile(long bb) {
        int max = 0;
        for (int i = 0; i < Board.SIZE * Board.SIZE; i++) {
            int log = (int) ((bb >>> (i * 4)) & NYBBLE_MASK);
            if (log > max) max = log;
        }
        return max == 0 ? 0 : (1 << max);
    }

    // ── Utility ───────────────────────────────────────────────

    private static int log2(int val) {
        return 31 - Integer.numberOfLeadingZeros(val);
    }
}
