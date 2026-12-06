package checkers.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GridTest {

    @Test
    @DisplayName("Grid<String> хранит строки без приведения типов")
    void storesTypedValues() {
        Grid<String> grid = new Grid<>(3);
        grid.set(new Square(1, 2), "x");
        String value = grid.get(new Square(1, 2)); // тип String, приведение не нужно
        assertEquals("x", value);
        assertNull(grid.get(new Square(0, 0)));
    }

    @Test
    @DisplayName("Клетка вне сетки — IndexOutOfBoundsException, inside() это предсказывает")
    void outOfBounds() {
        Grid<Integer> grid = new Grid<>(2);
        assertFalse(grid.inside(new Square(2, 0)));
        assertFalse(grid.inside(new Square(0, -1)));
        assertTrue(grid.inside(new Square(1, 1)));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.get(new Square(2, 0)));
        assertThrows(IndexOutOfBoundsException.class, () -> grid.set(new Square(-1, 0), 1));
    }

    @Test
    @DisplayName("Копия сетки независима от оригинала")
    void copyIsIndependent() {
        Grid<Integer> grid = new Grid<>(2);
        grid.set(new Square(0, 0), 1);
        Grid<Integer> copy = grid.copy();
        copy.set(new Square(0, 0), 2);
        assertEquals(Integer.valueOf(1), grid.get(new Square(0, 0)));
        assertEquals(Integer.valueOf(2), copy.get(new Square(0, 0)));
    }

    @Test
    @DisplayName("Размер сетки должен быть положительным")
    void sizeMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new Grid<String>(0));
    }

    @Test
    @DisplayName("squares() обходит все клетки снизу вверх, слева направо")
    void squaresOrder() {
        Grid<String> grid = new Grid<>(2);
        assertEquals("[a1, b1, a2, b2]", grid.squares().toList().toString());
    }
}
