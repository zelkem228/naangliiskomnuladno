package checkers.gui;

import checkers.model.Piece;

import javax.swing.Icon;
import java.awt.Component;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;

/** Маленькая иконка шашки для подписей в боковой панели (рисуется тем же кодом, что и на доске). */
final class PieceIcon implements Icon {
    private final Piece piece;
    private final int size;

    PieceIcon(Piece piece, int size) {
        this.piece = piece;
        this.size = size;
    }

    @Override
    public void paintIcon(Component c, Graphics g, int x, int y) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        BoardPanel.paintPiece(g2, x + size / 2.0, y + size / 2.0, size / 2.0 - 1, piece, false);
        g2.dispose();
    }

    @Override
    public int getIconWidth() {
        return size;
    }

    @Override
    public int getIconHeight() {
        return size;
    }
}
