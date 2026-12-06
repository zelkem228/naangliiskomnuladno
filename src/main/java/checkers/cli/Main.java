package checkers.cli;

import java.util.Scanner;

/**
 * Точка входа консольного приложения.
 */
public final class Main {
    private Main() {
    }

    /**
     * @param args аргументы, см. {@link ConsoleApp#run(String[])}
     */
    public static void main(String[] args) {
        int code = new ConsoleApp(new Scanner(System.in), System.out).run(args);
        System.exit(code);
    }
}
