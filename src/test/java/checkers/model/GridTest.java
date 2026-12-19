package checkers.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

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

}
