package checkers.bot;

import checkers.bot.Tournament.MatchResult;
import checkers.bot.Tournament.Standing;
import checkers.model.Result;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
    @DisplayName("Число партий: каждая упорядоченная пара ботов, по заданному числу раз")
    void matchCount() {
        List<MatchResult> results = new Tournament("russian", 1, 150).run(bots(), 2, 2);
        assertEquals(3 * 2 * 2, results.size());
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
    @DisplayName("То же зерно — тот же турнир, другое зерно — другой")
    void seedDeterminesTournament() {
        List<MatchResult> a = new Tournament("russian", 5, 150).run(bots(), 2, 3);
        List<MatchResult> b = new Tournament("russian", 5, 150).run(bots(), 2, 3);
        List<MatchResult> c = new Tournament("russian", 6, 150).run(bots(), 2, 3);
        assertEquals(a, b);
        assertNotEquals(a, c);
    }

    @Test
    @DisplayName("Международные правила в турнире тоже работают")
    void internationalTournament() {
        Map<String, Supplier<Bot>> two = new LinkedHashMap<>();
        two.put("random", RandomBot::new);
        two.put("minimax-2", () -> new MinimaxBot(2));
        List<MatchResult> results = new Tournament("international", 3, 200).run(two, 1, 2);
        assertEquals(2, results.size());
    }

    @Test
    @DisplayName("Лимит полуходов исчерпан — ничья, сыграно ровно лимит")
    void plyLimitMeansDraw() {
        List<MatchResult> results = new Tournament("russian", 1, 4).run(bots(), 1, 2);
        assertTrue(results.stream().allMatch(r -> r.result() == Result.DRAW && r.plies() == 4));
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

    @Test
    @DisplayName("Перебор глубины 3 занимает первое место, случайный бот — последнее")
    void strongestBotWins() {
        List<MatchResult> results = new Tournament("russian", 7, 200).run(bots(), 3, 4);
        List<Standing> table = Tournament.standings(results);
        assertEquals("minimax-3", table.get(0).bot());
        assertEquals("random", table.get(2).bot());
    }

    @Test
    @DisplayName("Неверные параметры турнира — IllegalArgumentException")
    void invalidArguments() {
        assertThrows(IllegalArgumentException.class, () -> new Tournament("english", 1, 100));
        assertThrows(IllegalArgumentException.class, () -> new Tournament("russian", 1, 0));
        Tournament t = new Tournament("russian", 1, 100);
        Map<String, Supplier<Bot>> one = Map.of("random", RandomBot::new);
        assertThrows(IllegalArgumentException.class, () -> t.run(one, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> t.run(bots(), 0, 1));
        assertThrows(IllegalArgumentException.class, () -> t.run(bots(), 1, 0));
    }

    @Test
    @DisplayName("Фабрика ботов создаёт нужных ботов и отвергает неизвестных")
    void botFactory() {
        assertEquals("random", Bots.create("random", 1, 1).name());
        assertEquals("minimax-3", Bots.create("minimax", 3, 1).name());
        assertEquals("parallel-3x2", Bots.create("parallel", 3, 2).name());
        assertThrows(IllegalArgumentException.class, () -> Bots.create("skynet", 1, 1));
    }

    @Test
    @DisplayName("Победитель матча определяется по цвету")
    void matchWinner() {
        assertEquals("a", new MatchResult("a", "b", Result.WHITE_WINS, 10).winner().orElseThrow());
        assertEquals("b", new MatchResult("a", "b", Result.BLACK_WINS, 10).winner().orElseThrow());
        assertTrue(new MatchResult("a", "b", Result.DRAW, 10).winner().isEmpty());
    }
}
