package checkers.rules;

import checkers.model.Board;
import checkers.model.Color;
import checkers.model.Move;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Square;

import java.util.List;

/**
 * Набор правил (паттерн «Стратегия»). Движок поиска ходов один на всех
 * ({@link MoveGenerator}); всё, чем русские и международные шашки отличаются,
 * вынесено сюда. Чтобы добавить новые правила, достаточно написать ещё одну реализацию.
 */
public interface RuleSet {

    /**
     * Короткое имя правил для файлов и командной строки.
     *
     * @return короткое имя правил для файлов и командной строки
     */
    String name();

    /**
     * Сторона доски.
     *
     * @return сторона доски
     */
    int boardSize();

    /**
     * Сколько рядов шашек у каждой стороны в начале партии.
     *
     * @return сколько рядов шашек у каждой стороны в начале партии
     */
    int rowsPerSide();

    /**
     * Что происходит, когда простая шашка во время взятия достигает последнего ряда.
     *
     * @return {@code true}: сразу становится дамкой и продолжает бить как дамка
     *         (русские); {@code false}: остаётся простой, дамкой станет, только если
     *         закончит ход на последнем ряду (международные)
     */
    boolean promoteDuringCapture();

    /**
     * Выбор среди найденных взятий. Взятие обязательно в обоих наборах правил,
     * но международные правила требуют ещё и бить максимально много шашек.
     *
     * @param captures все возможные взятия (непустой список)
     * @return взятия, из которых игрок вправе выбирать
     */
    List<Move> selectCaptures(List<Move> captures);

    /**
     * Сколько полуходов подряд можно ходить только дамками без взятий, прежде чем объявят ничью.
     *
     * @return сколько полуходов подряд можно ходить только дамками без взятий, прежде чем объявят ничью
     */
    int quietPliesLimit();

    /**
     * Сколько раз должна повториться позиция для ничьей.
     *
     * @return сколько раз должна повториться позиция для ничьей
     */
    default int repetitionLimit() {
        return 3;
    }

    /**
     * Начальная расстановка: шашки на тёмных клетках первых и последних {@link #rowsPerSide()} рядов.
     *
     * @return позиция, ходят белые
     */
    default Position initialPosition() {
        int n = boardSize();
        Board board = new Board(n);
        for (int row = 0; row < rowsPerSide(); row++) {
            for (int col = 0; col < n; col++) {
                Square white = new Square(row, col);
                if (white.isDark()) {
                    board.set(white, Piece.WHITE_MAN);
                }
                Square black = new Square(n - 1 - row, col);
                if (black.isDark()) {
                    board.set(black, Piece.BLACK_MAN);
                }
            }
        }
        return new Position(board, Color.WHITE);
    }

    /**
     * Все допустимые ходы стороны, которая ходит. Если есть взятие — только взятия.
     *
     * @param position позиция
     * @return допустимые ходы в детерминированном порядке; пусто, если ходить нечем
     */
    default List<Move> legalMoves(Position position) {
        return MoveGenerator.legalMoves(position, this);
    }
}
