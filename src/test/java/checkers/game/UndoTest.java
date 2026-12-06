package checkers.game;

import checkers.Pos;
import checkers.model.Color;
import checkers.model.EndReason;
import checkers.model.GameEvent;
import checkers.model.Move;
import checkers.model.Result;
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

class UndoTest {
    private final RuleSet russian = new RussianRules();

    @Test
    @DisplayName("Отмена возвращает позицию, очередь и журнал, возвращает событие MoveUndone")
    void undoRestoresState() {
        Game game = new Game(russian, 1);
        game.play("c3-d4");
        List<GameEvent> events = game.undo();
        assertEquals(russian.initialPosition(), game.position());
        assertEquals(Color.WHITE, game.sideToMove());
        assertTrue(game.journal().isEmpty());
        assertEquals("c3-d4", ((GameEvent.MoveUndone) events.get(0)).move().notation());
        assertEquals(Color.WHITE, ((GameEvent.MoveUndone) events.get(0)).side());
    }

    @Test
    @DisplayName("Отмена нескольких ходов и повтор из журнала дают ту же позицию")
    void undoThenReplay() {
        Game game = new Game(russian, 3);
        for (int i = 0; i < 6; i++) {
            game.play(game.legalMoves().get(0));
        }
        var before = game.position();
        List<Move> played = new ArrayList<>(game.journal());
        for (int i = 0; i < 3; i++) {
            game.undo();
        }
        assertEquals(3, game.journal().size());
        for (Move move : played.subList(3, 6)) {
            game.play(move);
        }
        assertEquals(before, game.position());
    }

    @Test
    @DisplayName("Отмена без ходов — IllegalStateException")
    void undoWithoutMoves() {
        Game game = new Game(russian, 1);
        assertThrows(IllegalStateException.class, game::undo);
    }

    @Test
    @DisplayName("Отмена хода, которым закончилась партия, возобновляет партию")
    void undoReopensFinishedGame() {
        Game game = new Game(russian, Pos.of(Color.WHITE, 8, "wc3", "bd4"), 1);
        game.play("c3:e5");
        assertTrue(game.isOver());
        game.undo();
        assertFalse(game.isOver());
        assertEquals(Result.ONGOING, game.result());
        assertEquals(EndReason.NONE, game.endReason());
        assertEquals(1, game.legalMoves().size());
        game.play("c3:e5");
        assertEquals(Result.WHITE_WINS, game.result());
    }

    @Test
    @DisplayName("Отмена уменьшает счётчик повторений позиции")
    void undoRestoresRepetitionCounter() {
        Game game = new Game(russian, Pos.of(Color.WHITE, 8, "Wa3", "Bh6"), 1);
        String[] cycle = {"a3-b4", "h6-g5", "b4-a3", "g5-h6"};
        for (String move : cycle) {
            game.play(move);
        }
        game.undo();               // начальная позиция снова встречена 1 раз
        game.play("g5-h6");        // и опять 2 раза, а не 3
        assertFalse(game.isOver());
        for (int i = 0; i < 3; i++) {
            game.play(cycle[i]);
        }
        assertFalse(game.isOver());
        game.play("g5-h6");
        assertEquals(EndReason.REPETITION, game.endReason());
    }

    @Test
    @DisplayName("Отмена возвращает счётчик ходов дамками без взятий")
    void undoRestoresQuietCounter() {
        RuleSet shortLimit = new RussianRules() {
            @Override
            public int quietPliesLimit() {
                return 4;
            }
        };
        Game game = new Game(shortLimit, Pos.of(Color.WHITE, 8, "Wa1", "Bh2"), 1);
        game.play("a1-b2");
        game.play("h2-g1");
        game.play("b2-a1");
        game.undo();
        game.play("b2-a1");
        assertFalse(game.isOver());   // без восстановления счётчика здесь была бы ничья
        game.play("g1-h2");
        assertEquals(EndReason.QUIET_MOVES, game.endReason());
    }
}
