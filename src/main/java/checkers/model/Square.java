package checkers.model;

/**
 * Клетка доски. Ряд 0 соответствует цифре 1 (у белых), столбец 0 — букве a.
 * Тёмные клетки — те, у которых сумма ряда и столбца чётна (a1 тёмная).
 *
 * @param row ряд, считая от нуля снизу
 * @param col столбец, считая от нуля слева
 */
public record Square(int row, int col) {

    /**
     * Сдвиг клетки.
     *
     * @param dRow изменение ряда
     * @param dCol изменение столбца
     * @return новая клетка (может оказаться за пределами доски)
     */
    public Square plus(int dRow, int dCol) {
        return new Square(row + dRow, col + dCol);
    }

    /**
     * Проверяет, верно ли, что клетка тёмная (только на них стоят шашки).
     *
     * @return {@code true}, если клетка тёмная (только на них стоят шашки)
     */
    public boolean isDark() {
        return (row + col) % 2 == 0;
    }

    /**
     * Разбирает запись клетки вида {@code c3}.
     *
     * @param text буква столбца и номер ряда
     * @return клетка
     * @throws IllegalArgumentException если запись некорректна
     */
    public static Square parse(String text) {
        if (text == null || text.length() < 2) {
            throw new IllegalArgumentException("Неверная запись клетки: " + text);
        }
        char file = text.charAt(0);
        if (file < 'a' || file > 'z') {
            throw new IllegalArgumentException("Неверная буква столбца: " + text);
        }
        int rank;
        try {
            rank = Integer.parseInt(text.substring(1));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Неверный номер ряда: " + text, e);
        }
        if (rank < 1) {
            throw new IllegalArgumentException("Номер ряда должен быть положительным: " + text);
        }
        return new Square(rank - 1, file - 'a');
    }

    /**
     * Запись клетки вида {@code c3}.
     *
     * @return запись клетки вида {@code c3}
     */
    @Override
    public String toString() {
        return "" + (char) ('a' + col) + (row + 1);
    }
}
