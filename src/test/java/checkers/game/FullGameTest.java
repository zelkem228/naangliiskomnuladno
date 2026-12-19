package checkers.game;

import checkers.bot.Bot;
import checkers.bot.RandomBot;
import checkers.model.Move;
import checkers.model.Result;
import checkers.rules.RuleSets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class FullGameTest {

    private static Game randomGame(String rules, long seed) {
        Game game = new Game(RuleSets.byName(rules), seed);
        Bot.playOut(game, new RandomBot(), new RandomBot(), 2000);
        return game;
    }

    private static String journalText(Game game) {
        return game.journal().stream().map(Move::notation).collect(Collectors.joining(" "));
    }

    @Test
    @DisplayName("Русские правила, зерно 42: партия воспроизводится до последнего хода")
    void russianGameFromFixedSeed() {
        Game first = randomGame("russian", 42);
        Game second = randomGame("russian", 42);
        assertEquals(journalText(first), journalText(second));
        // эталон: если меняется порядок генерации ходов или правила, этот тест сразу покажет
        assertEquals(42, first.journal().size());
        assertEquals(Result.BLACK_WINS, first.result());
        assertEquals("[c3-b4, f6-g5, g3-h4, d6-c5]", first.journal().subList(0, 4).toString());
        assertEquals(826098494, journalText(first).hashCode());
    }

    @Test
    @DisplayName("Международные правила, зерно 42: партия воспроизводится до последнего хода")
    void internationalGameFromFixedSeed() {
        Game first = randomGame("international", 42);
        Game second = randomGame("international", 42);
        assertEquals(journalText(first), journalText(second));
        assertEquals(73, first.journal().size());
        assertEquals(Result.WHITE_WINS, first.result());
        assertEquals(1671416808, journalText(first).hashCode());
    }

    @Test
    @DisplayName("Повтор партии из журнала приводит к той же позиции")
    void replayFromJournalGivesSamePosition() {
        Game original = randomGame("russian", 7);
        Game replay = new Game(RuleSets.byName("russian"), 7);
        for (Move move : original.journal()) {
            replay.play(move);
        }
        assertEquals(original.position(), replay.position());
        assertEquals(original.result(), replay.result());
        assertEquals(original.endReason(), replay.endReason());
    }

}
