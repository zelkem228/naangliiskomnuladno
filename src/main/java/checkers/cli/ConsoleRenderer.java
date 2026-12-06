package checkers.cli;

import checkers.model.Color;
import checkers.model.EndReason;
import checkers.bot.Tournament;
import checkers.model.GameEvent;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Result;
import checkers.model.Square;

import java.util.List;

/**
 * Превращает позиции и события механики в текст. Весь вывод партии находится здесь,
 * механика (пакеты model, rules, game) консоль не использует.
 */
public final class ConsoleRenderer {

    /** Создаёт отрисовщик (состояния у него нет). */
    public ConsoleRenderer() {
    }

    /**
     * Рисует доску с координатами. Символы: w/W — белые простая/дамка, b/B — чёрные,
     * точка — пустая тёмная клетка.
     *
     * @param position позиция
     * @return многострочный текст
     */
    public String board(Position position) {
        int n = position.size();
        StringBuilder sb = new StringBuilder();
        for (int r = n - 1; r >= 0; r--) {
            sb.append(String.format("%2d ", r + 1));
            for (int c = 0; c < n; c++) {
                Square square = new Square(r, c);
                Piece piece = position.get(square);
                sb.append(piece != null ? piece.symbol() : (square.isDark() ? '.' : ' ')).append(' ');
            }
            sb.append(r + 1).append('\n');
        }
        sb.append("   ");
        for (int c = 0; c < n; c++) {
            sb.append((char) ('a' + c)).append(' ');
        }
        return sb.toString();
    }

    /**
     * Название стороны по-русски.
     *
     * @param color цвет
     * @return название стороны по-русски
     */
    public String colorName(Color color) {
        return color == Color.WHITE ? "Белые" : "Чёрные";
    }

    /**
     * Строка журнала для события.
     *
     * @param event событие механики
     * @return текст одной строки
     */
    public String event(GameEvent event) {
        if (event instanceof GameEvent.MoveMade m) {
            return colorName(m.side()) + ": " + m.move();
        } else if (event instanceof GameEvent.PieceCaptured c) {
            return "  взята шашка на " + c.square();
        } else if (event instanceof GameEvent.Promoted p) {
            return "  дамка на " + p.square();
        } else if (event instanceof GameEvent.MoveUndone u) {
            return "Отменён ход: " + colorName(u.side()) + ": " + u.move();
        } else if (event instanceof GameEvent.GameFinished f) {
            return "Партия окончена: " + resultText(f.result()) + " (" + reasonText(f.reason()) + ")";
        }
        return event.toString();
    }

    /**
     * Турнирная таблица.
     *
     * @param table строки таблицы, лучшие сверху
     * @return текст таблицы
     */
    public String standings(List<Tournament.Standing> table) {
        StringBuilder sb = new StringBuilder(String.format("%-14s %7s %6s %11s %6s%n",
                "Бот", "Победы", "Ничьи", "Поражения", "Очки"));
        for (Tournament.Standing s : table) {
            sb.append(String.format("%-14s %7d %6d %11d %6d%n", s.bot(), s.wins(), s.draws(), s.losses(), s.points()));
        }
        return sb.toString().stripTrailing();
    }

    private String resultText(Result result) {
        return switch (result) {
            case WHITE_WINS -> "победили белые";
            case BLACK_WINS -> "победили чёрные";
            case DRAW -> "ничья";
            case ONGOING -> "партия продолжается";
        };
    }

    private String reasonText(EndReason reason) {
        return switch (reason) {
            case NO_MOVES -> "у соперника нет ходов";
            case REPETITION -> "троекратное повторение позиции";
            case QUIET_MOVES -> "слишком долго ходили только дамками";
            case NONE -> "";
        };
    }
}
