package checkers.bot;

import checkers.game.Game;
import checkers.model.Move;
import checkers.rules.RuleSet;
import checkers.rules.RuleSets;
import checkers.util.Scored;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ParallelMinimaxBotTest {

    /** Партия, сыгранная случайными ходами до выбранного места. */
    private static Game midGame(String rules, long seed, int plies) {
        Game game = new Game(RuleSets.byName(rules), seed);
        Bot.playOut(game, new RandomBot(), new RandomBot(), plies);
        return game;
    }

    @Test
    @DisplayName("Оценки всех ходов у параллельного бота совпадают с последовательным, в том же порядке")
    void scoresMatchSequential() {
        for (String rules : new String[]{"russian", "international"}) {
            RuleSet ruleSet = RuleSets.byName(rules);
            for (int plies : new int[]{0, 6, 15, 26}) {
                Game game = midGame(rules, 11 + plies, plies);
                if (game.isOver()) {
                    continue;
                }
                List<Move> moves = game.legalMoves();
                List<Scored<Move>> sequential = new MinimaxBot(3).scoreAll(game.position(), ruleSet, moves);
                List<Scored<Move>> parallel = new ParallelMinimaxBot(3, 4).scoreAll(game.position(), ruleSet, moves);
                assertEquals(sequential, parallel, rules + " после " + plies + " полуходов");
            }
        }
    }

    @Test
    @DisplayName("Один и тот же ход выбирается при любом числе потоков")
    void sameChoiceForAnyThreadCount() {
        for (int threads : new int[]{1, 2, 8}) {
            Game a = midGame("russian", 21, 12);
            Game b = midGame("russian", 21, 12);
            assertEquals(new MinimaxBot(3).choose(a), new ParallelMinimaxBot(3, threads).choose(b));
        }
    }

    @Test
    @DisplayName("Просмотрено столько же позиций, сколько у последовательного: счётчик атомарный")
    void sameNodeCount() {
        MinimaxBot sequential = new MinimaxBot(3);
        ParallelMinimaxBot parallel = new ParallelMinimaxBot(3, 4);
        sequential.choose(midGame("russian", 5, 10));
        parallel.choose(midGame("russian", 5, 10));
        assertEquals(sequential.nodes(), parallel.nodes());
    }

    @Test
    @DisplayName("Целая партия: параллельный бот играет так же, как последовательный")
    void wholeGameIdentical() {
        Game seq = new Game(RuleSets.byName("russian"), 5);
        Game par = new Game(RuleSets.byName("russian"), 5);
        Bot.playOut(seq, new MinimaxBot(2), new RandomBot(), 120);
        Bot.playOut(par, new ParallelMinimaxBot(2, 3), new RandomBot(), 120);
        assertEquals(journal(seq), journal(par));
        assertEquals(seq.position(), par.position());
        assertEquals(seq.random().steps(), par.random().steps());
    }

    @Test
    @DisplayName("Число потоков не меньше 1")
    void threadsMustBePositive() {
        assertThrows(IllegalArgumentException.class, () -> new ParallelMinimaxBot(2, 0));
    }

    private static List<String> journal(Game game) {
        return game.journal().stream().map(Move::notation).collect(Collectors.toList());
    }
}
