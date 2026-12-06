package checkers.cli;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConsoleAppTest {

    private static String run(String input, int[] code, String... args) {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        PrintStream out = new PrintStream(buffer, true, StandardCharsets.UTF_8);
        ConsoleApp app = new ConsoleApp(new Scanner(input), out);
        code[0] = app.run(args);
        return buffer.toString(StandardCharsets.UTF_8);
    }

    @Test
    @DisplayName("Бот против бота: консоль печатает журнал ходов и итог партии")
    void botVsBot() {
        int[] code = new int[1];
        String text = run("", code, "--white", "random", "--black", "random", "--seed", "42");
        assertEquals(0, code[0]);
        assertTrue(text.contains("Белые: c3-b4"));
        assertTrue(text.contains("Партия окончена: победили чёрные"));
    }

    @Test
    @DisplayName("Человек за консолью: moves, ход, ошибка ввода и выход")
    void humanSession() {
        int[] code = new int[1];
        String text = run("moves\nc3-d4\nbogus\nquit\n", code, "--black", "random", "--seed", "1");
        assertEquals(0, code[0]);
        assertTrue(text.contains("a3-b4, c3-b4, c3-d4"));
        assertTrue(text.contains("Белые: c3-d4"));
        assertTrue(text.contains("Ошибка: Недопустимый ход: bogus"));
    }

    @Test
    @DisplayName("Неверные аргументы: код 2 и понятное сообщение")
    void badArguments() {
        int[] code = new int[1];
        String text = run("", code, "--rules", "english");
        assertEquals(2, code[0]);
        assertTrue(text.contains("Неизвестные правила"));
        text = run("", code, "--white");
        assertEquals(2, code[0]);
        text = run("", code, "--white", "robot9000");
        assertEquals(2, code[0]);
        assertTrue(text.contains("Неизвестный бот"));
    }

    @Test
    @DisplayName("Доска рисуется с координатами и начальной расстановкой")
    void boardRendering() {
        ConsoleRenderer view = new ConsoleRenderer();
        String board = view.board(new checkers.rules.RussianRules().initialPosition());
        String[] lines = board.split("\n");
        assertEquals(9, lines.length);
        assertTrue(lines[0].startsWith(" 8 "));
        assertTrue(lines[8].contains("a b c d e f g h"));
        assertTrue(lines[7].contains("w"));
    }

    @Test
    @DisplayName("undo против бота откатывает и ход бота, и ход человека")
    void undoAgainstBot() {
        int[] code = new int[1];
        String text = run("c3-d4\nundo\nundo\nquit\n", code, "--black", "random", "--seed", "1");
        assertEquals(0, code[0]);
        assertEquals(2, count(text, "Отменён ход:"));      // первый undo: ход бота и ход человека
        assertTrue(text.contains("Нечего отменять"));       // второй undo: журнал пуст
    }

    @Test
    @DisplayName("save в середине партии и загрузка --load: партия доигрывается ботами")
    void saveThenLoad(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("saves").resolve("game.json");
        int[] code = new int[1];
        String first = run("c3-d4\nsave " + file + "\nquit\n", code, "--black", "random", "--seed", "3");
        assertTrue(first.contains("Партия сохранена"));
        assertTrue(Files.exists(file));

        String second = run("", code, "--load", file.toString(), "--white", "random", "--black", "random");
        assertEquals(0, code[0]);
        assertTrue(second.contains("Партия окончена"));
    }

    @Test
    @DisplayName("--journal записывает журнал по окончании, а команда journal делает это посреди партии")
    void journalFiles(@TempDir Path dir) throws IOException {
        Path finished = dir.resolve("finished.txt");
        int[] code = new int[1];
        run("", code, "--white", "random", "--black", "random", "--seed", "42", "--journal", finished.toString());
        List<String> lines = Files.readAllLines(finished, StandardCharsets.UTF_8);
        assertEquals("rules=russian", lines.get(0));
        assertEquals("seed=42", lines.get(1));
        assertEquals(2 + 42, lines.size());     // партия с зерном 42 длится 42 полухода

        Path partial = dir.resolve("partial.txt");
        String text = run("c3-d4\njournal " + partial + "\nquit\n", code, "--black", "random", "--seed", "1");
        assertTrue(text.contains("Журнал записан"));
        assertEquals("c3-d4", Files.readAllLines(partial, StandardCharsets.UTF_8).get(2));
    }

    @Test
    @DisplayName("Ошибка при сохранении в консоли не роняет партию")
    void saveFailureIsReported(@TempDir Path dir) throws IOException {
        Path regularFile = dir.resolve("file.txt");
        Files.writeString(regularFile, "x");
        int[] code = new int[1];
        String text = run("save " + regularFile.resolve("x.json") + "\nquit\n", code, "--black", "random");
        assertEquals(0, code[0]);
        assertTrue(text.contains("Ошибка:"));
    }

    @Test
    @DisplayName("Параллельный бот против перебора: консоль доигрывает партию")
    void searchBotsPlay() {
        int[] code = new int[1];
        String text = run("", code, "--white", "parallel", "--black", "minimax", "--depth", "2",
                "--threads", "2", "--seed", "3");
        assertEquals(0, code[0]);
        assertTrue(text.contains("Партия окончена"));
    }

    @Test
    @DisplayName("Команда tournament печатает партии и таблицу")
    void tournamentCommand() {
        int[] code = new int[1];
        String text = run("", code, "tournament", "--games", "1", "--threads", "2", "--depth", "2",
                "--max-plies", "100", "--seed", "4");
        assertEquals(0, code[0]);
        assertTrue(text.contains("Победы"));
        assertTrue(text.contains("minimax-2"));
        assertEquals(6, count(text, "полуходов"));    // 3 бота, 6 упорядоченных пар
    }

    @Test
    @DisplayName("Неизвестная команда и отсутствующий файл загрузки: коды 2 и 1")
    void exitCodes(@TempDir Path dir) {
        int[] code = new int[1];
        run("", code, "dance");
        assertEquals(2, code[0]);
        String text = run("", code, "--load", dir.resolve("none.json").toString());
        assertEquals(1, code[0]);
        assertTrue(text.contains("Ошибка ввода-вывода"));
        run("", code, "--seed", "abc");
        assertEquals(2, code[0]);
    }

    @Test
    @DisplayName("Партия, начатая с нуля без ботов и ввода, просто завершается")
    void noInputEndsSession() {
        int[] code = new int[1];
        String text = run("", code);
        assertEquals(0, code[0]);
        assertFalse(text.contains("Партия окончена"));
    }

    private static int count(String text, String part) {
        return (text.length() - text.replace(part, "").length()) / part.length();
    }
}
