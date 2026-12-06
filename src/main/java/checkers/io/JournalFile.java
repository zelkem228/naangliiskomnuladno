package checkers.io;

import checkers.game.Game;
import checkers.model.Move;
import checkers.rules.RuleSets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/**
 * Текстовый журнал партии: две строки заголовка и по одному ходу в строке.
 * <pre>
 * rules=russian
 * seed=42
 * c3-b4
 * f6-g5
 * </pre>
 * Журнал хранит только стандартную расстановку; партии с произвольным началом
 * сохраняются в JSON ({@link GameStorage}).
 */
public final class JournalFile {
    private JournalFile() {
    }

    /**
     * Записывает журнал партии в файл (каталоги по пути создаются).
     *
     * @param game партия, начатая со стандартной расстановки
     * @param file куда писать
     * @throws IOException              если файл не удалось записать
     * @throws IllegalArgumentException если партия начиналась не со стандартной расстановки
     */
    public static void write(Game game, Path file) throws IOException {
        if (!game.startPosition().equals(game.rules().initialPosition())) {
            throw new IllegalArgumentException(
                    "Текстовый журнал хранит только стандартную расстановку, используйте JSON");
        }
        List<String> lines = new ArrayList<>();
        lines.add("rules=" + game.rules().name());
        lines.add("seed=" + game.random().seed());
        game.journal().stream().map(Move::notation).forEach(lines::add);
        Path parent = file.toAbsolutePath().getParent();
        if (parent != null) {
            Files.createDirectories(parent);
        }
        Files.write(file, lines, StandardCharsets.UTF_8);
    }

    /**
     * Разыгрывает партию заново по журналу.
     *
     * @param file файл журнала
     * @return партия в том же состоянии, в котором её записали
     * @throws IOException если файл не читается, заголовок неверен или ход недопустим
     */
    public static Game replay(Path file) throws IOException {
        List<String> lines = Files.readAllLines(file, StandardCharsets.UTF_8);
        if (lines.size() < 2 || !lines.get(0).startsWith("rules=") || !lines.get(1).startsWith("seed=")) {
            throw new IOException("Неверный заголовок журнала: " + file);
        }
        try {
            Game game = new Game(RuleSets.byName(lines.get(0).substring("rules=".length())),
                    Long.parseLong(lines.get(1).substring("seed=".length())));
            lines.stream().skip(2).filter(line -> !line.isBlank()).forEach(game::play);
            return game;
        } catch (IllegalArgumentException | IllegalStateException e) {
            throw new IOException("Журнал повреждён: " + e.getMessage(), e);
        }
    }
}
