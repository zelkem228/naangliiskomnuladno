package checkers.bot;

import checkers.Pos;
import checkers.game.Game;
import checkers.model.Color;
import checkers.model.Move;
import checkers.rules.RuleSets;
import checkers.rules.RussianRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MinimaxBotTest {
    private final RussianRules russian = new RussianRules();

    @Test
    @DisplayName("Глубина перебора не меньше 1")
    void depthMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new MinimaxBot(0));
    }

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
    @DisplayName("Не подставляет шашку под бой, если есть безопасный ход")
    void avoidsHangingPiece() {
        Game game = new Game(russian, Pos.of(Color.WHITE, 8, "wc3", "be5", "bh8"), 1);
        assertEquals("c3-b4", new MinimaxBot(2).choose(game).notation());
    }

    @Test
    @DisplayName("Выбранный ход всегда допустим, в обоих наборах правил")
    void chosenMoveIsLegal() {
        for (String rules : new String[]{"russian", "international"}) {
            Game game = new Game(RuleSets.byName(rules), 3);
            RandomBot random = new RandomBot();
            MinimaxBot bot = new MinimaxBot(2);
            for (int i = 0; i < 40 && !game.isOver(); i++) {
                Move move = (i % 2 == 0) ? bot.choose(game) : random.choose(game);
                assertTrue(game.legalMoves().contains(move));
                game.play(move);
            }
        }
    }

    @Test
    @DisplayName("Один сид — один и тот же выбор среди равных ходов")
    void choiceIsReproducible() {
        Game a = new Game(russian, 17);
        Game b = new Game(russian, 17);
        assertEquals(new MinimaxBot(3).choose(a), new MinimaxBot(3).choose(b));
    }

    @Test
    @DisplayName("Бот считает просмотренные позиции; глубже — больше")
    void countsNodes() {
        MinimaxBot shallow = new MinimaxBot(1);
        MinimaxBot deep = new MinimaxBot(3);
        shallow.choose(new Game(russian, 1));
        deep.choose(new Game(russian, 1));
        assertTrue(shallow.nodes() > 0);
        assertTrue(deep.nodes() > shallow.nodes());
    }

    @Test
    @DisplayName("Окончена партия — ходить нечем, бот сообщает исключением")
    void noMovesThrows() {
        Game over = new Game(russian, Pos.of(Color.WHITE, 8, "bd4"), 1);
        assertThrows(IllegalStateException.class, () -> new MinimaxBot(2).choose(over));
        assertThrows(IllegalStateException.class, () -> new RandomBot().choose(over));
    }

    @Test
    @DisplayName("Перебор глубины 3 обыгрывает случайного бота за белых и за чёрных")
    void beatsRandomBot() {
        int wins = 0;
        for (int seed = 1; seed <= 4; seed++) {
            Game asWhite = new Game(russian, seed);
            Bot.playOut(asWhite, new MinimaxBot(3), new RandomBot(), 300);
            if (asWhite.result() == checkers.model.Result.WHITE_WINS) {
                wins++;
            }
            Game asBlack = new Game(russian, seed);
            Bot.playOut(asBlack, new RandomBot(), new MinimaxBot(3), 300);
            if (asBlack.result() == checkers.model.Result.BLACK_WINS) {
                wins++;
            }
        }
        assertTrue(wins >= 7, "минимакс выиграл только " + wins + " из 8");
    }
}
