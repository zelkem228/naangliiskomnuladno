package checkers.model;

import java.util.Arrays;

/**
 * Шашка на доске: простая или дамка, белая или чёрная.
 * У каждой шашки есть символ для текстовой записи позиции: w, W, b, B.
 */
public enum Piece {
    /** Белая простая шашка. */
    WHITE_MAN(Color.WHITE, false, 'w'),
    /** Белая дамка. */
    WHITE_KING(Color.WHITE, true, 'W'),
    /** Чёрная простая шашка. */
    BLACK_MAN(Color.BLACK, false, 'b'),
    /** Чёрная дамка. */
    BLACK_KING(Color.BLACK, true, 'B');

    private final Color color;
    private final boolean king;
    private final char symbol;

    Piece(Color color, boolean king, char symbol) {
        this.color = color;
        this.king = king;
        this.symbol = symbol;
    }

    /**
     * Цвет шашки.
     *
     * @return цвет шашки
     */
    public Color color() {
        return color;
    }

    /**
     * Проверяет, верно ли, что это дамка.
     *
     * @return {@code true}, если это дамка
     */
    public boolean isKing() {
        return king;
    }

    /**
     * Символ шашки в текстовой записи позиции.
     *
     * @return символ шашки в текстовой записи позиции
     */
    public char symbol() {
        return symbol;
    }

    /**
     * Шашка после превращения в дамку.
     *
     * @return дамка того же цвета
     */
    public Piece promoted() {
        return color == Color.WHITE ? WHITE_KING : BLACK_KING;
    }

    /**
     * Находит шашку по символу.
     *
     * @param symbol один из символов w, W, b, B
     * @return соответствующая шашка
     * @throws IllegalArgumentException если символ неизвестен
     */
    public static Piece fromSymbol(char symbol) {
        return Arrays.stream(values())
                .filter(p -> p.symbol == symbol)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Неизвестный символ шашки: " + symbol));
    }
}
