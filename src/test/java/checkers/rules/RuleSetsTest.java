package checkers.rules;

import checkers.model.Color;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Square;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleSetsTest {

    @Test
    @DisplayName("Русские правила: доска 8x8, по 12 шашек, белые ходят первыми")
    void russianInitialPosition() {
        RuleSet rules = new RussianRules();
        Position p = rules.initialPosition();
        assertEquals(8, p.size());
        assertEquals(12, p.pieces(Color.WHITE).count());
        assertEquals(12, p.pieces(Color.BLACK).count());
        assertEquals(Color.WHITE, p.side());
        assertEquals(Piece.WHITE_MAN, p.get(Square.parse("a1")));
        assertEquals(Piece.BLACK_MAN, p.get(Square.parse("h8")));
    }

    @Test
    @DisplayName("Международные правила: доска 10x10, по 20 шашек")
    void internationalInitialPosition() {
        RuleSet rules = new InternationalRules();
        Position p = rules.initialPosition();
        assertEquals(10, p.size());
        assertEquals(20, p.pieces(Color.WHITE).count());
        assertEquals(20, p.pieces(Color.BLACK).count());
        assertEquals(Piece.WHITE_MAN, p.get(Square.parse("a1")));
        assertEquals(Piece.BLACK_MAN, p.get(Square.parse("j10")));
    }

    @Test
    @DisplayName("Стратегии различаются именно тем, чем должны: превращение, лимиты ничьей")
    void strategiesDiffer() {
        RuleSet russian = new RussianRules();
        RuleSet international = new InternationalRules();
        assertTrue(russian.promoteDuringCapture());
        assertTrue(!international.promoteDuringCapture());
        assertEquals(30, russian.quietPliesLimit());
        assertEquals(50, international.quietPliesLimit());
        assertEquals(3, russian.repetitionLimit());
    }

    @Test
    @DisplayName("Фабрика находит правила по имени без учёта регистра")
    void factoryByName() {
        assertEquals("russian", RuleSets.byName("Russian").name());
        assertEquals("international", RuleSets.byName("international").name());
        assertEquals(2, RuleSets.names().size());
    }

    @Test
    @DisplayName("Неизвестные правила и null — исключение")
    void factoryRejectsUnknown() {
        assertThrows(IllegalArgumentException.class, () -> RuleSets.byName("english"));
        assertThrows(IllegalArgumentException.class, () -> RuleSets.byName(null));
    }
}
