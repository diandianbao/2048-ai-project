package com.game2048.log;

import com.game2048.core.Board;
import com.game2048.core.Direction;
import com.game2048.core.GameState;

import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class GameLogger implements AutoCloseable {

    private final File logFile;
    private final PrintWriter writer;

    public GameLogger() throws IOException {
        File logDir = new File("logs");
        if (!logDir.exists()) {
            logDir.mkdirs();
        }
        String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
        this.logFile = new File(logDir, "game_" + timestamp + ".log");
        this.writer = new PrintWriter(
            new OutputStreamWriter(new FileOutputStream(logFile), StandardCharsets.UTF_8));
    }

    public void logInitial(GameState state) {
        Board board = state.getBoard();
        StringBuilder sb = new StringBuilder("{\"init\":[");
        for (int r = 0; r < Board.SIZE; r++) {
            sb.append("[");
            for (int c = 0; c < Board.SIZE; c++) {
                sb.append(board.getTile(r, c));
                if (c < Board.SIZE - 1) sb.append(",");
            }
            sb.append("]");
            if (r < Board.SIZE - 1) sb.append(",");
        }
        sb.append("]}");
        writer.println(sb.toString());
        writer.flush();
    }

    public void logMove(Direction dir, int tileRow, int tileCol, int tileVal) {
        writer.printf("{\"dir\":\"%s\",\"r\":%d,\"c\":%d,\"val\":%d}%n",
            dir.name(), tileRow, tileCol, tileVal);
        writer.flush();
    }

    @Override
    public void close() {
        writer.close();
    }

    public File getLogFile() {
        return logFile;
    }
}
