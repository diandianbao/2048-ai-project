package com.game2048.ui;

import com.game2048.core.Board;
import com.game2048.core.GameState;

public class ConsoleUI {

    private static final String ANSI_RESET = "[0m";
    private static final String ANSI_BOLD = "[1m";
    private static final String ANSI_CYAN = "[36m";
    private static final String ANSI_YELLOW = "[33m";
    private static final String ANSI_GREEN = "[32m";
    private static final String ANSI_RED = "[31m";

    private static final String[] TILE_COLORS = {
        "[90m",  // 0 - gray
        "[37m",  // 2 - white
        "[97m",  // 4 - bright white
        "[33m",  // 8 - yellow
        "[38;5;208m", // 16 - orange
        "[31m",  // 32 - red
        "[35m",  // 64 - magenta
        "[34m",  // 128 - blue
        "[36m",  // 256 - cyan
        "[32m",  // 512 - green
        "[95m",  // 1024 - bright magenta
        "[91m",  // 2048 - bright red
        "[93m",  // 4096 - bright yellow
        "[92m",  // 8192 - bright green
    };

    public static void clearScreen() {
        System.out.print("\033[H\033[2J");
        System.out.flush();
    }

    public static void render(GameState state) {
        clearScreen();
        System.out.println();
        System.out.println(ANSI_BOLD + ANSI_CYAN + "    2048 AI" + ANSI_RESET);
        System.out.println(ANSI_CYAN + "    " + "─".repeat(26) + ANSI_RESET);
        System.out.println();

        Board board = state.getBoard();
        StringBuilder sb = new StringBuilder();

        sb.append("    ┌");
        for (int c = 0; c < Board.SIZE; c++) {
            sb.append("──────");
            if (c < Board.SIZE - 1) sb.append("┬");
        }
        sb.append("┐\n");

        for (int r = 0; r < Board.SIZE; r++) {
            sb.append("    │");
            for (int c = 0; c < Board.SIZE; c++) {
                int val = board.getTile(r, c);
                String color = getTileColor(val);
                if (val == 0) {
                    sb.append("      ");
                } else {
                    sb.append(" ");
                    sb.append(color);
                    sb.append(String.format("%4d", val));
                    sb.append(ANSI_RESET);
                    sb.append(" ");
                }
                sb.append("│");
            }
            sb.append("\n");

            if (r < Board.SIZE - 1) {
                sb.append("    ├");
                for (int c = 0; c < Board.SIZE; c++) {
                    sb.append("──────");
                    if (c < Board.SIZE - 1) sb.append("┼");
                }
                sb.append("┤\n");
            }
        }

        sb.append("    └");
        for (int c = 0; c < Board.SIZE; c++) {
            sb.append("──────");
            if (c < Board.SIZE - 1) sb.append("┴");
        }
        sb.append("┘");

        System.out.println(sb.toString());
        System.out.println();
        System.out.printf(ANSI_YELLOW + "    分数: %d  |  步数: %d  |  最大: %d" + ANSI_RESET + "%n",
                state.getScore(), state.getMoveCount(), board.getMaxTile());
        System.out.println();

        if (state.isGameOver()) {
            System.out.println(ANSI_RED + ANSI_BOLD + "    游戏结束!" + ANSI_RESET);
            System.out.println();
        }
    }

    private static String getTileColor(int value) {
        if (value == 0) return TILE_COLORS[0];
        int idx = (int) (Math.log(value) / Math.log(2)); // 2->1, 4->2, 8->3, ...
        if (idx < TILE_COLORS.length) return TILE_COLORS[idx];
        return TILE_COLORS[TILE_COLORS.length - 1];
    }
}
