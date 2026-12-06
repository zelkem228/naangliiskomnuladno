package checkers.bot;

/**
 * Фабрика ботов по названию (паттерн «Фабрика»).
 */
public final class Bots {
    private Bots() {
    }

    /**
     * Новый бот.
     *
     * @param kind    {@code random}, {@code minimax} или {@code parallel}
     * @param depth   глубина перебора (для минимакса и параллельного)
     * @param threads число потоков (для параллельного)
     * @return новый бот
     * @throws IllegalArgumentException если такого бота нет
     */
    public static Bot create(String kind, int depth, int threads) {
        return switch (kind) {
            case "random" -> new RandomBot();
            case "minimax" -> new MinimaxBot(depth);
            case "parallel" -> new ParallelMinimaxBot(depth, threads);
            default -> throw new IllegalArgumentException("Неизвестный бот: " + kind);
        };
    }
}
