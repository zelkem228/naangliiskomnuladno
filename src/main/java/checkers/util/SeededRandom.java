package checkers.util;

import java.util.Random;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Единственный источник случайности в партии. Задаётся зерном, поэтому одно зерно
 * даёт одну и ту же партию. Дополнительно считает шаги генератора: по зерну и числу
 * шагов состояние восстанавливается без потерь (нужно для сохранения партии).
 */
public final class SeededRandom extends Random {
    /** Версия сериализации (класс наследует Serializable от Random). */
    private static final long serialVersionUID = 1L;

    /** Зерно, с которым создан генератор. */
    private final long seed;
    /** Сколько раз генератор сделал шаг. */
    private final AtomicLong steps = new AtomicLong();

    /**
     * Новый генератор.
     *
     * @param seed зерно
     */
    public SeededRandom(long seed) {
        super(seed);
        this.seed = seed;
    }

    /**
     * Восстанавливает генератор: создаёт его и пропускает уже сделанные шаги.
     *
     * @param seed  зерно
     * @param steps сколько шагов было сделано
     */
    public SeededRandom(long seed, long steps) {
        this(seed);
        for (long i = 0; i < steps; i++) {
            next(1);
        }
    }

    @Override
    protected int next(int bits) {
        steps.incrementAndGet();
        return super.next(bits);
    }

    /**
     * Зерно.
     *
     * @return зерно
     */
    public long seed() {
        return seed;
    }

    /**
     * Сколько раз генератор делал шаг.
     *
     * @return сколько раз генератор делал шаг
     */
    public long steps() {
        return steps.get();
    }
}
