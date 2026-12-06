package checkers.game;

import checkers.bot.Bot;
import checkers.bot.RandomBot;
import checkers.model.Color;
import checkers.model.Move;
import checkers.model.Piece;
import checkers.model.Position;
import checkers.model.Result;
import checkers.model.Square;
import checkers.rules.RuleSet;
import checkers.rules.RuleSets;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FullGameTest {

    private static Game randomGame(String rules, long seed) {
        Game game = new Game(RuleSets.byName(rules), seed);
        Bot.playOut(game, new RandomBot(), new RandomBot(), 2000);
        return game;
    }

    private static String journalText(Game game) {
        return game.journal().stream().map(Move::notation).collect(Collectors.joining(" "));
    }

    @Test
    @DisplayName("Русские правила, зерно 42: партия воспроизводится до последнего хода")
    void russianGameFromFixedSeed() {
        Game first = randomGame("russian", 42);
        Game second = randomGame("russian", 42);
        assertEquals(journalText(first), journalText(second));
        // эталон: если меняется порядок генерации ходов или правила, этот тест сразу покажет
        assertEquals(42, first.journal().size());
        assertEquals(Result.BLACK_WINS, first.result());
        assertEquals("[c3-b4, f6-g5, g3-h4, d6-c5]", first.journal().subList(0, 4).toString());
        assertEquals(826098494, journalText(first).hashCode());
    }

    @Test
    @DisplayName("Международные правила, зерно 42: партия воспроизводится до последнего хода")
    void internationalGameFromFixedSeed() {
        Game first = randomGame("international", 42);
        Game second = randomGame("international", 42);
        assertEquals(journalText(first), journalText(second));
        assertEquals(73, first.journal().size());
        assertEquals(Result.WHITE_WINS, first.result());
        assertEquals(1671416808, journalText(first).hashCode());
    }

    @Test
    @DisplayName("Разные зёрна — разные партии")
    void differentSeedsDiffer() {
        assertNotEquals(journalText(randomGame("russian", 42)), journalText(randomGame("russian", 7)));
    }

    @Test
    @DisplayName("Повтор партии из журнала приводит к той же позиции")
    void replayFromJournalGivesSamePosition() {
        Game original = randomGame("russian", 7);
        Game replay = new Game(RuleSets.byName("russian"), 7);
        for (Move move : original.journal()) {
            replay.play(move);
        }
        assertEquals(original.position(), replay.position());
        assertEquals(original.result(), replay.result());
        assertEquals(original.endReason(), replay.endReason());
    }

    @Test
    @DisplayName("Механика и боты не печатают в консоль: партии идут без единой строки вывода")
    void mechanicsPrintNothing() {
        PrintStream oldOut = System.out;
        PrintStream oldErr = System.err;
        ByteArrayOutputStream captured = new ByteArrayOutputStream();
        PrintStream sink = new PrintStream(captured);
        System.setOut(sink);
        System.setErr(sink);
        try {
            randomGame("russian", 1);
            randomGame("international", 1);
        } finally {
            System.setOut(oldOut);
            System.setErr(oldErr);
        }
        assertEquals(0, captured.size());
    }

    @Test
    @DisplayName("Инварианты на 40 случайных партиях: шашек не прибавляется, обязательное взятие, максимум в международных")
    void invariantsOnRandomGames() {
        for (String name : List.of("russian", "international")) {
            RuleSet rules = RuleSets.byName(name);
            for (long seed = 1; seed <= 20; seed++) {
                Game game = new Game(rules, seed);
                RandomBot bot = new RandomBot();
                int pieces = total(game.position());
                while (!game.isOver()) {
                    List<Move> moves = game.legalMoves();
                    boolean anyCapture = moves.stream().anyMatch(Move::isCapture);
                    assertTrue(!anyCapture || moves.stream().allMatch(Move::isCapture),
                            "при взятии простые ходы недопустимы: " + name + " seed " + seed);
                    if (anyCapture && name.equals("international")) {
                        int max = moves.get(0).captured().size();
                        assertTrue(moves.stream().allMatch(m -> m.captured().size() == max),
                                "в международных остаются только максимальные взятия");
                    }
                    Move move = bot.choose(game);
                    game.play(move);
                    int now = total(game.position());
                    assertEquals(pieces - move.captured().size(), now);
                    pieces = now;
                    assertOnlyDarkSquares(game.position());
                }
            }
        }
    }

    private static int total(Position p) {
        return (int) (p.pieces(Color.WHITE).count() + p.pieces(Color.BLACK).count());
    }

    private static void assertOnlyDarkSquares(Position p) {
        p.squares().forEach(s -> {
            Piece piece = p.get(s);
            assertTrue(piece == null || s.isDark(), "шашка на светлой клетке " + s);
        });
    }

    @Test
    @DisplayName("Шашка, достигшая последнего ряда, в итоге оказывается дамкой (проверка на сериях партий)")
    void menOnLastRowAreKings() {
        for (long seed = 1; seed <= 15; seed++) {
            Game game = randomGame("russian", seed);
            Position p = game.position();
            int n = p.size();
            for (int c = 0; c < n; c++) {
                Piece top = p.get(new Square(n - 1, c));
                Piece bottom = p.get(new Square(0, c));
                assertTrue(top == null || top.color() != Color.WHITE || top.isKing(), "белая простая на последнем ряду");
                assertTrue(bottom == null || bottom.color() != Color.BLACK || bottom.isKing(), "чёрная простая на последнем ряду");
            }
        }
    }
}
