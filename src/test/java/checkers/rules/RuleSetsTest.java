package checkers.rules;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RuleSetsTest {

    @Test
    @DisplayName("Стратегии различаются именно тем, чем должны: превращение, лимиты ничьей")
    void strategiesDiffer() {
        RuleSet russian = new RussianRules();
        RuleSet international = new InternationalRules();
        assertTrue(russian.promoteDuringCapture());
        assertTrue(!international.promoteDuringCapture());
        assertEquals(30, russian.quietPliesLimit());
        assertEquals(50, international.quietPliesLimit());
        assertEquals(3, russian.repetitionLimit());
    }

}
