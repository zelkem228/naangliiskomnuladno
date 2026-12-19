package checkers.gui;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;

/** Точка входа графического приложения. */
public final class GuiMain {
    private GuiMain() {
    }

    /**
     * Запускает окно игры.
     *
     * @param args не используются
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
            } catch (Exception ignored) {
                // останется стандартное оформление Swing
            }
            new MainWindow().setVisible(true);
        });
    }
}
