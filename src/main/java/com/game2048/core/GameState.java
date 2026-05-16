package com.game2048.core;

public class GameState {

    public static class MoveRecord {
        public Direction direction;
        public int tileRow;
        public int tileCol;
        public int tileValue;
        public boolean changed;

        public MoveRecord(Direction dir) {
            this.direction = dir;
        }
    }

    private final Board board;
    private int score;
    private boolean gameOver;
    private int moveCount;

    public GameState() {
        this.board = new Board();
        this.score = 0;
        this.gameOver = false;
        this.moveCount = 0;
    }

    private GameState(Board board, int score, boolean gameOver, int moveCount) {
        this.board = board;
        this.score = score;
        this.gameOver = gameOver;
        this.moveCount = moveCount;
    }

    public Board getBoard() {
        return board;
    }

    public int getScore() {
        return score;
    }

    public boolean isGameOver() {
        return gameOver;
    }

    public int getMoveCount() {
        return moveCount;
    }

    /**
     * Execute a move. Returns a MoveRecord containing the direction,
     * the random tile placed, and whether the board changed.
     */
    public MoveRecord makeMove(Direction dir) {
        MoveRecord record = new MoveRecord(dir);

        if (gameOver) return record;

        Board copyBefore = new Board(board);
        int gained = board.move(dir);

        if (boardChanged(copyBefore, board)) {
            score += gained;
            moveCount++;
            int[] tile = board.addRandomTile();
            if (tile != null) {
                record.tileRow = tile[0];
                record.tileCol = tile[1];
                record.tileValue = tile[2];
            }
            record.changed = true;

            if (!board.canMove()) {
                gameOver = true;
            }
        }

        return record;
    }

    public GameState clone() {
        return new GameState(new Board(board), score, gameOver, moveCount);
    }

    private boolean boardChanged(Board before, Board after) {
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                if (before.getTile(r, c) != after.getTile(r, c)) return true;
            }
        }
        return false;
    }
}
