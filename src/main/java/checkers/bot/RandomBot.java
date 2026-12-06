package checkers.bot;

import checkers.game.Game;
import checkers.model.Move;
import checkers.util.Selector;

import java.util.List;

/**
 * Бот, который выбирает случайный допустимый ход. Случайность берётся только
 * из генератора партии, поэтому при одном зерне партия повторяется.
 */
public final class RandomBot implements Bot {

    /** Создаёт случайного бота. */
    public RandomBot() {
    }

    @Override
    public String name() {
        return "random";
    }

    @Override
    public Move choose(Game game) {
        List<Move> moves = game.legalMoves();
        if (moves.isEmpty()) {
            throw new IllegalStateException("Нет допустимых ходов");
        }
        return Selector.pickRandom(moves, game.random());
    }
}
