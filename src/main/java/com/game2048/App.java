package com.game2048;

import com.game2048.ui.SwingUI;

import javax.swing.*;
import java.io.IOException;

public class App {
    public static void main(String[] args) {
        // --server mode: start HTTP simulation server
        for (int i = 0; i < args.length; i++) {
            if ("--server".equals(args[i])) {
                int port = 8765;
                if (i + 1 < args.length) {
                    try { port = Integer.parseInt(args[i + 1]); } catch (Exception ignored) {}
                }
                try {
                    SimulationServer.start(port);
                } catch (IOException e) {
                    System.err.println("Failed to start server: " + e.getMessage());
                    System.exit(1);
                }
                return;
            }
        }

        // GUI mode
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}
            SwingUI ui = new SwingUI();
            ui.setVisible(true);
        });
    }
}
