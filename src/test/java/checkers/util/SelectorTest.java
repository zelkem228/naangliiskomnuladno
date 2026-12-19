package checkers.util;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class SelectorTest {

    @Test
    @DisplayName("allMax работает с подтипами и общей функцией ключа (? extends T, ? super T)")
    void allMaxWithWildcards() {
        List<Integer> numbers = List.of(3, 9, 9, 1);
        java.util.function.ToIntFunction<Number> key = Number::intValue; // ключ для супертипа
        List<Number> best = Selector.<Number>allMax(numbers, key);
        assertEquals(List.of(9, 9), best);
    }

}
