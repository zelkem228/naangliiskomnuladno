package checkers.game;

import checkers.Pos;
import checkers.model.Color;
import checkers.model.EndReason;
import checkers.model.GameEvent;
import checkers.model.Move;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Result;
import checkers.model.Square;
import checkers.rules.InternationalRules;
import checkers.rules.RuleSet;
import checkers.rules.RussianRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameTest {
    private final RuleSet russian = new RussianRules();

    private Game game(Color side, String... pieces) {
        return new Game(russian, Pos.of(side, 8, pieces), 1);
    }

    // ---------- ходы и события ----------

    @Test
    @DisplayName("Ход меняет очередь, попадает в журнал и возвращает событие MoveMade")
    void playUpdatesState() {
        Game game = new Game(russian, 1);
        List<GameEvent> events = game.play("c3-d4");
        assertEquals(Color.BLACK, game.sideToMove());
        assertEquals(1, game.journal().size());
        assertEquals("c3-d4", game.lastMove().orElseThrow().notation());
        assertTrue(events.get(0) instanceof GameEvent.MoveMade);
        assertEquals(Piece.WHITE_MAN, game.position().get(Square.parse("d4")));
    }

    @Test
    @DisplayName("Взятие порождает события: ход, побитая шашка, окончание партии")
    void captureEvents() {
        Game game = game(Color.WHITE, "wc3", "bd4", "bh8");
        List<GameEvent> events = game.play("c3:e5");
        assertEquals(2, events.size());
        assertTrue(events.get(0) instanceof GameEvent.MoveMade);
        GameEvent.PieceCaptured captured = (GameEvent.PieceCaptured) events.get(1);
        assertEquals(Square.parse("d4"), captured.square());
        assertEquals(Piece.BLACK_MAN, captured.piece());
        assertFalse(game.isOver()); // у чёрных ещё есть h8
    }

    @Test
    @DisplayName("Побита последняя шашка — победа, событие GameFinished, дальше ходить нельзя")
    void winByCapturingEverything() {
        Game game = game(Color.WHITE, "wc3", "bd4");
        List<GameEvent> events = game.play("c3:e5");
        GameEvent last = events.get(events.size() - 1);
        assertEquals(new GameEvent.GameFinished(Result.WHITE_WINS, EndReason.NO_MOVES), last);
        assertTrue(game.isOver());
        assertEquals(Result.WHITE_WINS, game.result());
        assertTrue(game.legalMoves().isEmpty());
        assertThrows(IllegalStateException.class, () -> game.play("e5-d6"));
    }

    @Test
    @DisplayName("Победа блокировкой: у соперника есть шашка, но ходить нечем")
    void winByBlocking() {
        Game game = game(Color.WHITE, "wg1", "wa3", "bh2");
        assertFalse(game.isOver());
        game.play("a3-b4");
        assertEquals(Result.WHITE_WINS, game.result());
        assertEquals(EndReason.NO_MOVES, game.endReason());
    }

    @Test
    @DisplayName("Простой ход на последний ряд даёт событие Promoted и дамку на доске")
    void promotionEvent() {
        Game game = game(Color.WHITE, "wg7", "ba3");
        List<GameEvent> events = game.play("g7-h8");
        assertTrue(events.stream().anyMatch(e -> e instanceof GameEvent.Promoted));
        assertEquals(Piece.WHITE_KING, game.position().get(Square.parse("h8")));
    }

    // ---------- недопустимые ходы ----------

    @Test
    @DisplayName("Недопустимый ход — IllegalMoveException, состояние не меняется")
    void illegalMoveThrows() {
        Game game = new Game(russian, 1);
        assertThrows(IllegalMoveException.class, () -> game.play("c3-c4"));  // не диагональ
        assertThrows(IllegalMoveException.class, () -> game.play("a1-b2"));  // клетка занята
        assertThrows(IllegalMoveException.class, () -> game.play("h6-g5"));  // чужая шашка
        assertThrows(IllegalMoveException.class, () -> game.play("zz"));     // мусор
        assertThrows(IllegalMoveException.class, () -> game.play(""));       // пусто
        assertEquals(0, game.journal().size());
        assertEquals(Color.WHITE, game.sideToMove());
    }

    @Test
    @DisplayName("Простой ход при обязательном взятии недопустим")
    void simpleMoveIllegalWhenCaptureExists() {
        Game game = game(Color.WHITE, "wc3", "wa3", "bd4", "bh8");
        assertThrows(IllegalMoveException.class, () -> game.play("a3-b4"));
    }

    @Test
    @DisplayName("Партия не принимает доску не того размера")
    void rejectsWrongBoardSize() {
        Position tenByTen = new InternationalRules().initialPosition();
        assertThrows(IllegalArgumentException.class, () -> new Game(russian, tenByTen, 1));
    }

    // ---------- ничья ----------

    @Test
    @DisplayName("Троекратное повторение позиции — ничья ровно на третьем повторении")
    void threefoldRepetition() {
        Game game = game(Color.WHITE, "Wa3", "Bh6");
        String[] cycle = {"a3-b4", "h6-g5", "b4-a3", "g5-h6"};
        for (int i = 0; i < 7; i++) {
            game.play(cycle[i % 4]);
            assertFalse(game.isOver(), "рано объявлена ничья на полуходе " + (i + 1));
        }
        List<GameEvent> events = game.play(cycle[3]); // 8-й полуход: позиция в третий раз
        assertEquals(Result.DRAW, game.result());
        assertEquals(EndReason.REPETITION, game.endReason());
        assertEquals(new GameEvent.GameFinished(Result.DRAW, EndReason.REPETITION),
                events.get(events.size() - 1));
    }

    @Test
    @DisplayName("30 полуходов дамками без взятий — ничья; 29 ещё нет")
    void quietMovesDrawAtRealLimit() {
        Game game = game(Color.WHITE, "Wa1", "Bh2");
        List<String> white = pingPong(List.of("a1", "b2", "c3", "d4", "f6", "g7", "h8"), 15);
        List<String> black = pingPong(List.of("h2", "g3", "f4", "d6", "c7", "b8"), 15);
        int ply = 0;
        for (int i = 0; i < 15; i++) {
            game.play(white.get(i) + "-" + white.get(i + 1));
            ply++;
            if (ply < 30) {
                assertFalse(game.isOver());
            }
            game.play(black.get(i) + "-" + black.get(i + 1));
            ply++;
            if (ply < 30) {
                assertFalse(game.isOver(), "рано объявлена ничья на полуходе " + ply);
            }
        }
        assertEquals(30, game.journal().size());
        assertEquals(Result.DRAW, game.result());
        assertEquals(EndReason.QUIET_MOVES, game.endReason());
    }

    @Test
    @DisplayName("Ход простой шашкой обнуляет счётчик ходов без взятий")
    void manMoveResetsQuietCounter() {
        RuleSet shortLimit = new RussianRules() {
            @Override
            public int quietPliesLimit() {
                return 4;
            }
        };
        Game game = new Game(shortLimit, Pos.of(Color.WHITE, 8, "Wa1", "wa3", "Bh2"), 1);
        game.play("a1-b2");   // 1
        game.play("h2-g1");   // 2
        game.play("a3-b4");   // ход простой — счётчик 0
        game.play("g1-h2");   // 1
        assertFalse(game.isOver()); // без сброса здесь была бы ничья (4 подряд)
        game.play("b2-a1");   // 2
        game.play("h2-g1");   // 3
        assertFalse(game.isOver());
        game.play("a1-b2");   // 4
        assertEquals(Result.DRAW, game.result());
        assertEquals(EndReason.QUIET_MOVES, game.endReason());
    }

    @Test
    @DisplayName("Если в начальной позиции у стороны нет ходов, партия сразу окончена")
    void noMovesAtStart() {
        Game game = game(Color.WHITE, "bd4");
        assertTrue(game.isOver());
        assertEquals(Result.BLACK_WINS, game.result());
        assertEquals(EndReason.NO_MOVES, game.endReason());
    }

    // ---------- журнал и поиск хода ----------

    @Test
    @DisplayName("Журнал наружу отдаётся только для чтения")
    void journalIsReadOnly() {
        Game game = new Game(russian, 1);
        Move move = game.legalMoves().get(0);
        game.play(move);
        assertThrows(UnsupportedOperationException.class, () -> game.journal().clear());
        assertThrows(UnsupportedOperationException.class, () -> game.legalMoves().clear());
    }

    @Test
    @DisplayName("Запись хода: допустимы - : x, любой регистр, можно указать только начало и конец")
    void findMoveFlexibleNotation() {
        Game game = game(Color.WHITE, "wc3", "bd4", "bh8");
        assertTrue(game.findMove("c3:e5").isPresent());
        assertTrue(game.findMove("c3-e5").isPresent());
        assertTrue(game.findMove("C3xE5").isPresent());
        assertTrue(game.findMove("c3:f6").isEmpty());
        assertTrue(game.findMove("zz").isEmpty());
    }

    @Test
    @DisplayName("lastMove пуст до первого хода")
    void lastMoveEmptyAtStart() {
        assertTrue(new Game(russian, 1).lastMove().isEmpty());
    }

    private static List<String> pingPong(List<String> squares, int moves) {
        List<String> visited = new ArrayList<>();
        int index = 0;
        int step = 1;
        visited.add(squares.get(0));
        for (int i = 0; i < moves; i++) {
            if (index + step < 0 || index + step >= squares.size()) {
                step = -step;
            }
            index += step;
            visited.add(squares.get(index));
        }
        return visited;
    }
}
