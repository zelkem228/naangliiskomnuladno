package checkers.game;

import checkers.model.Color;
import checkers.model.EndReason;
import checkers.model.GameEvent;
import checkers.model.Move;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Result;
import checkers.model.Square;
import checkers.rules.RuleSet;
import checkers.util.SeededRandom;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Партия: позиция, журнал ходов, счётчики для ничьей и итог.
 * Класс ничего не печатает: {@link #play(Move)} возвращает список событий,
 * а состояние можно прочитать методами доступа.
 * Отмену хода обеспечивает паттерн «Снимок» (Memento): перед каждым ходом партия
 * запоминает {@link Snapshot}, а {@link #undo()} возвращает последний.
 * Объект не потокобезопасен: одну партию ведёт один поток.
 */
public final class Game {
    /** Снимок состояния до хода: всё, что ход может изменить, кроме журнала. */
    private record Snapshot(Position position, int quietPlies, Result result, EndReason reason) {
    }

    private final RuleSet rules;
    private final Position start;
    private final SeededRandom random;
    private final List<Move> journal = new ArrayList<>();
    private final Map<String, Integer> seen = new HashMap<>();
    private final Deque<Snapshot> history = new ArrayDeque<>();
    private Position position;
    private List<Move> legal;
    private int quietPlies;
    private Result result = Result.ONGOING;
    private EndReason reason = EndReason.NONE;

    /**
     * Партия из стандартной расстановки.
     *
     * @param rules правила
     * @param seed  зерно генератора случайных чисел
     */
    public Game(RuleSet rules, long seed) {
        this(rules, rules.initialPosition(), new SeededRandom(seed));
    }

    /**
     * Партия из произвольной позиции.
     *
     * @param rules правила
     * @param start начальная позиция
     * @param seed  зерно генератора
     */
    public Game(RuleSet rules, Position start, long seed) {
        this(rules, start, new SeededRandom(seed));
    }

    /**
     * Партия из произвольной позиции с готовым генератором (так восстанавливают сохранённую партию).
     *
     * @param rules  правила
     * @param start  начальная позиция
     * @param random генератор партии
     * @throws IllegalArgumentException если размер доски не совпадает с правилами
     */
    public Game(RuleSet rules, Position start, SeededRandom random) {
        if (start.size() != rules.boardSize()) {
            throw new IllegalArgumentException("Правила " + rules.name() + " требуют доску "
                    + rules.boardSize() + "x" + rules.boardSize() + ", а дана " + start.size());
        }
        this.rules = rules;
        this.start = start;
        this.random = random;
        this.position = start;
        this.seen.put(start.key(), 1);
        this.legal = rules.legalMoves(start);
        evaluateEnd();
    }

    /**
     * Правила партии.
     *
     * @return правила партии
     */
    public RuleSet rules() {
        return rules;
    }

    /**
     * Текущая позиция.
     *
     * @return текущая позиция
     */
    public Position position() {
        return position;
    }

    /**
     * Позиция, с которой началась партия.
     *
     * @return позиция, с которой началась партия
     */
    public Position startPosition() {
        return start;
    }

    /**
     * Сторона, которая ходит.
     *
     * @return сторона, которая ходит
     */
    public Color sideToMove() {
        return position.side();
    }

    /**
     * Генератор случайных чисел партии (единственный источник случайности).
     *
     * @return генератор случайных чисел партии (единственный источник случайности)
     */
    public SeededRandom random() {
        return random;
    }

    /**
     * Итог партии или {@link Result#ONGOING}.
     *
     * @return итог партии или {@link Result#ONGOING}
     */
    public Result result() {
        return result;
    }

    /**
     * Причина окончания или {@link EndReason#NONE}.
     *
     * @return причина окончания или {@link EndReason#NONE}
     */
    public EndReason endReason() {
        return reason;
    }

    /**
     * Проверяет, верно ли, что партия окончена.
     *
     * @return {@code true}, если партия окончена
     */
    public boolean isOver() {
        return result != Result.ONGOING;
    }

    /**
     * Сделанные ходы по порядку (только для чтения).
     *
     * @return сделанные ходы по порядку (только для чтения)
     */
    public List<Move> journal() {
        return Collections.unmodifiableList(journal);
    }

    /**
     * Последний сделанный ход, если он есть.
     *
     * @return последний сделанный ход, если он есть
     */
    public Optional<Move> lastMove() {
        return journal.isEmpty() ? Optional.empty() : Optional.of(journal.get(journal.size() - 1));
    }

    /**
     * Допустимые ходы; пусто, если партия окончена.
     *
     * @return допустимые ходы; пусто, если партия окончена
     */
    public List<Move> legalMoves() {
        return isOver() ? List.of() : Collections.unmodifiableList(legal);
    }

    /**
     * Ищет допустимый ход по записи. Разделители {@code -}, {@code :} и {@code x} равноценны.
     * Можно указать только начало и конец ({@code c3-e5}), если такой ход единственный.
     *
     * @param text запись хода
     * @return ход, если нашёлся однозначно
     */
    public Optional<Move> findMove(String text) {
        String wanted = normalize(text);
        List<Move> moves = legalMoves();
        for (Move move : moves) {
            if (normalize(move.notation()).equals(wanted)) {
                return Optional.of(move);
            }
        }
        String[] parts = wanted.split("-");
        String from = parts[0];
        String to = parts[parts.length - 1];
        List<Move> byEnds = moves.stream()
                .filter(m -> m.from().toString().equals(from) && m.to().toString().equals(to))
                .toList();
        return byEnds.size() == 1 ? Optional.of(byEnds.get(0)) : Optional.empty();
    }

    private static String normalize(String text) {
        return text.trim().toLowerCase().replace(':', '-').replace('x', '-');
    }

    /**
     * Делает ход по записи.
     *
     * @param text запись хода, см. {@link #findMove(String)}
     * @return события хода
     * @throws IllegalStateException  если партия уже окончена
     * @throws IllegalMoveException если такого допустимого хода нет
     */
    public List<GameEvent> play(String text) {
        if (isOver()) {
            throw new IllegalStateException("Партия уже окончена: " + result);
        }
        Move move = findMove(text).orElseThrow(() -> new IllegalMoveException("Недопустимый ход: " + text));
        return play(move);
    }

    /**
     * Делает ход.
     *
     * @param move ход, который должен входить в {@link #legalMoves()}
     * @return события: ход, побитые шашки, превращение, окончание партии
     * @throws IllegalStateException если партия уже окончена
     * @throws IllegalMoveException  если ход недопустим
     */
    public List<GameEvent> play(Move move) {
        if (isOver()) {
            throw new IllegalStateException("Партия уже окончена: " + result);
        }
        if (!legal.contains(move)) {
            throw new IllegalMoveException("Недопустимый ход: " + move);
        }
        Color mover = position.side();
        history.push(new Snapshot(position, quietPlies, result, reason));
        List<GameEvent> events = new ArrayList<>();
        events.add(new GameEvent.MoveMade(mover, move));
        for (Square victim : move.captured()) {
            events.add(new GameEvent.PieceCaptured(mover, victim, position.get(victim)));
        }
        if (move.promotes()) {
            events.add(new GameEvent.Promoted(mover, move.to()));
        }
        Piece moving = position.get(move.from());
        quietPlies = (!moving.isKing() || move.isCapture()) ? 0 : quietPlies + 1;
        position = position.apply(move);
        journal.add(move);
        seen.merge(position.key(), 1, Integer::sum);
        legal = rules.legalMoves(position);
        evaluateEnd().ifPresent(events::add);
        return events;
    }

    /**
     * Отменяет последний ход (в том числе ход, которым закончилась партия).
     * Генератор случайных чисел не откатывается.
     *
     * @return событие {@link GameEvent.MoveUndone}
     * @throws IllegalStateException если ходов ещё не было
     */
    public List<GameEvent> undo() {
        if (history.isEmpty()) {
            throw new IllegalStateException("Нет ходов для отмены");
        }
        Move undone = journal.remove(journal.size() - 1);
        seen.computeIfPresent(position.key(), (key, count) -> count == 1 ? null : count - 1);
        Snapshot snapshot = history.pop();
        position = snapshot.position();
        quietPlies = snapshot.quietPlies();
        result = snapshot.result();
        reason = snapshot.reason();
        legal = rules.legalMoves(position);
        return List.of(new GameEvent.MoveUndone(position.side(), undone));
    }

    private Optional<GameEvent.GameFinished> evaluateEnd() {
        if (legal.isEmpty()) {
            return finish(Result.winFor(position.side().opposite()), EndReason.NO_MOVES);
        }
        if (seen.get(position.key()) >= rules.repetitionLimit()) {
            return finish(Result.DRAW, EndReason.REPETITION);
        }
        if (quietPlies >= rules.quietPliesLimit()) {
            return finish(Result.DRAW, EndReason.QUIET_MOVES);
        }
        return Optional.empty();
    }

    private Optional<GameEvent.GameFinished> finish(Result newResult, EndReason newReason) {
        result = newResult;
        reason = newReason;
        return Optional.of(new GameEvent.GameFinished(newResult, newReason));
    }
}
