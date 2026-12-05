package checkers.util;

/**
 * Элемент с оценкой. Обобщённая запись: подходит и для ходов, и для чего угодно ещё.
 *
 * @param item  элемент
 * @param score оценка (больше — лучше)
 * @param <T>   тип элемента
 */
public record Scored<T>(T item, int score) {
}
