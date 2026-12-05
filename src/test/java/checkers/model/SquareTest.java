package checkers.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SquareTest {

    @Test
    @DisplayName("Клетки a1 и h8 разбираются в углы доски и печатаются обратно")
    void parseAndPrint() {
        assertEquals(new Square(0, 0), Square.parse("a1"));
        assertEquals(new Square(7, 7), Square.parse("h8"));
        assertEquals("c3", Square.parse("c3").toString());
        assertEquals("j10", Square.parse("j10").toString());
    }

    @Test
    @DisplayName("Некорректные записи клеток отвергаются")
    void parseRejectsGarbage() {
        assertThrows(IllegalArgumentException.class, () -> Square.parse(""));
        assertThrows(IllegalArgumentException.class, () -> Square.parse("a"));
        assertThrows(IllegalArgumentException.class, () -> Square.parse("a0"));
        assertThrows(IllegalArgumentException.class, () -> Square.parse("1a"));
        assertThrows(IllegalArgumentException.class, () -> Square.parse("cx"));
        assertThrows(IllegalArgumentException.class, () -> Square.parse(null));
    }

    @Test
    @DisplayName("a1 тёмная, b1 светлая")
    void darkSquares() {
        assertTrue(Square.parse("a1").isDark());
        assertFalse(Square.parse("b1").isDark());
        assertTrue(Square.parse("h8").isDark());
    }
}
