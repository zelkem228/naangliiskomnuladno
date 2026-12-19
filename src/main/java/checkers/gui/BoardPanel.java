package checkers.gui;

import checkers.model.Move;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Square;

import javax.swing.JPanel;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.GradientPaint;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.List;
import java.util.Set;

/**
 * Панель с доской. Только рисует и сообщает о кликах: правил не знает,
 * всё состояние (позицию, выделение, подсказки) ей передаёт окно.
 */
public final class BoardPanel extends JPanel {
    /** Получатель кликов по клеткам. */
    @FunctionalInterface
    public interface SquareListener {
        /**
         * Клик по клетке.
         *
         * @param square клетка, по которой кликнули
         */
        void clicked(Square square);
    }

    private static final Color BACKGROUND = new Color(0x2B2724);
    private static final Color FRAME = new Color(0x3E3530);
    private static final Color LIGHT = new Color(0xF0D9B5);
    private static final Color DARK = new Color(0xB58863);
    private static final Color LABEL = new Color(0xB9AFA5);
    private static final Color LAST_MOVE = new Color(255, 214, 0, 95);
    private static final Color SELECTED = new Color(70, 200, 110, 140);
    private static final Color HINT_DOT = new Color(25, 90, 40, 150);
    private static final Color HINT_CAPTURE = new Color(200, 55, 50, 215);
    private static final Color MOVABLE = new Color(70, 200, 110, 150);
    private static final int MARGIN = 30;

    private Position position;
    private Move lastMove;
    private Square selected;
    private List<Move> hints = List.of();
    private Set<Square> movable = Set.of();
    private boolean interactive;
    private boolean flipped;
    private SquareListener listener = s -> { };

    /**
     * Создаёт панель.
     *
     * @param initial позиция, которую нужно показать сначала
     */
    public BoardPanel(Position initial) {
        this.position = initial;
        setBackground(BACKGROUND);
        setPreferredSize(new Dimension(660, 660));
        setMinimumSize(new Dimension(360, 360));
        MouseAdapter mouse = new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                Square square = squareAt(e.getX(), e.getY());
                if (square != null) {
                    listener.clicked(square);
                }
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                Square square = squareAt(e.getX(), e.getY());
                boolean hand = interactive && square != null
                        && (movable.contains(square) || hints.stream().anyMatch(m -> m.to().equals(square)));
                setCursor(Cursor.getPredefinedCursor(hand ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
            }
        };
        addMouseListener(mouse);
        addMouseMotionListener(mouse);
    }

    /**
     * Назначает получателя кликов.
     *
     * @param listener получатель
     */
    public void setListener(SquareListener listener) {
        this.listener = listener;
    }

    /**
     * Передаёт панели всё, что нужно нарисовать.
     *
     * @param position    позиция
     * @param lastMove    последний ход (подсвечивается) или {@code null}
     * @param selected    выбранная шашка или {@code null}
     * @param hints       ходы выбранной шашки (рисуются точки и кольца)
     * @param movable     клетки шашек, которыми можно ходить (подсвечиваются, пока ничего не выбрано)
     * @param interactive {@code true}, если сейчас ход человека
     */
    public void update(Position position, Move lastMove, Square selected, List<Move> hints,
                       Set<Square> movable, boolean interactive) {
        this.position = position;
        this.lastMove = lastMove;
        this.selected = selected;
        this.hints = hints;
        this.movable = movable;
        this.interactive = interactive;
        repaint();
    }

    /**
     * Поворачивает доску на 180 градусов.
     *
     * @param flipped {@code true} — чёрные внизу
     */
    public void setFlipped(boolean flipped) {
        this.flipped = flipped;
        repaint();
    }

    /**
     * Повёрнута ли доска.
     *
     * @return {@code true}, если чёрные внизу
     */
    public boolean isFlipped() {
        return flipped;
    }

    // ---------- геометрия ----------

    private int cell() {
        int n = position.size();
        return Math.max(8, Math.min(getWidth() - 2 * MARGIN, getHeight() - 2 * MARGIN) / n);
    }

    private int originX(int cell) {
        return (getWidth() - cell * position.size()) / 2;
    }

    private int originY(int cell) {
        return (getHeight() - cell * position.size()) / 2;
    }

    private int xOf(Square s, int cell) {
        int n = position.size();
        return originX(cell) + (flipped ? n - 1 - s.col() : s.col()) * cell;
    }

    private int yOf(Square s, int cell) {
        int n = position.size();
        return originY(cell) + (flipped ? s.row() : n - 1 - s.row()) * cell;
    }

    private Square squareAt(int px, int py) {
        int n = position.size();
        int cell = cell();
        int dx = px - originX(cell);
        int dy = py - originY(cell);
        if (dx < 0 || dy < 0 || dx >= cell * n || dy >= cell * n) {
            return null;
        }
        int col = dx / cell;
        int row = dy / cell;
        return new Square(flipped ? row : n - 1 - row, flipped ? n - 1 - col : col);
    }

    // ---------- рисование ----------

    @Override
    protected void paintComponent(Graphics graphics) {
        super.paintComponent(graphics);
        Graphics2D g = (Graphics2D) graphics.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);

        int n = position.size();
        int cell = cell();
        int ox = originX(cell);
        int oy = originY(cell);
        int side = cell * n;

        g.setColor(FRAME);
        g.fillRoundRect(ox - 10, oy - 10, side + 20, side + 20, 14, 14);
        paintLabels(g, n, cell, ox, oy);

        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                Square s = new Square(row, col);
                g.setColor(s.isDark() ? DARK : LIGHT);
                g.fillRect(xOf(s, cell), yOf(s, cell), cell, cell);
            }
        }
        if (lastMove != null) {
            fillSquare(g, lastMove.from(), cell, LAST_MOVE);
            fillSquare(g, lastMove.to(), cell, LAST_MOVE);
        }
        if (selected != null) {
            fillSquare(g, selected, cell, SELECTED);
        }

        for (int row = 0; row < n; row++) {
            for (int col = 0; col < n; col++) {
                Square s = new Square(row, col);
                Piece piece = position.get(s);
                if (piece == null) {
                    continue;
                }
                double cx = xOf(s, cell) + cell / 2.0;
                double cy = yOf(s, cell) + cell / 2.0;
                double r = cell * 0.38;
                if (interactive && selected == null && movable.contains(s)) {
                    g.setColor(MOVABLE);
                    g.setStroke(new BasicStroke(Math.max(2f, cell * 0.055f)));
                    double rr = r + cell * 0.05;
                    g.draw(new Ellipse2D.Double(cx - rr, cy - rr, 2 * rr, 2 * rr));
                }
                paintPiece(g, cx, cy, r, piece, true);
            }
        }
        paintHints(g, cell);
        g.dispose();
    }

    private void fillSquare(Graphics2D g, Square s, int cell, Color color) {
        g.setColor(color);
        g.fillRect(xOf(s, cell), yOf(s, cell), cell, cell);
    }

    private void paintHints(Graphics2D g, int cell) {
        for (Move move : hints) {
            Square to = move.to();
            double cx = xOf(to, cell) + cell / 2.0;
            double cy = yOf(to, cell) + cell / 2.0;
            if (move.isCapture()) {
                double r = cell * 0.36;
                g.setColor(HINT_CAPTURE);
                g.setStroke(new BasicStroke(Math.max(3f, cell * 0.07f)));
                g.draw(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            } else {
                double r = cell * 0.13;
                g.setColor(HINT_DOT);
                g.fill(new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r));
            }
        }
    }

    private void paintLabels(Graphics2D g, int n, int cell, int ox, int oy) {
        g.setFont(getFont().deriveFont(Font.BOLD, Math.max(10f, Math.min(15f, cell * 0.24f))));
        FontMetrics fm = g.getFontMetrics();
        g.setColor(LABEL);
        for (int i = 0; i < n; i++) {
            String file = String.valueOf((char) ('a' + (flipped ? n - 1 - i : i)));
            String rank = String.valueOf(flipped ? i + 1 : n - i);
            int cx = ox + i * cell + cell / 2;
            int cy = oy + i * cell + cell / 2;
            g.drawString(file, cx - fm.stringWidth(file) / 2, oy + n * cell + 12 + fm.getAscent() / 2 + 2);
            g.drawString(rank, ox - 12 - fm.stringWidth(rank) - 2, cy + fm.getAscent() / 2 - 1);
        }
    }

    /**
     * Рисует шашку или дамку. Используется и доской, и иконками в боковой панели.
     *
     * @param g      контекст рисования
     * @param cx     центр по горизонтали
     * @param cy     центр по вертикали
     * @param r      радиус
     * @param piece  шашка
     * @param shadow рисовать ли тень
     */
    static void paintPiece(Graphics2D g, double cx, double cy, double r, Piece piece, boolean shadow) {
        boolean white = piece.color() == checkers.model.Color.WHITE;
        if (shadow) {
            g.setColor(new Color(0, 0, 0, 70));
            g.fill(new Ellipse2D.Double(cx - r + r * 0.05, cy - r + r * 0.14, 2 * r, 2 * r));
        }
        Color light = white ? new Color(0xFFFFFF) : new Color(0x626262);
        Color dark = white ? new Color(0xCDC5B1) : new Color(0x1A1A1A);
        Ellipse2D body = new Ellipse2D.Double(cx - r, cy - r, 2 * r, 2 * r);
        g.setPaint(new RadialGradientPaint(new Point2D.Double(cx - r * 0.35, cy - r * 0.4), (float) (r * 1.5),
                new float[]{0f, 1f}, new Color[]{light, dark}));
        g.fill(body);
        g.setStroke(new BasicStroke((float) Math.max(1.0, r * 0.07)));
        g.setColor(white ? new Color(0x8C8574) : Color.BLACK);
        g.draw(body);
        double ri = r * 0.68;
        g.setColor(white ? new Color(0, 0, 0, 40) : new Color(255, 255, 255, 40));
        g.draw(new Ellipse2D.Double(cx - ri, cy - ri, 2 * ri, 2 * ri));
        if (piece.isKing()) {
            paintCrown(g, cx, cy, r);
        }
    }

    private static void paintCrown(Graphics2D g, double cx, double cy, double r) {
        double u = r * 0.45;
        Path2D.Double crown = new Path2D.Double();
        crown.moveTo(cx - u, cy + u * 0.65);
        crown.lineTo(cx - u, cy - u * 0.55);
        crown.lineTo(cx - u * 0.5, cy + u * 0.05);
        crown.lineTo(cx, cy - u * 0.85);
        crown.lineTo(cx + u * 0.5, cy + u * 0.05);
        crown.lineTo(cx + u, cy - u * 0.55);
        crown.lineTo(cx + u, cy + u * 0.65);
        crown.closePath();
        g.setPaint(new GradientPaint((float) cx, (float) (cy - u), new Color(0xFFDB5C),
                (float) cx, (float) (cy + u), new Color(0xD99A00)));
        g.fill(crown);
        g.setStroke(new BasicStroke((float) Math.max(1.0, r * 0.05)));
        g.setColor(new Color(0x7A5600));
        g.draw(crown);
    }
}
