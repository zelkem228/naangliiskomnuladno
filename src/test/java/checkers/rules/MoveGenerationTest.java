package checkers.rules;

import checkers.Pos;
import checkers.model.Color;
import checkers.model.Move;
import checkers.model.Position;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MoveGenerationTest {
    private final RuleSet russian = new RussianRules();
    private final RuleSet international = new InternationalRules();

    private static Set<String> notations(List<Move> moves) {
        return moves.stream().map(Move::notation).collect(Collectors.toCollection(TreeSet::new));
    }

    private static Move only(List<Move> moves) {
        assertEquals(1, moves.size(), "ожидался ровно один ход, а есть " + notations(moves));
        return moves.get(0);
    }

    // ---------- простые ходы ----------

    @Test
    @DisplayName("Начальная позиция русских шашек: у белых 7 ходов")
    void russianStartHasSevenMoves() {
        assertEquals(7, russian.legalMoves(russian.initialPosition()).size());
    }

    @Test
    @DisplayName("Дамка ходит по всей диагонали до первой занятой клетки")
    void kingSlidesAlongDiagonal() {
        Position p = Pos.of(Color.WHITE, 8, "Wa1", "bh8");
        assertEquals(Set.of("a1-b2", "a1-c3", "a1-d4", "a1-e5", "a1-f6", "a1-g7"),
                notations(russian.legalMoves(p)));
    }

    // ---------- взятия ----------

    @Test
    @DisplayName("Взятие обязательно: простые ходы других шашек не предлагаются")
    void captureIsMandatory() {
        Position p = Pos.of(Color.WHITE, 8, "wc3", "wa3", "bd4", "bh8");
        assertEquals(Set.of("c3:e5"), notations(russian.legalMoves(p)));
    }

    @Test
    @DisplayName("Цепочка взятий — один ход, останавливаться посередине нельзя")
    void chainMustContinue() {
        Position p = Pos.of(Color.WHITE, 8, "wc1", "bd2", "bf4", "bh8");
        Move m = only(russian.legalMoves(p));
        assertEquals("c1:e3:g5", m.notation());
        assertEquals(2, m.captured().size());
    }

    @Test
    @DisplayName("Турецкий удар: побитую шашку нельзя бить дважды, кольцо заканчивается на старте")
    void sameVictimCannotBeJumpedTwice() {
        Position p = Pos.of(Color.WHITE, 8, "we3", "bd4", "bd6", "bf6", "bf4");
        List<Move> moves = russian.legalMoves(p);
        assertEquals(Set.of("e3:c5:e7:g5:e3", "e3:g5:e7:c5:e3"), notations(moves));
        assertTrue(moves.stream().allMatch(m -> m.captured().size() == 4));
    }

    @Test
    @DisplayName("Дамка обязана приземлиться там, откуда можно продолжить бить")
    void kingMustLandWhereCaptureContinues() {
        Position p = Pos.of(Color.WHITE, 8, "Wa1", "bd4", "bc7");
        Move m = only(russian.legalMoves(p));
        assertEquals("a1:e5:b8", m.notation());
        assertEquals(2, m.captured().size());
    }

    // ---------- различия правил ----------

    @Test
    @DisplayName("Русские правила: достигнув последнего ряда по ходу взятия, шашка бьёт дальше как дамка")
    void russianPromotionDuringCapture() {
        Position p = Pos.of(Color.WHITE, 8, "wf6", "be7", "bb6");
        Move m = only(russian.legalMoves(p));
        assertEquals("f6:d8:a5", m.notation());
        assertEquals(2, m.captured().size());
        assertTrue(m.promotes());
    }

    @Test
    @DisplayName("Международные правила: шашка на последнем ряду бьёт только как простая, поэтому цепочка короче")
    void internationalNoPromotionDuringCapture() {
        Position p = Pos.of(Color.WHITE, 10, "wf8", "be9", "bb8");
        Move m = only(international.legalMoves(p));
        assertEquals("f8:d10", m.notation());
        assertEquals(1, m.captured().size());
        assertTrue(m.promotes()); // закончила ход на последнем ряду
    }

    @Test
    @DisplayName("Русские правила не требуют бить максимум, международные требуют")
    void maximumCaptureOnlyInInternational() {
        String[] pieces = {"wa3", "bb4", "wg5", "bf4", "bd2"};
        Set<String> russianMoves = notations(russian.legalMoves(Pos.of(Color.WHITE, 8, pieces)));
        Set<String> internationalMoves = notations(international.legalMoves(Pos.of(Color.WHITE, 10, pieces)));
        assertEquals(Set.of("a3:c5", "g5:e3:c1"), russianMoves);
        assertEquals(Set.of("g5:e3:c1"), internationalMoves);
    }

}
