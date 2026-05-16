package com.game2048;

import com.game2048.ui.SwingUI;

import javax.swing.*;

public class App {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
            } catch (Exception ignored) {}
            SwingUI ui = new SwingUI();
            ui.setVisible(true);
        });
    }
}
