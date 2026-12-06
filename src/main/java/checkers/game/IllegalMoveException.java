package checkers.game;

/**
 * Попытка сделать недопустимый ход.
 */
public class IllegalMoveException extends IllegalArgumentException {
    /** Версия сериализации. */
    private static final long serialVersionUID = 1L;

    /**
     * Создаёт исключение с пояснением.
     *
     * @param message что именно не так
     */
    public IllegalMoveException(String message) {
        super(message);
    }
}
