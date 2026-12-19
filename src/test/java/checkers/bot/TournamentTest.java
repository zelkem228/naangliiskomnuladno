package checkers.bot;

import checkers.bot.Tournament.MatchResult;
import checkers.bot.Tournament.Standing;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TournamentTest {

    private static Map<String, Supplier<Bot>> bots() {
        Map<String, Supplier<Bot>> bots = new LinkedHashMap<>();
        bots.put("random", RandomBot::new);             // ссылка на конструктор как Supplier
        bots.put("minimax-1", () -> new MinimaxBot(1));
        bots.put("minimax-3", () -> new MinimaxBot(3));
        return bots;
    }

    @Test
    @DisplayName("Результаты не зависят от числа потоков (1, 2, 8)")
    void sameResultsForAnyThreadCount() {
        Tournament tournament = new Tournament("russian", 100, 150);
        List<MatchResult> one = tournament.run(bots(), 2, 1);
        assertEquals(one, tournament.run(bots(), 2, 2));
        assertEquals(one, tournament.run(bots(), 2, 8));
    }

    @Test
    @DisplayName("Таблица: очки в сумме 2 за партию, победы+ничьи+поражения = сыгранные партии, отсортирована")
    void standingsAreConsistent() {
        List<MatchResult> results = new Tournament("russian", 7, 200).run(bots(), 3, 4);
        List<Standing> table = Tournament.standings(results);
        assertEquals(3, table.size());
        assertEquals(2 * results.size(), table.stream().mapToInt(Standing::points).sum());
        for (Standing s : table) {
            assertEquals(2 * 3 * 2, s.wins() + s.draws() + s.losses()); // 2 соперника, по 3 партии, за белых и чёрных
        }
        for (int i = 1; i < table.size(); i++) {
            assertTrue(table.get(i - 1).points() >= table.get(i).points());
        }
    }

}
