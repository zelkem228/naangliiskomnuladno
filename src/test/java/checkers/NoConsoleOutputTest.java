package checkers;

import checkers.bot.Bot;
import checkers.bot.MinimaxBot;
import checkers.bot.ParallelMinimaxBot;
import checkers.bot.RandomBot;
import checkers.bot.Tournament;
import checkers.game.Game;
import checkers.io.GameStorage;
import checkers.io.JournalFile;
import checkers.rules.RuleSets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Проверка требования «механика не печатает в консоль»: всё, что умеет библиотека
 * (партии, боты, перебор в потоках, турнир, сохранение, журнал, отмена), выполняется
 * без единой записанной строки в System.out и System.err.
 */
class NoConsoleOutputTest {

    @Test
    @DisplayName("Партии, перебор, турнир, JSON, журнал и отмена хода ничего не пишут в консоль")
    void libraryIsSilent(@TempDir Path dir) throws IOException {
        PrintStream oldOut = System.out;
        PrintStream oldErr = System.err;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream sink = new PrintStream(captured);
        System.setOut(sink);
        System.setErr(sink);
        try {
            Game game = new Game(RuleSets.byName("russian"), 5);
            Bot.playOut(game, new ParallelMinimaxBot(2, 3), new MinimaxBot(2), 40);
            game.undo();
            GameStorage.save(game, dir.resolve("g.json"));
            GameStorage.load(dir.resolve("g.json"));
            JournalFile.write(game, dir.resolve("g.txt"));
            JournalFile.replay(dir.resolve("g.txt"));

            Map<String, Supplier<Bot>> bots = new LinkedHashMap<>();
            bots.put("random", RandomBot::new);
            bots.put("minimax-2", () -> new MinimaxBot(2));
            Tournament.standings(new Tournament("international", 1, 80).run(bots, 1, 2));
        } finally {
            System.setOut(oldOut);
            System.setErr(oldErr);
        }
        assertEquals(0, captured.size(), "в консоль что-то написали: " + captured);
    }
}
