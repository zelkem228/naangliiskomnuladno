package checkers.game;

import checkers.Pos;
import checkers.model.Color;
import checkers.model.EndReason;
import checkers.model.GameEvent;
import checkers.model.Piece;
import checkers.model.Result;
import checkers.model.Square;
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

    // ---------- журнал и поиск хода ----------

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
