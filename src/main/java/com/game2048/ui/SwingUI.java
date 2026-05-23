package com.game2048.ui;

import com.game2048.ai.ExpectimaxAI;
import com.game2048.core.Board;
import com.game2048.core.Direction;
import com.game2048.core.GameState;
import com.game2048.log.GameLogger;
import com.game2048.log.GameReplay;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.util.Map;

public class SwingUI extends JFrame {

    private enum Mode { GAME, REPLAY }

    private static final int TILE_SIZE = 120;
    private static final int GAP = 10;
    private static final int BOARD_PADDING = 15;

    private static final Color BG_COLOR = new Color(0xBBADA0);
    private static final Color EMPTY_COLOR = new Color(0xCDC1B4);
    private static final Color DARK_TEXT = new Color(0x776E65);
    private static final Color LIGHT_TEXT = new Color(0xF9F6F2);

    private static final Map<Integer, Color> TILE_COLORS = Map.ofEntries(
        Map.entry(0, new Color(0xCDC1B4)),
        Map.entry(2, new Color(0xEEE4DA)),
        Map.entry(4, new Color(0xEDE0C8)),
        Map.entry(8, new Color(0xF2B179)),
        Map.entry(16, new Color(0xF59563)),
        Map.entry(32, new Color(0xF67C5F)),
        Map.entry(64, new Color(0xF65E3B)),
        Map.entry(128, new Color(0xEDCF72)),
        Map.entry(256, new Color(0xEDCC61)),
        Map.entry(512, new Color(0xEDC850)),
        Map.entry(1024, new Color(0xEDC53F)),
        Map.entry(2048, new Color(0xEDC22E)),
        Map.entry(4096, new Color(0x3C3A32)),
        Map.entry(8192, new Color(0x3C3A32))
    );

    private Mode mode = Mode.GAME;
    private GameState state;
    private GameReplay replay;
    private ExpectimaxAI ai;
    private GameLogger logger;

    private final JLabel[][] tileLabels = new JLabel[Board.SIZE][Board.SIZE];
    private final JPanel[][] tilePanels = new JPanel[Board.SIZE][Board.SIZE];
    private final JLabel scoreLabel = new JLabel("0", SwingConstants.CENTER);
    private final JLabel movesLabel = new JLabel("0", SwingConstants.CENTER);
    private final JLabel maxLabel = new JLabel("2", SwingConstants.CENTER);
    private final JButton autoPlayBtn = new JButton("自动播放");
    private JSpinner delaySpinner;

    private JPanel controlWrapper;
    // Game mode controls (wrapped in panel for show/hide)
    private JPanel gameControlPanel;
    // Replay mode controls (wrapped in panel for show/hide)
    private JPanel replayControlPanel;
    private JSpinner replayDelaySpinner;

    private Timer autoTimer;
    private boolean autoPlaying = false;
    private volatile boolean aiComputing = false;
    private boolean gameOverShown = false;

    public SwingUI() {
        this.state = new GameState();
        this.ai = new ExpectimaxAI();

        setTitle("2048 AI");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setResizable(false);

        JPanel mainPanel = new JPanel(new BorderLayout(10, 10));
        mainPanel.setBackground(BG_COLOR);
        mainPanel.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));

        mainPanel.add(createInfoPanel(), BorderLayout.NORTH);
        mainPanel.add(createBoardPanel(), BorderLayout.CENTER);
        mainPanel.add(createControlPanel(), BorderLayout.SOUTH);

        setContentPane(mainPanel);
        pack();
        setLocationRelativeTo(null);

        addKeyListener(new KeyAdapter() {
            @Override
            public void keyPressed(KeyEvent e) {
                handleKeyPress(e);
            }
        });
        setFocusable(true);

        startNewLogger();
        refreshBoard();
    }

    // ── Info Panel ────────────────────────────────────────────

    private JPanel createInfoPanel() {
        JPanel panel = new JPanel(new GridLayout(1, 6, 10, 0));
        panel.setBackground(BG_COLOR);
        panel.setBorder(BorderFactory.createEmptyBorder(5, 20, 5, 20));
        panel.add(makeStatBox("分数", scoreLabel));
        panel.add(makeStatBox("步数", movesLabel));
        panel.add(makeStatBox("最大", maxLabel));
        return panel;
    }

    private JPanel makeStatBox(String title, JLabel valueLabel) {
        JPanel box = new JPanel(new BorderLayout());
        box.setBackground(new Color(0xBBADA0));
        JLabel titleLabel = new JLabel(title, SwingConstants.CENTER);
        titleLabel.setFont(new Font("SansSerif", Font.BOLD, 12));
        titleLabel.setForeground(new Color(0xEEE4DA));
        valueLabel.setFont(new Font("SansSerif", Font.BOLD, 22));
        valueLabel.setForeground(Color.WHITE);
        box.add(titleLabel, BorderLayout.NORTH);
        box.add(valueLabel, BorderLayout.CENTER);
        return box;
    }

    // ── Board Panel ───────────────────────────────────────────

    private JPanel createBoardPanel() {
        JPanel boardPanel = new JPanel(new GridLayout(Board.SIZE, Board.SIZE, GAP, GAP));
        boardPanel.setBackground(BG_COLOR);
        boardPanel.setBorder(BorderFactory.createEmptyBorder(
            BOARD_PADDING, BOARD_PADDING, BOARD_PADDING, BOARD_PADDING));
        boardPanel.setPreferredSize(new Dimension(
            Board.SIZE * TILE_SIZE + (Board.SIZE + 1) * GAP,
            Board.SIZE * TILE_SIZE + (Board.SIZE + 1) * GAP
        ));

        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                JPanel tilePanel = new JPanel(new BorderLayout());
                tilePanel.setPreferredSize(new Dimension(TILE_SIZE, TILE_SIZE));
                tilePanel.setBackground(EMPTY_COLOR);

                JLabel label = new JLabel("", SwingConstants.CENTER);
                label.setFont(new Font("SansSerif", Font.BOLD, 36));
                label.setForeground(DARK_TEXT);
                tilePanel.add(label, BorderLayout.CENTER);

                tilePanels[r][c] = tilePanel;
                tileLabels[r][c] = label;
                boardPanel.add(tilePanel);
            }
        }
        return boardPanel;
    }

    // ── Control Panel ─────────────────────────────────────────

    private JPanel createControlPanel() {
        controlWrapper = new JPanel(new BorderLayout());
        controlWrapper.setBackground(BG_COLOR);

        gameControlPanel = buildGameControls();
        replayControlPanel = buildReplayControls();

        controlWrapper.add(gameControlPanel, BorderLayout.CENTER);
        return controlWrapper;
    }

    private JPanel buildGameControls() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        panel.setBackground(BG_COLOR);

        JButton resetBtn = new JButton("重置");
        JButton aiMoveBtn = new JButton("AI 一步");
        JButton playBtn = new JButton("播放");

        styleButton(resetBtn);
        styleButton(aiMoveBtn);
        styleButton(autoPlayBtn);
        styleButton(playBtn);

        resetBtn.addActionListener(e -> resetGame());
        aiMoveBtn.addActionListener(e -> aiMove());
        autoPlayBtn.addActionListener(e -> toggleAutoPlay());
        playBtn.addActionListener(e -> startReplay());

        delaySpinner = new JSpinner(new SpinnerNumberModel(80, 10, 1000, 10));
        delaySpinner.addChangeListener(e -> {
            if (autoTimer != null) {
                autoTimer.setDelay((int) delaySpinner.getValue());
            }
        });

        JLabel delayLabel = new JLabel("延迟(ms):");
        delayLabel.setForeground(Color.WHITE);
        delayLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        delaySpinner.setPreferredSize(new Dimension(65, 28));

        panel.add(resetBtn);
        panel.add(aiMoveBtn);
        panel.add(autoPlayBtn);
        panel.add(playBtn);
        panel.add(delayLabel);
        panel.add(delaySpinner);

        return panel;
    }

    private JPanel buildReplayControls() {
        JPanel panel = new JPanel(new FlowLayout(FlowLayout.CENTER, 15, 10));
        panel.setBackground(BG_COLOR);

        JButton nextBtn = new JButton("下一步");
        JButton replayAutoBtn = new JButton("自动播放");
        JButton stopBtn = new JButton("退出播放");

        styleButton(nextBtn);
        styleButton(replayAutoBtn);
        styleButton(stopBtn);

        nextBtn.addActionListener(e -> replayNext());
        replayAutoBtn.addActionListener(e -> toggleReplayAuto(replayAutoBtn));
        stopBtn.addActionListener(e -> stopReplay());

        replayDelaySpinner = new JSpinner(new SpinnerNumberModel(300, 50, 2000, 50));
        replayDelaySpinner.addChangeListener(e -> {
            if (autoTimer != null) {
                autoTimer.setDelay((int) replayDelaySpinner.getValue());
            }
        });

        JLabel intervalLabel = new JLabel("播放间隔(ms):");
        intervalLabel.setForeground(Color.WHITE);
        intervalLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        replayDelaySpinner.setPreferredSize(new Dimension(70, 28));

        panel.add(nextBtn);
        panel.add(replayAutoBtn);
        panel.add(stopBtn);
        panel.add(intervalLabel);
        panel.add(replayDelaySpinner);

        return panel;
    }

    private void styleButton(JButton btn) {
        btn.setFont(new Font("SansSerif", Font.BOLD, 13));
        btn.setBackground(new Color(0x8F7A66));
        btn.setForeground(Color.WHITE);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setPreferredSize(new Dimension(90, 32));
    }

    // ── Mode Switching ────────────────────────────────────────

    private void switchToMode(Mode newMode) {
        if (this.mode == newMode) return;
        this.mode = newMode;

        controlWrapper.removeAll();

        if (newMode == Mode.GAME) {
            controlWrapper.add(gameControlPanel, BorderLayout.CENTER);
        } else {
            stopAutoPlay();
            controlWrapper.add(replayControlPanel, BorderLayout.CENTER);
        }
        controlWrapper.revalidate();
        controlWrapper.repaint();
    }

    // ── Logger ────────────────────────────────────────────────

    private void startNewLogger() {
        closeLogger();
        try {
            logger = new GameLogger();
            logger.logInitial(state);
        } catch (IOException e) {
            logger = null;
        }
    }

    private void closeLogger() {
        if (logger != null) {
            logger.close();
            logger = null;
        }
    }

    private void logMoveIfRecording(GameState.MoveRecord record) {
        if (logger != null && record.changed) {
            logger.logMove(record.direction, record.tileRow, record.tileCol, record.tileValue);
        }
    }

    // ── Input Handling ────────────────────────────────────────

    private void handleKeyPress(KeyEvent e) {
        if (mode != Mode.GAME || state.isGameOver() || autoPlaying) return;

        Direction dir = keyToDirection(e.getKeyCode());
        if (dir != null) {
            executeMove(dir);
        }
    }

    private Direction keyToDirection(int keyCode) {
        switch (keyCode) {
            case KeyEvent.VK_UP:    return Direction.UP;
            case KeyEvent.VK_DOWN:  return Direction.DOWN;
            case KeyEvent.VK_LEFT:  return Direction.LEFT;
            case KeyEvent.VK_RIGHT: return Direction.RIGHT;
            default: return null;
        }
    }

    // ── Game Actions ──────────────────────────────────────────

    private void executeMove(Direction dir) {
        GameState.MoveRecord record = state.makeMove(dir);
        if (record.changed) {
            logMoveIfRecording(record);
            refreshBoard();
            checkGameOver();
        }
    }

    private void aiMove() {
        if (mode != Mode.GAME || state.isGameOver()) return;

        new SwingWorker<Direction, Void>() {
            @Override
            protected Direction doInBackground() {
                return ai.getBestMove(state.getBoard(), state.getScore());
            }

            @Override
            protected void done() {
                try {
                    executeMove(get());
                } catch (Exception ignored) {}
            }
        }.execute();
    }

    private void resetGame() {
        stopAutoPlay();
        closeLogger();
        state = new GameState();
        ai = new ExpectimaxAI();
        startNewLogger();
        gameOverShown = false;
        refreshBoard();
    }

    private void checkGameOver() {
        if (!gameOverShown && state.isGameOver()) {
            gameOverShown = true;
            int finalScore = state.getScore();
            if (logger != null) {
                logger.closeWithScore(finalScore);
                logger = null;
            }
            String msg = String.format("游戏结束!\n\n最终分数: %d\n步数: %d\n最大方块: %d",
                finalScore, state.getMoveCount(), state.getBoard().getMaxTile());
            JOptionPane.showMessageDialog(this, msg, "游戏结束", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    // ── Auto Play (Game) ──────────────────────────────────────

    private void toggleAutoPlay() {
        if (autoPlaying) stopAutoPlay();
        else startAutoPlay();
    }

    private void startAutoPlay() {
        if (state.isGameOver()) {
            closeLogger();
            state = new GameState();
            startNewLogger();
            gameOverShown = false;
            refreshBoard();
        }
        autoPlaying = true;
        autoPlayBtn.setText("停止");
        int delay = (int) delaySpinner.getValue();
        autoTimer = new Timer(delay, e -> {
            if (state.isGameOver()) {
                stopAutoPlay();
                checkGameOver();
                return;
            }
            if (aiComputing) return;
            aiComputing = true;
            new SwingWorker<Direction, Void>() {
                @Override
                protected Direction doInBackground() {
                    return ai.getBestMove(state.getBoard(), state.getScore());
                }
                @Override
                protected void done() {
                    try {
                        executeMove(get());
                        if (state.isGameOver()) {
                            stopAutoPlay();
                        }
                    } catch (Exception ignored) {
                    } finally {
                        aiComputing = false;
                    }
                }
            }.execute();
        });
        autoTimer.start();
    }

    private void stopAutoPlay() {
        autoPlaying = false;
        autoPlayBtn.setText("自动播放");
        if (autoTimer != null) {
            autoTimer.stop();
            autoTimer = null;
        }
    }

    // ── Replay ────────────────────────────────────────────────

    private void startReplay() {
        JFileChooser chooser = new JFileChooser(new File("logs"));
        chooser.setDialogTitle("选择回放日志文件");
        chooser.setFileFilter(new javax.swing.filechooser.FileFilter() {
            @Override
            public boolean accept(File f) {
                return f.isDirectory() || f.getName().endsWith(".log");
            }
            @Override
            public String getDescription() {
                return "日志文件 (*.log)";
            }
        });

        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) return;

        File logFile = chooser.getSelectedFile();
        replay = new GameReplay();
        try {
            replay.load(logFile);
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "无法读取日志文件: " + e.getMessage(),
                "错误", JOptionPane.ERROR_MESSAGE);
            return;
        }

        if (replay.getTotalSteps() == 0) {
            JOptionPane.showMessageDialog(this, "日志文件为空", "提示", JOptionPane.WARNING_MESSAGE);
            return;
        }

        switchToMode(Mode.REPLAY);
        refreshReplayBoard();
    }

    private void replayNext() {
        if (replay == null || !replay.hasNext()) {
            JOptionPane.showMessageDialog(this, "回放已结束", "提示", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        replay.nextStep();
        refreshReplayBoard();
    }

    private void toggleReplayAuto(JButton btn) {
        if (autoTimer != null) {
            // Stop replay auto
            autoTimer.stop();
            autoTimer = null;
            btn.setText("自动播放");
        } else {
            // Start replay auto
            btn.setText("暂停");
            int delay = (int) replayDelaySpinner.getValue();
            autoTimer = new Timer(delay, e -> {
                if (replay == null || !replay.hasNext()) {
                    autoTimer.stop();
                    autoTimer = null;
                    btn.setText("自动播放");
                    JOptionPane.showMessageDialog(this, "回放已结束", "提示", JOptionPane.INFORMATION_MESSAGE);
                    return;
                }
                replay.nextStep();
                refreshReplayBoard();
            });
            autoTimer.start();
        }
    }

    private void stopReplay() {
        if (autoTimer != null) {
            autoTimer.stop();
            autoTimer = null;
        }
        replay = null;
        closeLogger();
        state = new GameState();
        ai = new ExpectimaxAI();
        startNewLogger();
        gameOverShown = false;
        switchToMode(Mode.GAME);
        refreshBoard();
    }

    private void refreshReplayBoard() {
        Board board = replay.getCurrentBoard();
        renderBoard(board);
        scoreLabel.setText(String.valueOf(replay.getCurrentScore()));
        movesLabel.setText(replay.getCurrentStep() + "/" + replay.getTotalSteps());
        maxLabel.setText(String.valueOf(board.getMaxTile()));
    }

    // ── Board Rendering ───────────────────────────────────────

    private void refreshBoard() {
        renderBoard(state.getBoard());
        scoreLabel.setText(String.valueOf(state.getScore()));
        movesLabel.setText(String.valueOf(state.getMoveCount()));
        maxLabel.setText(String.valueOf(state.getBoard().getMaxTile()));
    }

    private void renderBoard(Board board) {
        for (int r = 0; r < Board.SIZE; r++) {
            for (int c = 0; c < Board.SIZE; c++) {
                int val = board.getTile(r, c);
                JLabel label = tileLabels[r][c];
                JPanel panel = tilePanels[r][c];

                if (val == 0) {
                    label.setText("");
                } else {
                    label.setText(String.valueOf(val));
                    label.setFont(new Font("SansSerif", Font.BOLD, val >= 1024 ? 28 : 36));
                }

                Color bg = TILE_COLORS.getOrDefault(val, new Color(0x3C3A32));
                panel.setBackground(bg);
                label.setForeground(val <= 4 ? DARK_TEXT : LIGHT_TEXT);
            }
        }
    }
}
