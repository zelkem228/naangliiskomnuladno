package checkers.bot;

import checkers.game.Game;
import checkers.model.Color;
import checkers.model.Move;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Square;
import checkers.rules.RuleSet;
import checkers.util.Scored;
import checkers.util.Selector;

import java.util.List;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Collectors;

/**
 * Бот с перебором: негамакс с альфа-бета отсечением на заданную глубину.
 * Оценка позиции — материал (простая 100, дамка 300) плюс небольшой бонус за продвижение.
 * Повторение позиций и правило ходов дамками в переборе не учитываются.
 * <p>
 * Выбор хода устроен как «шаблонный метод»: {@link #choose(Game)} оценивает все ходы
 * через {@link #scoreAll}, оставляет лучшие и среди равных выбирает случайный ход
 * генератором партии. Подкласс может изменить только способ оценки (так сделан параллельный бот).
 * Оценка каждого хода — чистая функция от позиции и хода (каждый ход считается с полным окном
 * поиска), поэтому порядок и способ вычисления на результат не влияют.
 */
public class MinimaxBot implements Bot {
    private static final int WIN = 100_000;
    private static final int INF = 1_000_000;

    private final int depth;
    private final AtomicLong nodes = new AtomicLong();

    /**
     * Создаёт бота с перебором на заданную глубину.
     *
     * @param depth глубина перебора в полуходах, не меньше 1
     */
    public MinimaxBot(int depth) {
        if (depth < 1) {
            throw new IllegalArgumentException("Глубина перебора должна быть не меньше 1: " + depth);
        }
        this.depth = depth;
    }

    @Override
    public String name() {
        return "minimax-" + depth;
    }

    /**
     * Глубина перебора.
     *
     * @return глубина перебора
     */
    public int depth() {
        return depth;
    }

    /**
     * Сколько позиций бот просмотрел за всё время (счётчик атомарный: его.
     *
     * @return сколько позиций бот просмотрел за всё время (счётчик атомарный: его
     *         безопасно увеличивать из нескольких потоков)
     */
    public long nodes() {
        return nodes.get();
    }

    @Override
    public Move choose(Game game) {
        List<Move> moves = game.legalMoves();
        if (moves.isEmpty()) {
            throw new IllegalStateException("Нет допустимых ходов");
        }
        List<Scored<Move>> scored = scoreAll(game.position(), game.rules(), moves);
        List<Scored<Move>> best = Selector.allMax(scored, Scored::score);
        return Selector.pickRandom(best, game.random()).item();
    }

    /**
     * Оценивает каждый ход. Результат идёт в том же порядке, что и {@code moves}.
     *
     * @param position позиция, в которой выбирают ход
     * @param rules    правила
     * @param moves    допустимые ходы
     * @return ходы с оценками
     */
    protected List<Scored<Move>> scoreAll(Position position, RuleSet rules, List<Move> moves) {
        return moves.stream()
                .map(move -> new Scored<>(move, score(position, rules, move)))
                .collect(Collectors.toList());
    }

    /**
     * Оценка одного хода с точки зрения ходящего: чем больше, тем лучше.
     *
     * @param position позиция до хода
     * @param rules    правила
     * @param move     ход
     * @return оценка
     */
    protected final int score(Position position, RuleSet rules, Move move) {
        return -negamax(position.apply(move), rules, depth - 1, -INF, INF, 1);
    }

    private int negamax(Position position, RuleSet rules, int remaining, int alpha, int beta, int ply) {
        nodes.incrementAndGet();
        List<Move> moves = rules.legalMoves(position);
        if (moves.isEmpty()) {
            return -WIN + ply; // тому, кто должен ходить, ходить нечем: он проиграл
        }
        if (remaining == 0) {
            return evaluate(position);
        }
        int best = -INF;
        for (Move move : moves) {
            int value = -negamax(position.apply(move), rules, remaining - 1, -beta, -alpha, ply + 1);
            best = Math.max(best, value);
            alpha = Math.max(alpha, best);
            if (alpha >= beta) {
                break;
            }
        }
        return best;
    }

    /** Оценка с точки зрения стороны, которая ходит в позиции. */
    static int evaluate(Position position) {
        return position.squares().mapToInt(square -> signedValue(position, square)).sum();
    }

    private static int signedValue(Position position, Square square) {
        Piece piece = position.get(square);
        if (piece == null) {
            return 0;
        }
        int advance = piece.color() == Color.WHITE ? square.row() : position.size() - 1 - square.row();
        int value = piece.isKing() ? 300 : 100 + 2 * advance;
        return piece.color() == position.side() ? value : -value;
    }
}
