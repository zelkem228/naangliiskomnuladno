package checkers.cli;

import checkers.bot.Bot;
import checkers.bot.Bots;
import checkers.bot.MinimaxBot;
import checkers.bot.RandomBot;
import checkers.bot.Tournament;
import checkers.game.Game;
import checkers.game.IllegalMoveException;
import checkers.io.GameStorage;
import checkers.io.JournalFile;
import checkers.model.Color;
import checkers.model.GameEvent;
import checkers.model.Move;
import checkers.rules.RuleSet;
import checkers.rules.RuleSets;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Scanner;
import java.util.function.Supplier;
import java.util.stream.Collectors;

/**
 * Консольное приложение: партия человека и/или ботов с журналом событий, отмена хода,
 * сохранение и загрузка, турнир ботов. Ввод и вывод передаются снаружи, поэтому
 * приложение можно проверить в тесте. Всё, что печатается, печатается здесь и в
 * {@link ConsoleRenderer}; механика консоль не использует.
 */
public final class ConsoleApp {
    private final Scanner in;
    private final PrintStream out;
    private final ConsoleRenderer view = new ConsoleRenderer();

    /**
     * Создаёт приложение с заданными вводом и выводом.
     *
     * @param in  откуда читать команды
     * @param out куда писать
     */
    public ConsoleApp(Scanner in, PrintStream out) {
        this.in = in;
        this.out = out;
    }

    /**
     * Запуск. Команды:
     * <pre>
     * play       [--rules russian|international] [--seed N] [--white human|random|minimax|parallel]
     *            [--black ...] [--depth N] [--threads N] [--load файл.json] [--journal файл.txt]
     * tournament [--rules ...] [--seed N] [--games N] [--depth N] [--threads N] [--max-plies N]
     * </pre>
     * Без команды выполняется {@code play}.
     *
     * @param args аргументы командной строки
     * @return код завершения: 0 — успех, 1 — ошибка ввода-вывода, 2 — ошибка в аргументах
     */
    public int run(String[] args) {
        try {
            boolean hasCommand = args.length > 0 && !args[0].startsWith("--");
            String command = hasCommand ? args[0] : "play";
            Map<String, String> options = parseOptions(args, hasCommand ? 1 : 0);
            switch (command) {
                case "play" -> play(options);
                case "tournament" -> tournament(options);
                default -> throw new IllegalArgumentException("Неизвестная команда: " + command);
            }
            return 0;
        } catch (IllegalArgumentException e) {
            out.println("Ошибка: " + e.getMessage());
            return 2;
        } catch (IOException e) {
            out.println("Ошибка ввода-вывода: " + e.getMessage());
            return 1;
        }
    }

    private static Map<String, String> parseOptions(String[] args, int from) {
        Map<String, String> options = new HashMap<>();
        for (int i = from; i < args.length; i += 2) {
            if (!args[i].startsWith("--") || i + 1 >= args.length) {
                throw new IllegalArgumentException("Ожидалось --имя значение, а получено: " + args[i]);
            }
            options.put(args[i].substring(2), args[i + 1]);
        }
        return options;
    }

    // ---------- партия ----------

    private void play(Map<String, String> options) throws IOException {
        int depth = Integer.parseInt(options.getOrDefault("depth", "4"));
        int threads = Integer.parseInt(options.getOrDefault("threads", "4"));
        Game game = options.containsKey("load")
                ? GameStorage.load(Path.of(options.get("load")))
                : new Game(RuleSets.byName(options.getOrDefault("rules", "russian")),
                Long.parseLong(options.getOrDefault("seed", "1")));
        Map<Color, Bot> bots = new EnumMap<>(Color.class);
        for (Color color : Color.values()) {
            String kind = options.getOrDefault(color == Color.WHITE ? "white" : "black", "human");
            if (!kind.equals("human")) {
                bots.put(color, Bots.create(kind, depth, threads));
            }
        }
        out.println("Правила: " + game.rules().name() + ", зерно: " + game.random().seed());
        out.println(view.board(game.position()));
        while (!game.isOver()) {
            Bot bot = bots.get(game.sideToMove());
            if (bot != null) {
                show(game.play(bot.choose(game)), game);
            } else if (!humanTurn(game, bots)) {
                break;
            }
        }
        if (options.containsKey("journal")) {
            writeJournal(game, options.get("journal"));
        }
    }

    /** @return false, если игрок хочет выйти или ввод закончился */
    private boolean humanTurn(Game game, Map<Color, Bot> bots) {
        out.print("Ход: " + view.colorName(game.sideToMove())
                + " (ход вида c3-d4; moves, undo, save файл, journal файл, quit) > ");
        out.flush();
        if (!in.hasNextLine()) {
            return false;
        }
        String line = in.nextLine().trim();
        if (line.equals("quit")) {
            return false;
        } else if (line.equals("moves")) {
            out.println(game.legalMoves().stream().map(Move::notation).collect(Collectors.joining(", ")));
        } else if (line.equals("undo")) {
            undo(game, bots);
        } else if (line.startsWith("save ")) {
            command(() -> GameStorage.save(game, Path.of(line.substring(5).trim())), "Партия сохранена");
        } else if (line.startsWith("journal ")) {
            command(() -> writeJournal(game, line.substring(8).trim()), "");
        } else {
            try {
                show(game.play(line), game);
            } catch (IllegalMoveException e) {
                out.println("Ошибка: " + e.getMessage());
            }
        }
        return true;
    }

    /** Отмена: откатываем, пока очередь не вернётся к человеку (ходы ботов отменяются вместе). */
    private void undo(Game game, Map<Color, Bot> bots) {
        if (game.journal().isEmpty()) {
            out.println("Нечего отменять");
            return;
        }
        List<GameEvent> events = new ArrayList<>();
        do {
            events.addAll(game.undo());
        } while (!game.journal().isEmpty() && bots.containsKey(game.sideToMove()));
        show(events, game);
    }

    @FunctionalInterface
    private interface IoAction {
        void run() throws IOException;
    }

    private void command(IoAction action, String successMessage) {
        try {
            action.run();
            if (!successMessage.isEmpty()) {
                out.println(successMessage);
            }
        } catch (IOException | IllegalArgumentException e) {
            out.println("Ошибка: " + e.getMessage());
        }
    }

    private void writeJournal(Game game, String file) throws IOException {
        JournalFile.write(game, Path.of(file));
        out.println("Журнал записан: " + file);
    }

    private void show(List<GameEvent> events, Game game) {
        events.forEach(e -> out.println(view.event(e)));
        out.println(view.board(game.position()));
    }

    // ---------- турнир ----------

    private void tournament(Map<String, String> options) {
        int depth = Integer.parseInt(options.getOrDefault("depth", "3"));
        int games = Integer.parseInt(options.getOrDefault("games", "2"));
        int threads = Integer.parseInt(options.getOrDefault("threads", "4"));
        int maxPlies = Integer.parseInt(options.getOrDefault("max-plies", "200"));
        long seed = Long.parseLong(options.getOrDefault("seed", "1"));
        RuleSet rules = RuleSets.byName(options.getOrDefault("rules", "russian"));

        Map<String, Supplier<Bot>> bots = new LinkedHashMap<>();
        bots.put("random", RandomBot::new);
        bots.put("minimax-1", () -> new MinimaxBot(1));
        bots.put("minimax-" + depth, () -> new MinimaxBot(depth));

        out.println("Турнир: правила " + rules.name() + ", зерно " + seed + ", партий на пару " + games
                + ", потоков " + threads);
        List<Tournament.MatchResult> results = new Tournament(rules.name(), seed, maxPlies).run(bots, games, threads);
        results.forEach(r -> out.println(r.white() + " - " + r.black() + ": " + r.result() + ", полуходов " + r.plies()
                + r.winner().map(w -> ", победил " + w).orElse("")));
        out.println(view.standings(Tournament.standings(results)));
    }
}
