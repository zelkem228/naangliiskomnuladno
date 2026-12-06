package checkers.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.IntStream;
import java.util.stream.Stream;

/**
 * Обобщённая квадратная сетка клеток. Хранит значения типа {@code T}, поэтому
 * при чтении не нужны приведения типов (в отличие от сетки из {@code Object}).
 * Внутри используется {@link List}: создать массив {@code new T[n]} в Java нельзя.
 *
 * @param <T> тип значения в клетке
 */
public class Grid<T> {
    private final int size;
    private final List<T> cells;

    /**
     * Создаёт пустую сетку (все клетки содержат {@code null}).
     *
     * @param size сторона квадрата
     */
    public Grid(int size) {
        if (size < 1) {
            throw new IllegalArgumentException("Размер сетки должен быть положительным: " + size);
        }
        this.size = size;
        this.cells = new ArrayList<>(Collections.<T>nCopies(size * size, null));
    }

    /**
     * Сторона квадрата.
     *
     * @return сторона квадрата
     */
    public int size() {
        return size;
    }

    /**
     * Проверяет, верно ли, что клетка лежит в пределах сетки.
     *
     * @param square клетка
     * @return {@code true}, если клетка лежит в пределах сетки
     */
    public boolean inside(Square square) {
        return square.row() >= 0 && square.row() < size && square.col() >= 0 && square.col() < size;
    }

    /**
     * Значение в клетке или {@code null}.
     *
     * @param square клетка внутри сетки
     * @return значение в клетке или {@code null}
     * @throws IndexOutOfBoundsException если клетка вне сетки
     */
    public T get(Square square) {
        return cells.get(index(square));
    }

    /**
     * Записывает значение в клетку.
     *
     * @param square клетка внутри сетки
     * @param value  новое значение (может быть {@code null})
     * @throws IndexOutOfBoundsException если клетка вне сетки
     */
    public void set(Square square, T value) {
        cells.set(index(square), value);
    }

    /**
     * Независимая копия сетки.
     *
     * @return независимая копия сетки
     */
    public Grid<T> copy() {
        Grid<T> result = new Grid<>(size);
        for (int i = 0; i < cells.size(); i++) {
            result.cells.set(i, cells.get(i));
        }
        return result;
    }

    /**
     * Все клетки по рядам снизу вверх, внутри ряда слева направо.
     *
     * @return поток клеток
     */
    public Stream<Square> squares() {
        return IntStream.range(0, size * size).mapToObj(i -> new Square(i / size, i % size));
    }

    private int index(Square square) {
        if (!inside(square)) {
            throw new IndexOutOfBoundsException("Клетка вне поля: " + square);
        }
        return square.row() * size + square.col();
    }
}
