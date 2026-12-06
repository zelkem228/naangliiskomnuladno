package checkers.model;

/**
 * Результат партии.
 */
public enum Result {
    /** Партия продолжается. */
    ONGOING,
    /** Победили белые. */
    WHITE_WINS,
    /** Победили чёрные. */
    BLACK_WINS,
    /** Ничья. */
    DRAW;

    /**
     * Результат «победил этот цвет».
     *
     * @param color победитель
     * @return результат «победил этот цвет»
     */
    public static Result winFor(Color color) {
        return color == Color.WHITE ? WHITE_WINS : BLACK_WINS;
    }
}
