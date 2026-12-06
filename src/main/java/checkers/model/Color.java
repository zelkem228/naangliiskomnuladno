package checkers.model;

/**
 * Цвет стороны. Белые ходят первыми и стоят внизу доски (ряд 1).
 */
public enum Color {
    /** Белые: ходят первыми, простые шашки идут вверх. */
    WHITE(+1),
    /** Чёрные: простые шашки идут вниз. */
    BLACK(-1);

    private final int forward;

    Color(int forward) {
        this.forward = forward;
    }

    /**
     * Направление движения простых шашек по номеру ряда.
     *
     * @return +1 для белых (вверх), -1 для чёрных (вниз)
     */
    public int forward() {
        return forward;
    }

    /**
     * Противоположный цвет.
     *
     * @return соперник
     */
    public Color opposite() {
        return this == WHITE ? BLACK : WHITE;
    }
}
