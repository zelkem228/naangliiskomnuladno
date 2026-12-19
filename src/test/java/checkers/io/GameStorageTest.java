package checkers.io;

import checkers.bot.Bot;
import checkers.bot.RandomBot;
import checkers.game.Game;
import checkers.rules.RuleSets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GameStorageTest {

    private static Game randomGame(String rules, long seed, int plies) {
        Game game = new Game(RuleSets.byName(rules), seed);
        Bot.playOut(game, new RandomBot(), new RandomBot(), plies);
        return game;
    }

    private static void assertSameGame(Game expected, Game actual) {
        assertEquals(expected.rules().name(), actual.rules().name());
        assertEquals(expected.startPosition(), actual.startPosition());
        assertEquals(expected.position(), actual.position());
        assertEquals(expected.journal(), actual.journal());
        assertEquals(expected.result(), actual.result());
        assertEquals(expected.endReason(), actual.endReason());
        assertEquals(expected.random().seed(), actual.random().seed());
        assertEquals(expected.random().steps(), actual.random().steps());
    }

    @Test
    @DisplayName("JSON без потерь: законченные партии обоих наборов правил")
    void jsonRoundTripFinishedGames() throws IOException {
        for (String rules : new String[]{"russian", "international"}) {
            Game original = randomGame(rules, 42, 2000);
            assertTrue(original.isOver());
            assertSameGame(original, GameStorage.fromJson(GameStorage.toJson(original)));
        }
    }

    @Test
    @DisplayName("После загрузки игра продолжается так же, как продолжилась бы без сохранения")
    void continuationIsIdentical() throws IOException {
        Game original = randomGame("international", 9, 20);
        Game loaded = GameStorage.fromJson(GameStorage.toJson(original));
        Bot.playOut(original, new RandomBot(), new RandomBot(), 2000);
        Bot.playOut(loaded, new RandomBot(), new RandomBot(), 2000);
        assertSameGame(original, loaded);
    }

    @Test
    @DisplayName("Недопустимый ход в файле обнаруживается")
    void illegalMoveDetected() {
        GameDto dto = GameStorage.toDto(randomGame("russian", 4, 10));
        dto.moves.set(0, "a1-h8");
        assertThrows(IOException.class, () -> GameStorage.fromDto(dto));
    }

}
