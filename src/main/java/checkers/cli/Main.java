package checkers.cli;

import java.util.Scanner;

public final class Main {
    private Main() {
    }

    public static void main(String[] args) {
        int code = new ConsoleApp(new Scanner(System.in), System.out).run(args);
        if (code != 0) {
            System.exit(code); // при успехе просто выходим из main, чтобы не обрывать Maven (exec:java)
        }
    }
}
