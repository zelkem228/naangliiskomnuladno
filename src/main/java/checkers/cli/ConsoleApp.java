package checkers.cli;

import checkers.bot.Bot;
import checkers.bot.RandomBot;
import checkers.game.Game;
import checkers.game.IllegalMoveException;
import checkers.model.Color;
import checkers.model.GameEvent;
import checkers.model.Move;
import checkers.rules.RuleSet;
import checkers.rules.RuleSets;

import java.io.PrintStream;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.stream.Collectors;

/**
 * Консольное приложение: партия человека и/или встроенных ботов с журналом событий.
 * Ввод и вывод передаются снаружи, поэтому приложение можно проверить в тесте.
 */
public final class ConsoleApp {
    private final Scanner in;
    private final PrintStream out;
    private final ConsoleRenderer view = new ConsoleRenderer();

    /**
     * @param in  откуда читать команды
     * @param out куда писать
     */
    public ConsoleApp(Scanner in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    /**
     * Запуск: {@code [--rules russian|international] [--seed N] [--white human|random] [--black human|random]}.
     *
     * @param args аргументы командной строки
     * @return код завершения: 0 — успех, 2 — ошибка в аргументах
     */
    public int run(String[] args) {
        try {
            play(parseOptions(args));
            return 0;
        } catch (IllegalArgumentException e) {
            out.println("Ошибка: " + e.getMessage());
            return 2;
        }
    }

    private static Map<String, String> parseOptions(String[] args) {
        Map<String, String> options = new HashMap<>();
        for (int i = 0; i < args.length; i += 2) {
            if (!args[i].startsWith("--") || i + 1 >= args.length) {
                throw new IllegalArgumentException("Ожидалось --имя значение, а получено: " + args[i]);
            }
            options.put(args[i].substring(2), args[i + 1]);
        }
        return options;
    }

    private void play(Map<String, String> options) {
        RuleSet rules = RuleSets.byName(options.getOrDefault("rules", "russian"));
        long seed = Long.parseLong(options.getOrDefault("seed", "1"));
        Game game = new Game(rules, seed);
        Map<Color, Bot> bots = new EnumMap<>(Color.class);
        for (Color color : Color.values()) {
            String kind = options.getOrDefault(color == Color.WHITE ? "white" : "black", "human");
            createBot(kind).ifPresent(bot -> bots.put(color, bot));
        }
        out.println("Правила: " + rules.name() + ", зерно: " + seed);
        out.println(view.board(game.position()));
        while (!game.isOver()) {
            Bot bot = bots.get(game.sideToMove());
            if (bot != null) {
                show(game.play(bot.choose(game)), game);
            } else if (!humanTurn(game)) {
                return;
            }
        }
    }

    private static java.util.Optional<Bot> createBot(String kind) {
        return switch (kind) {
            case "human" -> java.util.Optional.empty();
            case "random" -> java.util.Optional.of(new RandomBot());
            default -> throw new IllegalArgumentException("Неизвестный игрок: " + kind);
        };
    }

    /** @return false, если игрок хочет выйти или ввод закончился */
    private boolean humanTurn(Game game) {
        out.print("Ход: " + view.colorName(game.sideToMove()) + " (ход вида c3-d4; moves, quit) > ");
        out.flush();
        if (!in.hasNextLine()) {
            return false;
        }
        String line = in.nextLine().trim();
        if (line.equals("quit")) {
            return false;
        }
        if (line.equals("moves")) {
            out.println(game.legalMoves().stream().map(Move::notation).collect(Collectors.joining(", ")));
            return true;
        }
        try {
            show(game.play(line), game);
        } catch (IllegalMoveException e) {
            out.println("Ошибка: " + e.getMessage());
        }
        return true;
    }

    private void show(List<GameEvent> events, Game game) {
        events.forEach(e -> out.println(view.event(e)));
        out.println(view.board(game.position()));
    }
}
