package checkers.game;

import checkers.Pos;
import checkers.model.Color;
import checkers.model.EndReason;
import checkers.model.GameEvent;
import checkers.model.Result;
import checkers.rules.RuleSet;
import checkers.rules.RussianRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

}
