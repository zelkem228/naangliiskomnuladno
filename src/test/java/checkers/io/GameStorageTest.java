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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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
    @DisplayName("JSON без потерь: партия в середине, файл на диске")
    void saveAndLoadMidGame(@TempDir Path dir) throws IOException {
        Game original = randomGame("russian", 5, 17);
        assertFalse(original.isOver());
        Path file = dir.resolve("saves").resolve("game.json");
        GameStorage.save(original, file);
        assertSameGame(original, GameStorage.load(file));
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
    @DisplayName("Партия с произвольной начальной позицией сохраняется и восстанавливается")
    void customStartPosition() throws IOException {
        Game original = new Game(new RussianRules(), Pos.of(Color.BLACK, 8, "wc3", "bd4", "Wa1", "Bh8"), 3);
        original.play(original.legalMoves().get(0));
        Game loaded = GameStorage.fromJson(GameStorage.toJson(original));
        assertSameGame(original, loaded);
        assertEquals(Color.BLACK, loaded.startPosition().side());
    }

    @Test
    @DisplayName("После загрузки можно отменять ходы: журнал проигран заново")
    void undoWorksAfterLoad() throws IOException {
        Game original = randomGame("russian", 4, 10);
        Game loaded = GameStorage.fromJson(GameStorage.toJson(original));
        original.undo();
        loaded.undo();
        assertEquals(original.position(), loaded.position());
        assertEquals(9, loaded.journal().size());
    }

    @Test
    @DisplayName("JSON читаем: правила, ходы и расстановка присутствуют в тексте")
    void jsonIsReadable() throws IOException {
        Game game = new Game(new RussianRules(), 1);
        game.play("c3-d4");
        String json = GameStorage.toJson(game);
        assertTrue(json.contains("\"russian\""));
        assertTrue(json.contains("\"c3-d4\""));
        assertTrue(json.contains("\"BLACK\""));
    }

    @Test
    @DisplayName("Подмена расстановки в файле обнаруживается")
    void tamperedBoardDetected() {
        GameDto dto = GameStorage.toDto(randomGame("russian", 4, 10));
        dto.board.set(0, "........");
        assertThrows(IOException.class, () -> GameStorage.fromDto(dto));
    }

    @Test
    @DisplayName("Недопустимый ход в файле обнаруживается")
    void illegalMoveDetected() {
        GameDto dto = GameStorage.toDto(randomGame("russian", 4, 10));
        dto.moves.set(0, "a1-h8");
        assertThrows(IOException.class, () -> GameStorage.fromDto(dto));
    }

    @Test
    @DisplayName("Лишние ходы после конца партии, неверная очередь и итог обнаруживаются")
    void inconsistentFieldsDetected() {
        GameDto over = GameStorage.toDto(randomGame("russian", 42, 2000));
        over.moves.add("c3-d4");
        assertThrows(IOException.class, () -> GameStorage.fromDto(over));

        GameDto wrongSide = GameStorage.toDto(randomGame("russian", 4, 10));
        wrongSide.sideToMove = wrongSide.sideToMove.equals("WHITE") ? "BLACK" : "WHITE";
        assertThrows(IOException.class, () -> GameStorage.fromDto(wrongSide));

        GameDto wrongResult = GameStorage.toDto(randomGame("russian", 4, 10));
        wrongResult.result = "DRAW";
        assertThrows(IOException.class, () -> GameStorage.fromDto(wrongResult));
    }

    @Test
    @DisplayName("Неполные данные, неизвестные правила и мусорные поля — IOException")
    void incompleteOrUnknown() {
        assertThrows(IOException.class, () -> GameStorage.fromDto(new GameDto()));
        GameDto unknownRules = GameStorage.toDto(new Game(new RussianRules(), 1));
        unknownRules.rules = "english";
        assertThrows(IOException.class, () -> GameStorage.fromDto(unknownRules));
        GameDto badSide = GameStorage.toDto(new Game(new RussianRules(), 1));
        badSide.startSide = "GREEN";
        assertThrows(IOException.class, () -> GameStorage.fromDto(badSide));
        GameDto badBoard = GameStorage.toDto(new Game(new RussianRules(), 1));
        badBoard.startBoard = java.util.List.of("ab", "cd");
        assertThrows(IOException.class, () -> GameStorage.fromDto(badBoard));
    }

    @Test
    @DisplayName("Не JSON и несуществующий файл — IOException")
    void garbageAndMissingFile(@TempDir Path dir) throws IOException {
        assertThrows(IOException.class, () -> GameStorage.fromJson("{not json"));
        assertThrows(IOException.class, () -> GameStorage.fromJson(""));
        assertThrows(IOException.class, () -> GameStorage.load(dir.resolve("none.json")));
        Path broken = dir.resolve("broken.json");
        Files.writeString(broken, "[1, 2, 3]", StandardCharsets.UTF_8);
        assertThrows(IOException.class, () -> GameStorage.load(broken));
    }
}
