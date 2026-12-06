package checkers.bot;

import checkers.game.Game;
import checkers.model.Color;
import checkers.model.Move;

/**
 * Игрок-компьютер (паттерн «Стратегия»: способ выбора хода подменяется).
 * Бот не хранит состояния партии: всё, что нужно, берёт из переданной {@link Game},
 * в том числе генератор случайных чисел.
 */
public interface Bot {

    /**
     * Название бота для журнала и турнирной таблицы.
     *
     * @return название бота для журнала и турнирной таблицы
     */
    String name();

    /**
     * Выбирает ход в текущей позиции партии. Сам ход не делает.
     *
     * @param game партия, в которой сейчас очередь этого бота
     * @return допустимый ход
     * @throws IllegalStateException если ходов нет
     */
    Move choose(Game game);

    /**
     * Разыгрывает партию двумя ботами до конца или до заданного числа полуходов.
     *
     * @param game     партия (изменяется)
     * @param white    бот за белых
     * @param black    бот за чёрных
     * @param maxPlies максимум полуходов, которые будут сделаны в этом вызове
     * @return сколько полуходов сделано
     */
    static int playOut(Game game, Bot white, Bot black, int maxPlies) {
        int made = 0;
        while (!game.isOver() && made < maxPlies) {
            Bot bot = game.sideToMove() == Color.WHITE ? white : black;
            game.play(bot.choose(game));
            made++;
        }
        return made;
    }
}
