package checkers.rules;

import checkers.model.Move;

import java.util.List;

/**
 * Русские шашки: доска 8x8, по 12 шашек, простые шашки бьют назад, дамка «летающая».
 * Взятие обязательно, но выбирать можно любую цепочку (максимум не требуется),
 * бить нужно до конца. Простая шашка, дойдя при взятии до последнего ряда,
 * сразу становится дамкой и продолжает бить как дамка.
 * Упрощение: особые правила для трёх дамок против одной не реализованы.
 */
public class RussianRules implements RuleSet {

    /** Создаёт набор русских правил. */
    public RussianRules() {
    }

    @Override
    public String name() {
        return "russian";
    }

    @Override
    public int boardSize() {
        return 8;
    }

    @Override
    public int rowsPerSide() {
        return 3;
    }

    @Override
    public boolean promoteDuringCapture() {
        return true;
    }

    @Override
    public List<Move> selectCaptures(List<Move> captures) {
        return captures; // любое взятие допустимо
    }

    @Override
    public int quietPliesLimit() {
        return 30; // 15 ходов каждой стороны
    }
}
