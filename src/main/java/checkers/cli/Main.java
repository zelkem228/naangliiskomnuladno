package checkers.cli;

import java.util.Scanner;

/**
 * Точка входа консольного приложения.
 */
public final class Main {
    private Main() {
    }

    /**
     * Запускает консольное приложение; при ошибке завершает программу с ненулевым кодом.
     *
     * @param args аргументы, см. {@link ConsoleApp#run(String[])}
     */
    public static void main(String[] args) {
        int code = new ConsoleApp(new Scanner(System.in), System.out).run(args);
        if (code != 0) {
            System.exit(code); // при успехе просто выходим из main, чтобы не обрывать Maven (exec:java)
        }
    }
}
