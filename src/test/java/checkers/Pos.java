package checkers;

import checkers.model.Board;
import checkers.model.Color;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Square;

/**
 * Помощник для тестов: собирает позицию из коротких записей шашек.
 * Запись состоит из символа шашки и клетки: {@code wc3} — белая простая на c3,
 * {@code Bh8} — чёрная дамка на h8.
 */
public final class Pos {
    private Pos() {
    }

    public static Position of(Color side, int size, String... pieces) {
        Board board = new Board(size);
        for (String token : pieces) {
            board.set(Square.parse(token.substring(1)), Piece.fromSymbol(token.charAt(0)));
        }
        return new Position(board, side);
    }
}
