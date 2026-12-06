package checkers.bot;

import checkers.model.Move;
import checkers.model.Position;
import checkers.rules.RuleSet;
import checkers.util.Scored;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

/**
 * Параллельный перебор: каждый ход из корня оценивается отдельной задачей в пуле потоков
 * ({@link ExecutorService}, {@link Callable}, {@link Future}).
 * <p>
 * Почему результат тот же, что у {@link MinimaxBot}:
 * <ul>
 *   <li>оценка хода — чистая функция от (позиция, ход); позиция неизменяема, правила и
 *       генератор ходов без состояния, общий счётчик позиций атомарный;</li>
 *   <li>результаты собираются в порядке отправки задач, а не в порядке завершения;</li>
 *   <li>случайный выбор среди равных ходов делается позже, в одном потоке, генератором партии.</li>
 * </ul>
 * Меняется только время работы.
 */
public class ParallelMinimaxBot extends MinimaxBot {
    private final int threads;

    /**
     * Создаёт параллельного бота.
     *
     * @param depth   глубина перебора, не меньше 1
     * @param threads число потоков, не меньше 1
     */
    public ParallelMinimaxBot(int depth, int threads) {
        super(depth);
        if (threads < 1) {
            throw new IllegalArgumentException("Число потоков должно быть не меньше 1: " + threads);
        }
        this.threads = threads;
    }

    @Override
    public String name() {
        return "parallel-" + depth() + "x" + threads;
    }

    @Override
    protected List<Scored<Move>> scoreAll(Position position, RuleSet rules, List<Move> moves) {
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        try {
            List<Future<Scored<Move>>> futures = new ArrayList<>();
            for (Move move : moves) {
                Callable<Scored<Move>> task = () -> new Scored<>(move, score(position, rules, move));
                futures.add(pool.submit(task));
            }
            List<Scored<Move>> result = new ArrayList<>();
            for (Future<Scored<Move>> future : futures) {
                result.add(future.get()); // в порядке отправки
            }
            return result;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new IllegalStateException("Перебор прерван", e);
        } catch (ExecutionException e) {
            throw new IllegalStateException("Ошибка в потоке перебора", e.getCause());
        } finally {
            pool.shutdown();
        }
    }
}
