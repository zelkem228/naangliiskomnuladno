package checkers.rules;

import checkers.model.Move;
import checkers.util.Selector;

import java.util.List;

/**
 * Международные шашки: доска 10x10, по 20 шашек, простые шашки бьют назад, дамка «летающая».
 * Обязательно бить максимальное число шашек. Простая шашка, прошедшая последний ряд
 * по ходу взятия и ушедшая с него, остаётся простой.
 * Упрощение: правило 16 ходов для окончаний не реализовано.
 */
public class InternationalRules implements RuleSet {

    /** Создаёт набор международных правил. */
    public InternationalRules() {
    }

    @Override
    public String name() {
        return "international";
    }

    @Override
    public int boardSize() {
        return 10;
    }

    @Override
    public int rowsPerSide() {
        return 4;
    }

    @Override
    public boolean promoteDuringCapture() {
        return false;
    }

    @Override
    public List<Move> selectCaptures(List<Move> captures) {
        return Selector.allMax(captures, move -> move.captured().size());
    }

    @Override
    public int quietPliesLimit() {
        return 50; // 25 ходов каждой стороны
    }
}
