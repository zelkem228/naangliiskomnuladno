package checkers.game;

/**
 * Попытка сделать недопустимый ход.
 */
public class IllegalMoveException extends IllegalArgumentException {
    private static final long serialVersionUID = 1L;

    /**
     * @param message что именно не так
     */
    public IllegalMoveException(String message) {
        super(message);
    }
}
