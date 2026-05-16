package com.game2048.log;

import com.game2048.core.Board;
import com.game2048.core.Direction;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

public class GameReplay {

    public static class Step {
        public final Direction direction;
        public final int tileRow;
        public final int tileCol;
        public final int tileValue;

        public Step(Direction direction, int tileRow, int tileCol, int tileValue) {
            this.direction = direction;
            this.tileRow = tileRow;
            this.tileCol = tileCol;
            this.tileValue = tileValue;
        }
    }

    private Board initialBoard;
    private final List<Step> steps = new ArrayList<>();
    private Board currentBoard;
    private int currentStepIndex;
    private int currentScore;

    public void load(File file) throws IOException {
        steps.clear();
        currentStepIndex = 0;
        currentScore = 0;

        try (BufferedReader reader = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                if (line.contains("\"init\"")) {
                    initialBoard = parseInitialBoard(line);
                    currentBoard = new Board(initialBoard);
                } else if (line.contains("\"dir\"")) {
                    steps.add(parseStep(line));
                }
            }
        }
    }

    public Board getInitialBoard() {
        return initialBoard;
    }

    public Board getCurrentBoard() {
        return currentBoard;
    }

    public int getCurrentStep() {
        return currentStepIndex;
    }

    public int getTotalSteps() {
        return steps.size();
    }

    public int getCurrentScore() {
        return currentScore;
    }

    public boolean hasNext() {
        return currentStepIndex < steps.size();
    }

    /**
     * Advance one step. Returns the board after the move.
     */
    public Board nextStep() {
        if (!hasNext()) return currentBoard;

        Step step = steps.get(currentStepIndex);
        currentScore += currentBoard.move(step.direction);
        currentBoard.placeTile(step.tileRow, step.tileCol, step.tileValue);
        currentStepIndex++;
        return currentBoard;
    }

    /**
     * Reset to the beginning.
     */
    public void reset() {
        if (initialBoard != null) {
            currentBoard = new Board(initialBoard);
        }
        currentStepIndex = 0;
        currentScore = 0;
    }

    private Board parseInitialBoard(String line) {
        Board board = new Board();
        // Clear the auto-generated tiles
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                board.setTile(r, c, 0);
            }
        }
        // Parse: {"init":[[0,0,2,0],[0,0,0,0],[0,0,0,0],[0,2,0,0]]}
        String arrStr = line.substring(line.indexOf("[[") + 1, line.lastIndexOf("]]") + 1);
        String[] rows = arrStr.split("\\],\\[");
        for (int r = 0; r < rows.length; r++) {
            String clean = rows[r].replace("[", "").replace("]", "");
            String[] vals = clean.split(",");
            for (int c = 0; c < vals.length; c++) {
                board.setTile(r, c, Integer.parseInt(vals[c].trim()));
            }
        }
        return board;
    }

    private Step parseStep(String line) {
        // {"dir":"DOWN","r":0,"c":2,"val":2}
        String dir = extractJsonValue(line, "dir");
        int r = Integer.parseInt(extractJsonValue(line, "r"));
        int c = Integer.parseInt(extractJsonValue(line, "c"));
        int val = Integer.parseInt(extractJsonValue(line, "val"));
        return new Step(Direction.valueOf(dir), r, c, val);
    }

    private String extractJsonValue(String json, String key) {
        String search = "\"" + key + "\":";
        int start = json.indexOf(search) + search.length();
        if (json.charAt(start) == '"') {
            start++;
            int end = json.indexOf('"', start);
            return json.substring(start, end);
        } else {
            int end = start;
            while (end < json.length() && json.charAt(end) != ',' && json.charAt(end) != '}') {
                end++;
            }
            return json.substring(start, end);
        }
    }
}
