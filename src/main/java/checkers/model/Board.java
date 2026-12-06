package checkers.model;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

/**
 * Игровая доска: квадратная сетка, на тёмных клетках которой стоят шашки.
 * Доска изменяема, но {@link Position} никогда не отдаёт наружу свою доску,
 * только копии.
 */
public final class Board {
    private final Grid<Piece> grid;

    /**
     * Пустая доска.
     *
     * @param size сторона доски (8 или 10 для настоящих правил)
     */
    public Board(int size) {
        this.grid = new Grid<>(size);
    }

    private Board(Grid<Piece> grid) {
        this.grid = grid;
    }

    /**
     * Сторона доски.
     *
     * @return сторона доски
     */
    public int size() {
        return grid.size();
    }

    /**
     * Проверяет, верно ли, что клетка лежит на доске.
     *
     * @param square клетка
     * @return {@code true}, если клетка лежит на доске
     */
    public boolean inside(Square square) {
        return grid.inside(square);
    }

    /**
     * Шашка в клетке или {@code null}.
     *
     * @param square клетка на доске
     * @return шашка в клетке или {@code null}
     */
    public Piece get(Square square) {
        return grid.get(square);
    }

    /**
     * Ставит шашку (или убирает, если {@code piece == null}).
     *
     * @param square клетка на доске
     * @param piece  шашка или {@code null}
     * @throws IllegalArgumentException если шашку ставят на светлую клетку
     */
    public void set(Square square, Piece piece) {
        if (piece != null && !square.isDark()) {
            throw new IllegalArgumentException("Шашки стоят только на тёмных клетках: " + square);
        }
        grid.set(square, piece);
    }

    /**
     * Независимая копия доски.
     *
     * @return независимая копия доски
     */
    public Board copy() {
        return new Board(grid.copy());
    }

    /**
     * Все клетки доски (см. {@link Grid#squares()}).
     *
     * @return все клетки доски (см. {@link Grid#squares()})
     */
    public Stream<Square> squares() {
        return grid.squares();
    }

    /**
     * Клетки, на которых стоят шашки этого цвета.
     *
     * @param color цвет
     * @return клетки, на которых стоят шашки этого цвета
     */
    public Stream<Square> squaresOf(Color color) {
        return squares().filter(s -> {
            Piece p = grid.get(s);
            return p != null && p.color() == color;
        });
    }

    /**
     * Число шашек этого цвета.
     *
     * @param color цвет
     * @return число шашек этого цвета
     */
    public int count(Color color) {
        return (int) squaresOf(color).count();
    }

    /**
     * Текстовая запись позиции: ряды сверху вниз (от большего номера к 1),
     * символы {@code . w W b B}.
     *
     * @return список строк по числу рядов
     */
    public List<String> rows() {
        List<String> rows = new ArrayList<>();
        for (int r = size() - 1; r >= 0; r--) {
            StringBuilder sb = new StringBuilder();
            for (int c = 0; c < size(); c++) {
                Piece p = grid.get(new Square(r, c));
                sb.append(p == null ? '.' : p.symbol());
            }
            rows.add(sb.toString());
        }
        return rows;
    }

    /**
     * Строит доску из текстовой записи (обратное к {@link #rows()}).
     *
     * @param rows квадрат из символов {@code . w W b B}, верхний ряд первый
     * @return доска
     * @throws IllegalArgumentException если строки не образуют квадрат или есть чужие символы
     */
    public static Board fromRows(List<String> rows) {
        int n = rows.size();
        Board board = new Board(n);
        for (int i = 0; i < n; i++) {
            String line = rows.get(i);
            if (line.length() != n) {
                throw new IllegalArgumentException(
                        "Строка " + (i + 1) + " должна содержать " + n + " символов: " + line);
            }
            int r = n - 1 - i;
            for (int c = 0; c < n; c++) {
                char ch = line.charAt(c);
                if (ch != '.') {
                    board.set(new Square(r, c), Piece.fromSymbol(ch));
                }
            }
        }
        return board;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Board other && rows().equals(other.rows());
    }

    @Override
    public int hashCode() {
        return rows().hashCode();
    }

    @Override
    public String toString() {
        return String.join("\n", rows());
    }
}
