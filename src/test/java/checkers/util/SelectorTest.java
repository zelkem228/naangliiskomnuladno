package checkers.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SelectorTest {

    @Test
    @DisplayName("allMax оставляет все равные максимумы в исходном порядке")
    void allMaxKeepsTies() {
        List<String> best = Selector.allMax(List.of("aa", "bb", "c", "dd"), String::length);
        assertEquals(List.of("aa", "bb", "dd"), best);
    }

    @Test
    @DisplayName("allMax пустой коллекции — пустой список")
    void allMaxOfEmpty() {
        assertTrue(Selector.allMax(List.<String>of(), String::length).isEmpty());
    }

    @Test
    @DisplayName("allMax работает с подтипами и общей функцией ключа (? extends T, ? super T)")
    void allMaxWithWildcards() {
        List<Integer> numbers = List.of(3, 9, 9, 1);
        java.util.function.ToIntFunction<Number> key = Number::intValue; // ключ для супертипа
        List<Number> best = Selector.<Number>allMax(numbers, key);
        assertEquals(List.of(9, 9), best);
    }

    @Test
    @DisplayName("pickRandom с одним зерном выбирает одно и то же")
    void pickRandomReproducible() {
        List<Integer> items = List.of(1, 2, 3, 4, 5, 6, 7, 8);
        List<Integer> first = new ArrayList<>();
        List<Integer> second = new ArrayList<>();
        SeededRandom a = new SeededRandom(11);
        SeededRandom b = new SeededRandom(11);
        for (int i = 0; i < 20; i++) {
            first.add(Selector.pickRandom(items, a));
            second.add(Selector.pickRandom(items, b));
        }
        assertEquals(first, second);
    }

    @Test
    @DisplayName("pickRandom из пустого списка — исключение")
    void pickRandomEmpty() {
        assertThrows(IllegalArgumentException.class, () -> Selector.pickRandom(List.of(), new SeededRandom(1)));
    }

    @Test
    @DisplayName("Генератор, восстановленный по зерну и числу шагов, продолжает ту же последовательность")
    void seededRandomRestore() {
        SeededRandom original = new SeededRandom(5);
        for (int i = 1; i <= 25; i++) {
            original.nextInt(i + 2); // разные границы: у nextInt бывает несколько шагов за вызов
        }
        SeededRandom restored = new SeededRandom(5, original.steps());
        assertEquals(original.steps(), restored.steps());
        for (int i = 0; i < 10; i++) {
            assertEquals(original.nextInt(1000), restored.nextInt(1000));
        }
    }

    @Test
    @DisplayName("Одинаковое зерно — одинаковая последовательность, разное — разная")
    void seedDeterminesSequence() {
        SeededRandom a = new SeededRandom(1);
        SeededRandom b = new SeededRandom(1);
        SeededRandom c = new SeededRandom(2);
        List<Integer> x = new ArrayList<>();
        List<Integer> y = new ArrayList<>();
        List<Integer> z = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            x.add(a.nextInt(1000));
            y.add(b.nextInt(1000));
            z.add(c.nextInt(1000));
        }
        assertEquals(x, y);
        assertTrue(!x.equals(z));
    }
}
