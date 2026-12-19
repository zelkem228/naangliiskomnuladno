package checkers.bot;

import checkers.Pos;
import checkers.game.Game;
import checkers.model.Color;
import checkers.rules.RussianRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class MinimaxBotTest {
    private final RussianRules russian = new RussianRules();

    @Test
    @DisplayName("Из двух взятий выбирает то, после которого шашку не побьют в ответ")
    void choosesSafeCapture() {
        // a3:c5 безопасно, e3:g5 позволяет h6:f4. Ход d2 закрывает отбой f4:d2.
        Game game = new Game(russian, Pos.of(Color.WHITE, 8, "wa3", "we3", "wd2", "bb4", "bf4", "bh6"), 1);
        assertEquals(2, game.legalMoves().size());
        for (int seed = 1; seed <= 5; seed++) {
            Game g = new Game(russian, game.position(), seed);
            assertEquals("a3:c5", new MinimaxBot(2).choose(g).notation());
        }
    }

    @Test
    @DisplayName("Один сид — один и тот же выбор среди равных ходов")
    void choiceIsReproducible() {
        Game a = new Game(russian, 17);
        Game b = new Game(russian, 17);
        assertEquals(new MinimaxBot(3).choose(a), new MinimaxBot(3).choose(b));
    }

}
