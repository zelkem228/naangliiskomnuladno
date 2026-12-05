package checkers.rules;

import checkers.model.Board;
import checkers.model.Color;
import checkers.model.Move;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Square;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Общий движок: ищет простые ходы и все цепочки взятий. Различия правил приходят
 * через {@link RuleSet}. Класс не имеет состояния, поэтому безопасен для нескольких потоков.
 */
final class MoveGenerator {
    private static final int[][] DIRECTIONS = {{1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private MoveGenerator() {
    }

    static List<Move> legalMoves(Position position, RuleSet rules) {
        List<Square> mine = position.pieces(position.side()).collect(Collectors.toList());
        List<Move> captures = mine.stream()
                .flatMap(from -> capturesFrom(position, from, rules).stream())
                .collect(Collectors.toList());
        if (!captures.isEmpty()) {
            return rules.selectCaptures(captures); // взятие обязательно
        }
        return mine.stream()
                .flatMap(from -> simpleMovesFrom(position, from).stream())
                .collect(Collectors.toList());
    }

    private static int promotionRow(int boardSize, Color color) {
        return color == Color.WHITE ? boardSize - 1 : 0;
    }

    static List<Move> simpleMovesFrom(Position position, Square from) {
        Piece piece = position.get(from);
        int promoRow = promotionRow(position.size(), piece.color());
        List<Move> moves = new ArrayList<>();
        if (piece.isKing()) {
            for (int[] d : DIRECTIONS) {
                Square to = from.plus(d[0], d[1]);
                while (position.inside(to) && position.get(to) == null) {
                    moves.add(new Move(List.of(from, to), List.of(), false));
                    to = to.plus(d[0], d[1]);
                }
            }
        } else {
            for (int dCol : new int[]{-1, 1}) {
                Square to = from.plus(piece.color().forward(), dCol);
                if (position.inside(to) && position.get(to) == null) {
                    moves.add(new Move(List.of(from, to), List.of(), to.row() == promoRow));
                }
            }
        }
        return moves;
    }

    static List<Move> capturesFrom(Position position, Square from, RuleSet rules) {
        Piece piece = position.get(from);
        Board work = position.boardCopy();
        work.set(from, null); // шашка «в руке» не мешает сама себе
        ChainSearch search = new ChainSearch(work, piece.color(), !piece.isKing(), rules,
                promotionRow(position.size(), piece.color()));
        search.path.add(from);
        return search.continueFrom(from, piece.isKing());
    }

    /**
     * Рекурсивный поиск цепочки взятий одной шашки.
     * Побитые шашки остаются на доске до конца хода: через них нельзя ни прыгнуть
     * второй раз, ни пройти (так называемый «турецкий удар»). Это же гарантирует,
     * что поиск конечен: каждый прыжок берёт новую шашку.
     */
    private static final class ChainSearch {
        private final Board board;
        private final Color color;
        private final RuleSet rules;
        private final boolean startedAsMan;
        private final int promotionRow;
        private final List<Square> path = new ArrayList<>();
        private final Set<Square> captured = new LinkedHashSet<>();

        ChainSearch(Board board, Color color, boolean startedAsMan, RuleSet rules, int promotionRow) {
            this.board = board;
            this.color = color;
            this.startedAsMan = startedAsMan;
            this.rules = rules;
            this.promotionRow = promotionRow;
        }

        /**
         * Все продолжения взятия из клетки {@code at}.
         *
         * @param at   где сейчас стоит бьющая шашка
         * @param king бьёт ли она сейчас как дамка
         * @return полные ходы-цепочки; пусто, если бить больше нечего
         */
        List<Move> continueFrom(Square at, boolean king) {
            List<Move> result = new ArrayList<>();
            for (int[] d : DIRECTIONS) {
                Square victim = at.plus(d[0], d[1]);
                if (king) { // дамка скользит до первой занятой клетки
                    while (board.inside(victim) && board.get(victim) == null) {
                        victim = victim.plus(d[0], d[1]);
                    }
                }
                if (!board.inside(victim)) {
                    continue;
                }
                Piece target = board.get(victim);
                if (target == null || target.color() == color || captured.contains(victim)) {
                    continue;
                }
                List<Square> landings = landingsBehind(victim, d, king);
                if (landings.isEmpty()) {
                    continue;
                }
                result.addAll(captureAndContinue(victim, landings, king));
            }
            return result;
        }

        /** Клетки, на которые можно приземлиться за побитой шашкой. */
        private List<Square> landingsBehind(Square victim, int[] d, boolean king) {
            List<Square> landings = new ArrayList<>();
            Square land = victim.plus(d[0], d[1]);
            while (board.inside(land) && board.get(land) == null) {
                landings.add(land);
                if (!king) {
                    break; // простая шашка встаёт сразу за побитой
                }
                land = land.plus(d[0], d[1]);
            }
            return landings;
        }

        private List<Move> captureAndContinue(Square victim, List<Square> landings, boolean king) {
            captured.add(victim);
            List<Move> withContinuation = new ArrayList<>();
            List<Move> endingHere = new ArrayList<>();
            for (Square land : landings) {
                path.add(land);
                // Промежуточное превращение: русские правила делают шашку дамкой сразу,
                // международные — нет (дамкой станет, только если ход закончится на последнем ряду).
                boolean kingNow = king || (rules.promoteDuringCapture() && land.row() == promotionRow);
                List<Move> next = continueFrom(land, kingNow);
                if (next.isEmpty()) {
                    boolean promotes = startedAsMan && (kingNow || land.row() == promotionRow);
                    endingHere.add(new Move(path, List.copyOf(captured), promotes));
                } else {
                    withContinuation.addAll(next);
                }
                path.remove(path.size() - 1);
            }
            captured.remove(victim);
            // Бить нужно до конца: если с какой-то посадочной клетки можно продолжить,
            // остановиться на другой посадочной клетке нельзя.
            return withContinuation.isEmpty() ? endingHere : withContinuation;
        }
    }
}
