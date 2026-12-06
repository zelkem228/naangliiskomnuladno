package checkers.model;

/**
 * Событие, которое механика возвращает после хода. Механика ничего не печатает:
 * вывод строится отдельным слоем по этим событиям.
 */
public sealed interface GameEvent {

    /**
     * Ход сделан.
     *
     * @param side сторона, сделавшая ход
     * @param move сам ход
     */
    record MoveMade(Color side, Move move) implements GameEvent {
    }

    /**
     * Побита шашка.
     *
     * @param side   сторона, которая бьёт
     * @param square клетка побитой шашки
     * @param piece  побитая шашка
     */
    record PieceCaptured(Color side, Square square, Piece piece) implements GameEvent {
    }

    /**
     * Шашка стала дамкой.
     *
     * @param side   сторона
     * @param square клетка, на которой шашка остановилась
     */
    record Promoted(Color side, Square square) implements GameEvent {
    }

    /**
     * Партия окончена.
     *
     * @param result итог партии
     * @param reason причина
     */
    record GameFinished(Result result, EndReason reason) implements GameEvent {
    }

    /**
     * Ход отменён.
     *
     * @param side сторона, ход которой отменили (она снова должна ходить)
     * @param move отменённый ход
     */
    record MoveUndone(Color side, Move move) implements GameEvent {
    }
}
