package checkers.gui;

import checkers.bot.Bot;
import checkers.bot.Bots;
import checkers.game.Game;
import checkers.io.GameStorage;
import checkers.io.JournalFile;
import checkers.model.Color;
import checkers.model.GameEvent;
import checkers.model.Move;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Result;
import checkers.model.Square;
import checkers.model.EndReason;
import checkers.rules.RuleSets;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JProgressBar;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.KeyStroke;
import javax.swing.SwingConstants;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.filechooser.FileNameExtensionFilter;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.Toolkit;
import java.awt.event.KeyEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;

/**
 * Главное окно. Выступает контроллером: слушает клики по доске, вызывает {@link Game}
 * и перерисовывает панели. Правила здесь не дублируются: допустимые ходы берутся из
 * {@link Game#legalMoves()}. Ход бота считается в фоновом потоке ({@link SwingWorker}),
 * чтобы окно не зависало; состояние партии меняется только в потоке интерфейса.
 */
public final class MainWindow extends JFrame {
    private static final int MIN_THINK_MS = 350;

    private final BoardPanel boardPanel;
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel detailLabel = new JLabel(" ");
    private final JLabel infoLabel = new JLabel(" ");
    private final JLabel whiteCount = new JLabel();
    private final JLabel blackCount = new JLabel();
    private final JProgressBar thinkingBar = new JProgressBar();
    private final JLabel messageLabel = new JLabel(" ");
    private final DefaultTableModel movesModel = new DefaultTableModel(new Object[]{"№", "Белые", "Чёрные"}, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable movesTable = new JTable(movesModel);
    private final JButton undoButton = new JButton("Отмена хода");
    private final JButton pauseButton = new JButton("Пауза");
    private final JButton flipButton = new JButton("Повернуть");

    private final Map<Color, Bot> bots = new EnumMap<>(Color.class);
    private NewGameDialog.Settings settings;
    private Game game;
    private Square selected;
    private boolean thinking;
    private boolean paused;
    private int generation;
    private String message = "";
    private File lastDirectory;

    /** Создаёт окно и сразу начинает партию: человек за белых против Minimax. */
    public MainWindow() {
        super("Шашки");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        settings = new NewGameDialog.Settings("russian", "human", "minimax", 4, 1);
        game = new Game(RuleSets.byName(settings.rules()), settings.seed());
        boardPanel = new BoardPanel(game.position());
        boardPanel.setListener(this::onSquareClicked);

        setJMenuBar(buildMenu());
        add(boardPanel, BorderLayout.CENTER);
        add(buildSidePanel(), BorderLayout.EAST);
        pack();
        setMinimumSize(new Dimension(960, 700));
        setLocationRelativeTo(null);

        installBots();
        refresh();
        scheduleBot();
    }

    // ---------- построение интерфейса ----------

    private JMenuBar buildMenu() {
        int mask = Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx();
        JMenu gameMenu = new JMenu("Партия");
        gameMenu.add(item("Новая партия…", KeyStroke.getKeyStroke(KeyEvent.VK_N, mask), this::newGame));
        gameMenu.addSeparator();
        gameMenu.add(item("Сохранить…", KeyStroke.getKeyStroke(KeyEvent.VK_S, mask), this::saveGame));
        gameMenu.add(item("Загрузить…", KeyStroke.getKeyStroke(KeyEvent.VK_O, mask), this::loadGame));
        gameMenu.add(item("Записать журнал…", null, this::writeJournal));
        gameMenu.addSeparator();
        gameMenu.add(item("Отменить ход", KeyStroke.getKeyStroke(KeyEvent.VK_Z, mask), this::undo));
        gameMenu.addSeparator();
        gameMenu.add(item("Выход", null, () -> System.exit(0)));
        JMenu viewMenu = new JMenu("Вид");
        viewMenu.add(item("Повернуть доску", KeyStroke.getKeyStroke(KeyEvent.VK_F, mask), this::flip));
        JMenuBar bar = new JMenuBar();
        bar.add(gameMenu);
        bar.add(viewMenu);
        return bar;
    }

    private static JMenuItem item(String title, KeyStroke key, Runnable action) {
        JMenuItem item = new JMenuItem(title);
        if (key != null) {
            item.setAccelerator(key);
        }
        item.addActionListener(e -> action.run());
        return item;
    }

    private JPanel buildSidePanel() {
        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 20f));
        statusLabel.setIconTextGap(10);
        detailLabel.setForeground(java.awt.Color.GRAY);
        infoLabel.setForeground(java.awt.Color.GRAY);
        infoLabel.setFont(infoLabel.getFont().deriveFont(12f));
        whiteCount.setIconTextGap(8);
        blackCount.setIconTextGap(8);
        thinkingBar.setIndeterminate(true);
        thinkingBar.setVisible(false);
        thinkingBar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 8));

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
        for (JLabel label : new JLabel[]{statusLabel, detailLabel, infoLabel, whiteCount, blackCount}) {
            label.setAlignmentX(LEFT_ALIGNMENT);
            header.add(label);
            header.add(Box.createVerticalStrut(label == statusLabel ? 2 : 6));
        }
        thinkingBar.setAlignmentX(LEFT_ALIGNMENT);
        header.add(thinkingBar);

        movesTable.setRowHeight(24);
        movesTable.setShowGrid(false);
        movesTable.setFillsViewportHeight(true);
        movesTable.setFocusable(false);
        movesTable.setRowSelectionAllowed(false);
        DefaultTableCellRenderer center = new DefaultTableCellRenderer();
        center.setHorizontalAlignment(SwingConstants.CENTER);
        movesTable.setDefaultRenderer(Object.class, center);
        movesTable.getColumnModel().getColumn(0).setMaxWidth(44);
        JScrollPane scroll = new JScrollPane(movesTable);
        scroll.setBorder(BorderFactory.createTitledBorder("Ходы"));

        undoButton.addActionListener(e -> undo());
        pauseButton.addActionListener(e -> togglePause());
        flipButton.addActionListener(e -> flip());
        JPanel buttons = new JPanel(new GridLayout(1, 3, 6, 0));
        buttons.add(undoButton);
        buttons.add(pauseButton);
        buttons.add(flipButton);
        messageLabel.setAlignmentX(LEFT_ALIGNMENT);
        messageLabel.setBorder(BorderFactory.createEmptyBorder(8, 2, 0, 2));
        messageLabel.setPreferredSize(new Dimension(10, 44));
        messageLabel.setVerticalAlignment(SwingConstants.TOP);
        JPanel bottom = new JPanel(new BorderLayout());
        bottom.add(buttons, BorderLayout.NORTH);
        bottom.add(messageLabel, BorderLayout.CENTER);

        JPanel side = new JPanel(new BorderLayout());
        side.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        side.setPreferredSize(new Dimension(380, 660));
        side.add(header, BorderLayout.NORTH);
        side.add(scroll, BorderLayout.CENTER);
        side.add(bottom, BorderLayout.SOUTH);
        return side;
    }

    // ---------- управление партией ----------

    private void installBots() {
        bots.clear();
        if (!settings.white().equals("human")) {
            bots.put(Color.WHITE, Bots.create(settings.white(), settings.depth(), settings.threads()));
        }
        if (!settings.black().equals("human")) {
            bots.put(Color.BLACK, Bots.create(settings.black(), settings.depth(), settings.threads()));
        }
    }

    /** Переходит к другой партии: всё, что относится к прежней (в том числе думающий бот), теряет силу. */
    private void adopt(Game next, String note) {
        generation++;
        thinking = false;
        paused = false;
        selected = null;
        game = next;
        message = note;
        refresh();
        scheduleBot();
    }

    private void newGame() {
        NewGameDialog.ask(this, settings).ifPresent(chosen -> {
            try {
                Game next = new Game(RuleSets.byName(chosen.rules()), chosen.seed());
                settings = chosen;
                installBots();
                adopt(next, "");
            } catch (IllegalArgumentException e) {
                error(e);
            }
        });
    }

    private boolean humanTurn() {
        return !game.isOver() && !thinking && !bots.containsKey(game.sideToMove());
    }

    private void onSquareClicked(Square square) {
        if (!humanTurn()) {
            return;
        }
        List<Move> legal = game.legalMoves();
        if (selected != null) {
            List<Move> candidates = legal.stream()
                    .filter(m -> m.from().equals(selected) && m.to().equals(square))
                    .toList();
            if (!candidates.isEmpty()) {
                Move move = candidates.size() == 1 ? candidates.get(0) : askVariant(candidates);
                if (move != null) {
                    applyMove(move);
                }
                return;
            }
        }
        boolean canMove = legal.stream().anyMatch(m -> m.from().equals(square));
        selected = canMove && !square.equals(selected) ? square : null;
        refresh();
    }

    /** Несколько цепочек взятия приходят в одну клетку: даём выбрать путь. */
    private Move askVariant(List<Move> candidates) {
        String[] options = candidates.stream().map(Move::notation).toArray(String[]::new);
        Object choice = JOptionPane.showInputDialog(this, "В эту клетку ведёт несколько вариантов взятия.\nВыберите путь:",
                "Выбор хода", JOptionPane.QUESTION_MESSAGE, null, options, options[0]);
        if (choice == null) {
            return null;
        }
        for (int i = 0; i < options.length; i++) {
            if (options[i].equals(choice)) {
                return candidates.get(i);
            }
        }
        return null;
    }

    private void applyMove(Move move) {
        List<GameEvent> events = game.play(move);
        selected = null;
        message = describe(events);
        refresh();
        scheduleBot();
    }

    private void scheduleBot() {
        if (game.isOver() || thinking || paused) {
            return;
        }
        Bot bot = bots.get(game.sideToMove());
        if (bot == null) {
            return;
        }
        thinking = true;
        int myGeneration = generation;
        Game target = game;
        refresh();
        new SwingWorker<Move, Void>() {
            @Override
            protected Move doInBackground() throws Exception {
                long started = System.nanoTime();
                Move move = bot.choose(target);
                long spent = (System.nanoTime() - started) / 1_000_000;
                if (spent < MIN_THINK_MS) {
                    Thread.sleep(MIN_THINK_MS - spent);
                }
                return move;
            }

            @Override
            protected void done() {
                if (myGeneration != generation) {
                    return; // пока бот думал, началась другая партия
                }
                thinking = false;
                try {
                    applyMove(get());
                } catch (ExecutionException e) {
                    paused = true;
                    refresh();
                    error(e.getCause() == null ? e : e.getCause());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void undo() {
        if (thinking || game.journal().isEmpty()) {
            return;
        }
        boolean anyHuman = bots.size() < Color.values().length;
        List<GameEvent> events = new ArrayList<>();
        do {
            events.addAll(game.undo());
        } while (anyHuman && !game.journal().isEmpty() && bots.containsKey(game.sideToMove()));
        if (!anyHuman) {
            paused = true; // два бота: иначе следующий ход тут же вернёт всё обратно
        }
        selected = null;
        message = events.size() == 1 && events.get(0) instanceof GameEvent.MoveUndone u
                ? "Отменён ход " + u.move()
                : "Отменено ходов: " + events.size();
        refresh();
        scheduleBot();
    }

    private void togglePause() {
        paused = !paused;
        refresh();
        scheduleBot();
    }

    private void flip() {
        boardPanel.setFlipped(!boardPanel.isFlipped());
    }

    // ---------- файлы ----------

    private void saveGame() {
        File file = chooseFile(true, "Партия (*.json)", "json", "checkers.json");
        if (file == null) {
            return;
        }
        try {
            GameStorage.save(game, file.toPath());
            message = "Партия сохранена: " + file.getName();
            refresh();
        } catch (IOException | RuntimeException e) {
            error(e);
        }
    }

    private void loadGame() {
        File file = chooseFile(false, "Партия (*.json)", "json", null);
        if (file == null) {
            return;
        }
        try {
            adopt(GameStorage.load(file.toPath()), "Партия загружена: " + file.getName());
        } catch (IOException | RuntimeException e) {
            error(e);
        }
    }

    private void writeJournal() {
        File file = chooseFile(true, "Журнал (*.txt)", "txt", "journal.txt");
        if (file == null) {
            return;
        }
        try {
            JournalFile.write(game, Path.of(file.getPath()));
            message = "Журнал записан: " + file.getName();
            refresh();
        } catch (IOException | RuntimeException e) {
            error(e);
        }
    }

    private File chooseFile(boolean save, String description, String extension, String suggestedName) {
        JFileChooser chooser = new JFileChooser(lastDirectory);
        chooser.setFileFilter(new FileNameExtensionFilter(description, extension));
        if (suggestedName != null) {
            chooser.setSelectedFile(new File(suggestedName));
        }
        int answer = save ? chooser.showSaveDialog(this) : chooser.showOpenDialog(this);
        if (answer != JFileChooser.APPROVE_OPTION) {
            return null;
        }
        File file = chooser.getSelectedFile();
        lastDirectory = file.getParentFile();
        if (save && !file.getName().toLowerCase().endsWith("." + extension)) {
            file = new File(file.getPath() + "." + extension);
        }
        return file;
    }

    private void error(Throwable e) {
        JOptionPane.showMessageDialog(this, e.getMessage() == null ? e.toString() : e.getMessage(),
                "Ошибка", JOptionPane.ERROR_MESSAGE);
    }

    // ---------- отображение ----------

    private void refresh() {
        Position position = game.position();
        boolean human = humanTurn();
        List<Move> hints = selected == null ? List.of()
                : game.legalMoves().stream().filter(m -> m.from().equals(selected)).toList();
        Set<Square> movable = human
                ? game.legalMoves().stream().map(Move::from).collect(Collectors.toSet())
                : Set.of();
        boardPanel.update(position, game.lastMove().orElse(null), selected, hints, movable, human);

        Color side = game.sideToMove();
        if (game.isOver()) {
            statusLabel.setIcon(null);
            statusLabel.setText(resultText(game.result()));
            detailLabel.setText(reasonText(game.endReason()));
        } else {
            statusLabel.setIcon(new PieceIcon(side == Color.WHITE ? Piece.WHITE_MAN : Piece.BLACK_MAN, 26));
            statusLabel.setText(side == Color.WHITE ? "Ход белых" : "Ход чёрных");
            Bot bot = bots.get(side);
            if (paused) {
                detailLabel.setText("Пауза");
            } else if (thinking && bot != null) {
                detailLabel.setText("Думает: " + bot.name() + "…");
            } else if (bot == null) {
                detailLabel.setText(selected == null ? "Выберите шашку" : "Выберите клетку для хода");
            } else {
                detailLabel.setText(" ");
            }
        }
        infoLabel.setText("<html>" + NewGameDialog.ruleTitle(game.rules().name()) + " · зерно " + game.random().seed()
                + "<br>Белые: " + playerName(Color.WHITE) + " · Чёрные: " + playerName(Color.BLACK) + "</html>");
        whiteCount.setIcon(new PieceIcon(Piece.WHITE_MAN, 20));
        blackCount.setIcon(new PieceIcon(Piece.BLACK_MAN, 20));
        whiteCount.setText("Белые: " + countText(position, Color.WHITE));
        blackCount.setText("Чёрные: " + countText(position, Color.BLACK));
        thinkingBar.setVisible(thinking);
        messageLabel.setText("<html>" + message + "</html>");

        undoButton.setEnabled(!thinking && !game.journal().isEmpty());
        pauseButton.setEnabled(!bots.isEmpty() && !game.isOver());
        pauseButton.setText(paused ? "Продолжить" : "Пауза");
        fillMoves();
    }

    private String playerName(Color color) {
        Bot bot = bots.get(color);
        return bot == null ? "человек" : bot.name();
    }

    private static String countText(Position position, Color color) {
        long all = position.pieces(color).count();
        long kings = position.pieces(color).filter(s -> position.get(s).isKing()).count();
        return kings == 0 ? String.valueOf(all) : all + " (дамок: " + kings + ")";
    }

    private void fillMoves() {
        List<Move> journal = game.journal();
        int offset = game.startPosition().side() == Color.BLACK ? 1 : 0;
        movesModel.setRowCount(0);
        int rows = (journal.size() + offset + 1) / 2;
        for (int r = 0; r < rows; r++) {
            movesModel.addRow(new Object[]{r + 1, cell(journal, 2 * r - offset), cell(journal, 2 * r + 1 - offset)});
        }
        if (rows > 0) {
            SwingUtilities.invokeLater(() ->
                    movesTable.scrollRectToVisible(movesTable.getCellRect(movesModel.getRowCount() - 1, 0, true)));
        }
    }

    private static String cell(List<Move> journal, int index) {
        return index >= 0 && index < journal.size() ? journal.get(index).notation() : "";
    }

    private static String describe(List<GameEvent> events) {
        StringBuilder sb = new StringBuilder();
        int captured = 0;
        for (GameEvent event : events) {
            if (event instanceof GameEvent.MoveMade made) {
                sb.append(made.side() == Color.WHITE ? "Белые: " : "Чёрные: ").append(made.move());
            } else if (event instanceof GameEvent.PieceCaptured) {
                captured++;
            } else if (event instanceof GameEvent.Promoted promoted) {
                sb.append(" · дамка на ").append(promoted.square());
            }
        }
        if (captured > 0) {
            sb.append(" · взято шашек: ").append(captured);
        }
        return sb.toString();
    }

    private static String resultText(Result result) {
        return switch (result) {
            case WHITE_WINS -> "Победили белые";
            case BLACK_WINS -> "Победили чёрные";
            case DRAW -> "Ничья";
            case ONGOING -> "Партия идёт";
        };
    }

    private static String reasonText(EndReason reason) {
        return switch (reason) {
            case NO_MOVES -> "У соперника нет ходов";
            case REPETITION -> "Троекратное повторение позиции";
            case QUIET_MOVES -> "Слишком долго ходили только дамками";
            case NONE -> " ";
        };
    }
}
