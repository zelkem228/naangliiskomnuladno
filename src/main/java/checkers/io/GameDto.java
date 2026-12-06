package checkers.io;

import java.util.List;

/**
 * Данные сохранённой партии в виде, удобном для JSON (простой класс с публичными полями
 * и конструктором без параметров, как того ждёт Jackson). Состояние партии
 * восстанавливается повтором {@link #moves} от {@link #startBoard}; поля
 * {@link #board}, {@link #sideToMove}, {@link #result}, {@link #endReason} служат
 * для чтения человеком и для проверки целостности файла.
 */
public class GameDto {
    /** Пустой конструктор нужен Jackson. */
    public GameDto() {
    }

    /** Имя набора правил, например {@code russian}. */
    public String rules;
    /** Зерно генератора случайных чисел. */
    public long seed;
    /** Сколько шагов генератор уже сделал. */
    public long rngSteps;
    /** Чей ход в начальной позиции: {@code WHITE} или {@code BLACK}. */
    public String startSide;
    /** Начальная расстановка, ряды сверху вниз, символы {@code . w W b B}. */
    public List<String> startBoard;
    /** Сделанные ходы в записи {@code c3-d4} или {@code c3:e5}. */
    public List<String> moves;
    /** Текущая расстановка (для чтения и проверки). */
    public List<String> board;
    /** Чей сейчас ход (для проверки). */
    public String sideToMove;
    /** Итог партии: {@code ONGOING}, {@code WHITE_WINS}, {@code BLACK_WINS}, {@code DRAW}. */
    public String result;
    /** Причина окончания партии. */
    public String endReason;
}
