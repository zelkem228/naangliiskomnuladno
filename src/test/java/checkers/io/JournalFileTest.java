package checkers.io;

import checkers.Pos;
import checkers.bot.Bot;
import checkers.bot.RandomBot;
import checkers.game.Game;
import checkers.model.Color;
import checkers.rules.RuleSets;
import checkers.rules.RussianRules;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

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

    @Test
    @DisplayName("Формат файла: заголовок rules/seed и по ходу в строке")
    void fileFormat(@TempDir Path dir) throws IOException {
        Game game = new Game(new RussianRules(), 5);
        game.play("c3-d4");
        game.play("d6-c5");
        Path file = dir.resolve("game.txt");
        JournalFile.write(game, file);
        assertEquals(List.of("rules=russian", "seed=5", "c3-d4", "d6-c5"),
                Files.readAllLines(file, StandardCharsets.UTF_8));
    }

    @Test
    @DisplayName("Каталоги по пути к файлу создаются")
    void createsParentDirectories(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("a").resolve("b").resolve("game.txt");
        JournalFile.write(new Game(new RussianRules(), 1), file);
        assertTrue(Files.exists(file));
    }

    @Test
    @DisplayName("Повреждённый заголовок — IOException")
    void brokenHeader(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("bad.txt");
        Files.write(file, List.of("hello", "world"));
        assertThrows(IOException.class, () -> JournalFile.replay(file));
        Files.write(file, List.of("rules=russian", "seed=abc"));
        assertThrows(IOException.class, () -> JournalFile.replay(file));
        Files.write(file, List.of("rules=english", "seed=1"));
        assertThrows(IOException.class, () -> JournalFile.replay(file));
    }

    @Test
    @DisplayName("Недопустимый ход в журнале — IOException")
    void illegalMoveInJournal(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("bad.txt");
        Files.write(file, List.of("rules=russian", "seed=1", "c3-c5"));
        assertThrows(IOException.class, () -> JournalFile.replay(file));
    }

    @Test
    @DisplayName("Нет файла — IOException")
    void missingFile(@TempDir Path dir) {
        assertThrows(IOException.class, () -> JournalFile.replay(dir.resolve("none.txt")));
    }

    @Test
    @DisplayName("Партия с нестандартным началом в текстовый журнал не пишется")
    void customStartRejected(@TempDir Path dir) {
        Game game = new Game(new RussianRules(), Pos.of(Color.WHITE, 8, "wc3", "bh8"), 1);
        assertThrows(IllegalArgumentException.class, () -> JournalFile.write(game, dir.resolve("x.txt")));
    }
}
