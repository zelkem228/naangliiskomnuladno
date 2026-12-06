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
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    @DisplayName("Начальная позиция международных шашек: у белых 9 ходов")
    void internationalStartHasNineMoves() {
        assertEquals(9, international.legalMoves(international.initialPosition()).size());
    }

    @Test
    @DisplayName("Простая шашка ходит только вперёд на свободную клетку")
    void manMovesOnlyForward() {
        Position p = Pos.of(Color.WHITE, 8, "wc3", "bh8");
        assertEquals(Set.of("c3-b4", "c3-d4"), notations(russian.legalMoves(p)));
    }

    @Test
    @DisplayName("Чёрные простые шашки ходят вниз")
    void blackMenMoveDown() {
        Position p = Pos.of(Color.BLACK, 8, "bd6", "wa1");
        assertEquals(Set.of("d6-c5", "d6-e5"), notations(russian.legalMoves(p)));
    }

    @Test
    @DisplayName("Простая шашка у края доски имеет один ход")
    void manAtEdge() {
        Position p = Pos.of(Color.WHITE, 8, "wh2", "ba7");
        assertEquals(Set.of("h2-g3"), notations(russian.legalMoves(p)));
    }

    @Test
    @DisplayName("Дамка ходит по всей диагонали до первой занятой клетки")
    void kingSlidesAlongDiagonal() {
        Position p = Pos.of(Color.WHITE, 8, "Wa1", "bh8");
        assertEquals(Set.of("a1-b2", "a1-c3", "a1-d4", "a1-e5", "a1-f6", "a1-g7"),
                notations(russian.legalMoves(p)));
    }

    @Test
    @DisplayName("Дамка не прыгает через свою шашку")
    void kingBlockedByOwnPiece() {
        Position p = Pos.of(Color.WHITE, 8, "Wa1", "wc3", "bh8");
        assertEquals(Set.of("a1-b2", "c3-b4", "c3-d4"), notations(russian.legalMoves(p)));
    }

    // ---------- взятия ----------

    @Test
    @DisplayName("Простая шашка бьёт вперёд")
    void manCapturesForward() {
        Position p = Pos.of(Color.WHITE, 8, "wc3", "bd4", "bh8");
        Move m = only(russian.legalMoves(p));
        assertEquals("c3:e5", m.notation());
        assertEquals(List.of(checkers.model.Square.parse("d4")), m.captured());
    }

    @Test
    @DisplayName("Простая шашка бьёт назад")
    void manCapturesBackward() {
        Position p = Pos.of(Color.WHITE, 8, "wd4", "bc3", "bh8");
        assertEquals("d4:b2", only(russian.legalMoves(p)).notation());
    }

    @Test
    @DisplayName("Взятие обязательно: простые ходы других шашек не предлагаются")
    void captureIsMandatory() {
        Position p = Pos.of(Color.WHITE, 8, "wc3", "wa3", "bd4", "bh8");
        assertEquals(Set.of("c3:e5"), notations(russian.legalMoves(p)));
    }

    @Test
    @DisplayName("Если клетка за шашкой занята, взятия нет")
    void captureBlockedByOccupiedLanding() {
        Position p = Pos.of(Color.WHITE, 8, "wc3", "bd4", "be5");
        assertEquals(Set.of("c3-b4"), notations(russian.legalMoves(p)));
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
    @DisplayName("Дамка бьёт издалека и может приземлиться на любую свободную клетку за жертвой")
    void kingCapturesFromDistance() {
        Position p = Pos.of(Color.WHITE, 8, "Wa1", "bd4", "bh2");
        assertEquals(Set.of("a1:e5", "a1:f6", "a1:g7", "a1:h8"), notations(russian.legalMoves(p)));
    }

    @Test
    @DisplayName("Дамка обязана приземлиться там, откуда можно продолжить бить")
    void kingMustLandWhereCaptureContinues() {
        Position p = Pos.of(Color.WHITE, 8, "Wa1", "bd4", "bc7");
        Move m = only(russian.legalMoves(p));
        assertEquals("a1:e5:b8", m.notation());
        assertEquals(2, m.captured().size());
    }

    @Test
    @DisplayName("Две шашки подряд бить нельзя")
    void cannotJumpTwoAdjacentPieces() {
        Position p = Pos.of(Color.WHITE, 8, "Wa1", "bc3", "bd4");
        assertEquals(Set.of("a1-b2"), notations(russian.legalMoves(p)));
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
    @DisplayName("Прошла последний ряд и ушла с него: русская станет дамкой, международная нет")
    void promotionDiffersWhenLeavingLastRow() {
        Position ru = Pos.of(Color.WHITE, 8, "wd6", "be7", "bg7");
        Move russianMove = only(russian.legalMoves(ru));
        assertEquals("d6:f8:h6", russianMove.notation());
        assertTrue(russianMove.promotes());

        Position intl = Pos.of(Color.WHITE, 10, "wd8", "be9", "bg9");
        Move internationalMove = only(international.legalMoves(intl));
        assertEquals("d8:f10:h8", internationalMove.notation());
        assertFalse(internationalMove.promotes());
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

    @Test
    @DisplayName("Простой ход на последний ряд превращает шашку")
    void simpleMovePromotes() {
        Position p = Pos.of(Color.WHITE, 8, "wg7", "ba3");
        List<Move> moves = russian.legalMoves(p);
        assertEquals(Set.of("g7-f8", "g7-h8"), notations(moves));
        assertTrue(moves.stream().allMatch(Move::promotes));
    }

    @Test
    @DisplayName("Поиск ходов детерминирован: два вызова дают одинаковые списки")
    void generationIsDeterministic() {
        Position p = russian.initialPosition();
        assertEquals(russian.legalMoves(p), russian.legalMoves(p));
    }
}
