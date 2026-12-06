package checkers.cli;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        assertTrue(text.contains("Неизвестный игрок"));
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
}
