package checkers.gui;

import checkers.rules.RuleSets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSpinner;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.FlowLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;

/** Диалог «Новая партия»: правила, кто играет за белых и чёрных, глубина бота, зерно. */
public final class NewGameDialog extends JDialog {
    /**
     * Настройки партии.
     *
     * @param rules идентификатор правил (см. {@link RuleSets#names()})
     * @param white кто играет белыми: human, random, minimax, parallel
     * @param black кто играет чёрными
     * @param depth глубина перебора ботов
     * @param seed  зерно генератора случайных чисел
     */
    public record Settings(String rules, String white, String black, int depth, long seed) {
        /**
         * Число потоков для параллельного бота.
         *
         * @return число потоков
         */
        public int threads() {
            return Math.max(2, Runtime.getRuntime().availableProcessors());
        }
    }

    private static final Map<String, String> RULE_TITLES = Map.of(
            "russian", "Русские шашки (8×8)",
            "international", "Международные шашки (10×10)");
    private static final String[] KIND_IDS = {"human", "random", "minimax", "parallel"};
    private static final String[] KIND_TITLES = {"Человек", "Случайный бот", "Minimax", "Параллельный Minimax"};

    private final List<String> ruleIds = new ArrayList<>(RuleSets.names());
    private final JComboBox<String> rules = new JComboBox<>();
    private final JComboBox<String> white = new JComboBox<>(KIND_TITLES);
    private final JComboBox<String> black = new JComboBox<>(KIND_TITLES);
    private final JSpinner depth = new JSpinner(new SpinnerNumberModel(4, 1, 10, 1));
    private final JTextField seed = new JTextField(10);
    private Settings result;

    private NewGameDialog(Component parent, Settings initial) {
        super(javax.swing.SwingUtilities.getWindowAncestor(parent), "Новая партия", ModalityType.APPLICATION_MODAL);
        ruleIds.forEach(id -> rules.addItem(ruleTitle(id)));
        rules.setSelectedIndex(Math.max(0, ruleIds.indexOf(initial.rules())));
        white.setSelectedIndex(indexOfKind(initial.white()));
        black.setSelectedIndex(indexOfKind(initial.black()));
        depth.setValue(initial.depth());
        seed.setText(String.valueOf(initial.seed()));

        JPanel form = new JPanel(new GridBagLayout());
        form.setBorder(BorderFactory.createEmptyBorder(16, 16, 8, 16));
        addRow(form, 0, "Правила:", rules);
        addRow(form, 1, "Белые:", white);
        addRow(form, 2, "Чёрные:", black);
        addRow(form, 3, "Глубина бота:", depth);
        JButton random = new JButton("Случайное");
        random.addActionListener(e -> seed.setText(String.valueOf(new Random().nextInt(1_000_000))));
        JPanel seedPanel = new JPanel(new BorderLayout(6, 0));
        seedPanel.add(seed, BorderLayout.CENTER);
        seedPanel.add(random, BorderLayout.EAST);
        addRow(form, 4, "Зерно:", seedPanel);

        JButton ok = new JButton("Начать");
        JButton cancel = new JButton("Отмена");
        ok.addActionListener(e -> accept());
        cancel.addActionListener(e -> dispose());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        buttons.add(cancel);
        buttons.add(ok);

        add(form, BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        getRootPane().setDefaultButton(ok);
        pack();
        setResizable(false);
        setLocationRelativeTo(parent);
    }

    /**
     * Показывает диалог и ждёт ответа.
     *
     * @param parent  окно-владелец
     * @param initial значения по умолчанию
     * @return выбранные настройки или пусто, если игрок отказался
     */
    public static Optional<Settings> ask(Component parent, Settings initial) {
        NewGameDialog dialog = new NewGameDialog(parent, initial);
        dialog.setVisible(true);
        return Optional.ofNullable(dialog.result);
    }

    /**
     * Читаемое название правил.
     *
     * @param id идентификатор правил
     * @return название для интерфейса
     */
    public static String ruleTitle(String id) {
        return RULE_TITLES.getOrDefault(id, id);
    }

    /**
     * Читаемое название игрока.
     *
     * @param kind human, random, minimax или parallel
     * @return название для интерфейса
     */
    public static String kindTitle(String kind) {
        return KIND_TITLES[indexOfKind(kind)];
    }

    private static int indexOfKind(String kind) {
        for (int i = 0; i < KIND_IDS.length; i++) {
            if (KIND_IDS[i].equals(kind)) {
                return i;
            }
        }
        return 0;
    }

    private static void addRow(JPanel form, int row, String label, Component field) {
        GridBagConstraints c = new GridBagConstraints();
        c.gridy = row;
        c.insets = new Insets(4, 4, 4, 4);
        c.anchor = GridBagConstraints.WEST;
        c.gridx = 0;
        form.add(new JLabel(label), c);
        c.gridx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        form.add(field, c);
    }

    private void accept() {
        long seedValue;
        try {
            seedValue = Long.parseLong(seed.getText().trim());
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Зерно должно быть целым числом", "Ошибка", JOptionPane.ERROR_MESSAGE);
            return;
        }
        result = new Settings(ruleIds.get(rules.getSelectedIndex()), KIND_IDS[white.getSelectedIndex()],
                KIND_IDS[black.getSelectedIndex()], (Integer) depth.getValue(), seedValue);
        dispose();
    }
}
