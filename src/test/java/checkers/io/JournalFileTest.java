package checkers.io;

import checkers.bot.Bot;
import checkers.bot.RandomBot;
import checkers.game.Game;
import checkers.rules.RuleSets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class JournalFileTest {

    private static Game randomGame(String rules, long seed) {
        Game game = new Game(RuleSets.byName(rules), seed);
        Bot.playOut(game, new RandomBot(), new RandomBot(), 2000);
        return game;
    }

    @Test
    @DisplayName("Записанный журнал разыгрывается в ту же позицию, с тем же итогом")
    void writeThenReplay(@TempDir Path dir) throws IOException {
        for (String rules : List.of("russian", "international")) {
            Game original = randomGame(rules, 7);
            Path file = dir.resolve(rules + ".txt");
            JournalFile.write(original, file);
            Game replay = JournalFile.replay(file);
            assertEquals(original.position(), replay.position());
            assertEquals(original.journal(), replay.journal());
            assertEquals(original.result(), replay.result());
            assertEquals(original.random().seed(), replay.random().seed());
        }
    }

}
