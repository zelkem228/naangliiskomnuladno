package checkers.model;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Ход: простой (две клетки в пути) или взятие (цепочка прыжков).
 * Путь однозначно задаёт побитые шашки, поэтому два хода равны, если равны пути.
 *
 * @param path     клетки по порядку: откуда пошли, затем каждая посадочная клетка
 * @param captured побитые шашки (клетки) в порядке взятия; пусто для простого хода
 * @param promotes {@code true}, если в конце хода шашка становится дамкой
 */
public record Move(List<Square> path, List<Square> captured, boolean promotes) {

    /**
     * Проверяет путь и делает защитные копии списков.
     */
    public Move {
        if (path.size() < 2) {
            throw new IllegalArgumentException("В пути хода должно быть минимум две клетки");
        }
        path = List.copyOf(path);
        captured = List.copyOf(captured);
    }

    /**
     * Клетка, с которой пошла шашка.
     *
     * @return клетка, с которой пошла шашка
     */
    public Square from() {
        return path.get(0);
    }

    /**
     * Клетка, на которой шашка остановилась.
     *
     * @return клетка, на которой шашка остановилась
     */
    public Square to() {
        return path.get(path.size() - 1);
    }

    /**
     * Проверяет, верно ли, что ход — взятие.
     *
     * @return {@code true}, если ход — взятие
     */
    public boolean isCapture() {
        return !captured.isEmpty();
    }

    /**
     * Запись хода: {@code c3-d4} для простого хода, {@code c3:e5:g7} для взятия.
     *
     * @return текстовая запись
     */
    public String notation() {
        String separator = isCapture() ? ":" : "-";
        return path.stream().map(Square::toString).collect(Collectors.joining(separator));
    }

    @Override
    public String toString() {
        return notation();
    }
}
