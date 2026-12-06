package checkers.model;

import java.util.List;
import java.util.stream.Stream;

/**
 * Позиция: расстановка шашек и очередь хода. Объект не меняется после создания:
 * {@link #apply(Move)} возвращает новую позицию. Поэтому одну позицию безопасно
 * читать из нескольких потоков (это нужно параллельному перебору).
 */
public final class Position {
    private final Board board;
    private final Color side;

    /**
     * Создаёт позицию, копируя переданную доску.
     *
     * @param board расстановка
     * @param side  чей ход
     */
    public Position(Board board, Color side) {
        this(board.copy(), side, true);
    }

    private Position(Board board, Color side, boolean owned) {
        this.board = board;
        this.side = side;
    }

    /**
     * Сторона, которая ходит.
     *
     * @return сторона, которая ходит
     */
    public Color side() {
        return side;
    }

    /**
     * Сторона доски.
     *
     * @return сторона доски
     */
    public int size() {
        return board.size();
    }

    /**
     * Проверяет, верно ли, что клетка на доске.
     *
     * @param square клетка
     * @return {@code true}, если клетка на доске
     */
    public boolean inside(Square square) {
        return board.inside(square);
    }

    /**
     * Шашка в клетке или {@code null}.
     *
     * @param square клетка на доске
     * @return шашка в клетке или {@code null}
     */
    public Piece get(Square square) {
        return board.get(square);
    }

    /**
     * Все клетки доски.
     *
     * @return все клетки доски
     */
    public Stream<Square> squares() {
        return board.squares();
    }

    /**
     * Клетки с шашками этого цвета.
     *
     * @param color цвет
     * @return клетки с шашками этого цвета
     */
    public Stream<Square> pieces(Color color) {
        return board.squaresOf(color);
    }

    /**
     * Копия доски (можно менять).
     *
     * @return копия доски (можно менять)
     */
    public Board boardCopy() {
        return board.copy();
    }

    /**
     * Применяет ход, не проверяя его допустимость (её проверяют правила).
     *
     * @param move ход стороны {@link #side()}
     * @return новая позиция, ход переходит сопернику
     * @throws IllegalArgumentException если на начальной клетке нет шашки этой стороны
     */
    public Position apply(Move move) {
        Board next = board.copy();
        Piece piece = next.get(move.from());
        if (piece == null || piece.color() != side) {
            throw new IllegalArgumentException("На клетке " + move.from() + " нет шашки стороны " + side);
        }
        next.set(move.from(), null);
        for (Square victim : move.captured()) {
            next.set(victim, null);
        }
        next.set(move.to(), move.promotes() ? piece.promoted() : piece);
        return new Position(next, side.opposite(), true);
    }

    /**
     * Запись расстановки, см. {@link Board#rows()}.
     *
     * @return запись расстановки, см. {@link Board#rows()}
     */
    public List<String> rows() {
        return board.rows();
    }

    /**
     * Ключ позиции для подсчёта повторений: расстановка и очередь хода.
     *
     * @return строка-ключ
     */
    public String key() {
        return side.name().charAt(0) + ":" + String.join("/", board.rows());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Position other && key().equals(other.key());
    }

    @Override
    public int hashCode() {
        return key().hashCode();
    }

    @Override
    public String toString() {
        return side + " to move\n" + board;
    }
}
