package checkers.util;

import java.util.Collection;
import java.util.List;
import java.util.OptionalInt;
import java.util.Random;
import java.util.function.ToIntFunction;
import java.util.stream.Collectors;

/**
 * Обобщённые помощники выбора. Один и тот же код нужен и правилам (оставить
 * только взятия с максимальным числом побитых), и ботам (оставить ходы с лучшей оценкой).
 */
public final class Selector {
    private Selector() {
    }

    /**
     * Все элементы с максимальным значением ключа, в исходном порядке.
     * Подстановочные знаки: коллекция только отдаёт элементы ({@code ? extends T}),
     * функция ключа только принимает их ({@code ? super T}).
     *
     * @param items элементы
     * @param key   числовой ключ элемента
     * @param <T>   тип элементов
     * @return список лучших; пустой, если {@code items} пуст
     */
    public static <T> List<T> allMax(Collection<? extends T> items, ToIntFunction<? super T> key) {
        OptionalInt max = items.stream().mapToInt(key).max();
        if (max.isEmpty()) {
            return List.of();
        }
        int best = max.getAsInt();
        return items.stream()
                .filter(item -> key.applyAsInt(item) == best)
                .collect(Collectors.<T>toList());
    }

    /**
     * Случайный элемент списка.
     *
     * @param items  непустой список
     * @param random генератор (в играх это генератор партии с зерном)
     * @param <T>    тип элементов
     * @return выбранный элемент
     * @throws IllegalArgumentException если список пуст
     */
    public static <T> T pickRandom(List<? extends T> items, Random random) {
        if (items.isEmpty()) {
            throw new IllegalArgumentException("Нечего выбирать: список пуст");
        }
        return items.get(random.nextInt(items.size()));
    }
}
