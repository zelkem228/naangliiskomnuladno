package checkers.bot;

import checkers.game.Game;
import checkers.model.Result;
import checkers.rules.RuleSets;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.function.Function;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * Круговой турнир ботов: каждый с каждым за белых и за чёрных, по несколько партий.
 * Партии идут параллельно в пуле потоков, но результат от числа потоков не зависит:
 * <ul>
 *   <li>зерно {@code i}-й партии равно зерну турнира плюс {@code i} (порядок задач фиксирован),
 *       и у каждой партии свой генератор;</li>
 *   <li>каждой партии боты создаются заново ({@link Supplier}), общего изменяемого состояния нет;</li>
 *   <li>результаты собираются в порядке задач.</li>
 * </ul>
 */
public final class Tournament {

    /**
     * Итог одной партии турнира.
     *
     * @param white  имя бота за белых
     * @param black  имя бота за чёрных
     * @param result итог; партия, не закончившаяся за лимит полуходов, считается ничьей
     * @param plies  сколько полуходов сыграно
     */
    public record MatchResult(String white, String black, Result result, int plies) {
        /**
         * Имя победителя, если он есть.
         *
         * @return имя победителя, если он есть
         */
        public Optional<String> winner() {
            return switch (result) {
                case WHITE_WINS -> Optional.of(white);
                case BLACK_WINS -> Optional.of(black);
                default -> Optional.empty();
            };
        }
    }

    /**
     * Строка турнирной таблицы.
     *
     * @param bot    имя бота
     * @param wins   победы
     * @param draws  ничьи
     * @param losses поражения
     */
    public record Standing(String bot, int wins, int draws, int losses) {
        /**
         * Очки: победа 2, ничья 1.
         *
         * @return очки: победа 2, ничья 1
         */
        public int points() {
            return wins * 2 + draws;
        }
    }

    private final String rulesName;
    private final long seed;
    private final int maxPlies;

    /**
     * Создаёт турнир.
     *
     * @param rulesName имя правил, см. {@link RuleSets}
     * @param seed      зерно турнира
     * @param maxPlies  лимит полуходов в партии
     */
    public Tournament(String rulesName, long seed, int maxPlies) {
        RuleSets.byName(rulesName); // проверяем имя сразу
        if (maxPlies < 1) {
            throw new IllegalArgumentException("Лимит полуходов должен быть положительным: " + maxPlies);
        }
        this.rulesName = rulesName;
        this.seed = seed;
        this.maxPlies = maxPlies;
    }

    /**
     * Проводит турнир.
     *
     * @param bots         боты по названиям (порядок обхода задаёт порядок партий)
     * @param gamesPerPair партий на каждую упорядоченную пару (белые, чёрные)
     * @param threads      размер пула потоков
     * @return результаты всех партий в порядке проведения
     */
    public List<MatchResult> run(Map<String, Supplier<Bot>> bots, int gamesPerPair, int threads) {
        if (bots.size() < 2 || gamesPerPair < 1 || threads < 1) {
            throw new IllegalArgumentException("Нужно минимум два бота, одна партия на пару и один поток");
        }
        List<Callable<MatchResult>> tasks = new ArrayList<>();
        long gameSeed = seed;
        for (String white : bots.keySet()) {
            for (String black : bots.keySet()) {
                if (white.equals(black)) {
                    continue;
                }
                for (int g = 0; g < gamesPerPair; g++) {
                    tasks.add(task(white, black, bots.get(white), bots.get(black), gameSeed++));
                }
            }
        }
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<MatchResult> results = new ArrayList<>();
            for (Future<MatchResult> future : pool.invokeAll(tasks)) { // порядок как у задач
                results.add(future.get());
            }
            return results;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Турнир прерван", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Ошибка в партии турнира", e.getCause());
        } finally {
            pool.shutdown();
        }
    }

    private Callable<MatchResult> task(String white, String black, Supplier<Bot> whiteBot,
                                       Supplier<Bot> blackBot, long gameSeed) {
        return () -> {
            Game game = new Game(RuleSets.byName(rulesName), gameSeed);
            int plies = Bot.playOut(game, whiteBot.get(), blackBot.get(), maxPlies);
            Result result = game.isOver() ? game.result() : Result.DRAW;
            return new MatchResult(white, black, result, plies);
        };
    }

    /**
     * Турнирная таблица по результатам, лучшие сверху (при равенстве очков — по имени).
     *
     * @param results результаты партий
     * @return таблица
     */
    public static List<Standing> standings(List<MatchResult> results) {
        Map<String, Long> games = results.stream()
                .flatMap(r -> Stream.of(r.white(), r.black()))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        Map<String, Long> wins = results.stream()
                .map(MatchResult::winner)
                .flatMap(Optional::stream)
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        Map<String, Long> draws = results.stream()
                .filter(r -> r.result() == Result.DRAW)
                .flatMap(r -> Stream.of(r.white(), r.black()))
                .collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
        return games.keySet().stream()
                .map(name -> {
                    int w = wins.getOrDefault(name, 0L).intValue();
                    int d = draws.getOrDefault(name, 0L).intValue();
                    return new Standing(name, w, d, games.get(name).intValue() - w - d);
                })
                .sorted(Comparator.comparingInt(Standing::points).reversed().thenComparing(Standing::bot))
                .collect(Collectors.toList());
    }
}
